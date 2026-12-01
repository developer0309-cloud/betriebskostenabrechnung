package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import static de.hv.burgstrasse.betriebskostenabrechnung.api.ApiFehler.status;

@Path("/api/mietvertraege/{mietvertragId}/kostenart-zuordnungen")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(
        name = "Mietvertrag-Kostenart-Zuordnungen",
        description = "Zuordnung Kostenart → Kostenschlüssel am Mietvertrag. Anlegen, auflisten und löschen.")
public class MietvertragKostenartZuordnungResource {
    private static final Collator DEUTSCH = Collator.getInstance(Locale.GERMAN);

    static {
        DEUTSCH.setStrength(Collator.PRIMARY);
    }

    @GET
    @Transactional
    @Operation(summary = "Zuordnungen eines Mietvertrags auflisten")
    public List<Ansicht> list(@PathParam("mietvertragId") String mietvertragId) {
        Mietvertrag vertrag = findenVertrag(mietvertragId);
        return MietvertragKostenartZuordnung
                .<MietvertragKostenartZuordnung>list("mietvertrag", vertrag)
                .stream()
                .sorted(Comparator
                        .comparing((MietvertragKostenartZuordnung zeile) -> zeile.kostenart.name, DEUTSCH)
                        .thenComparing(zeile -> zeile.id))
                .map(Ansicht::von)
                .toList();
    }

    @POST
    @Transactional
    @Operation(summary = "Zuordnung am Mietvertrag anlegen")
    public Ansicht anlegen(@PathParam("mietvertragId") String mietvertragId, Eingabe eingabe) {
        Mietvertrag vertrag = findenVertrag(mietvertragId);
        if (eingabe == null) {
            throw status(400, "Eingabe fehlt.");
        }
        Kostenart art = kostenart(eingabe.kostenart());
        Kostenschluessel schluessel = kostenschluessel(eingabe.kostenschluessel());
        long konflikt = MietvertragKostenartZuordnung.count(
                "mietvertrag = ?1 and kostenart = ?2", vertrag, art);
        if (konflikt > 0) {
            throw status(409, "Diese Kostenart ist für den Mietvertrag schon zugeordnet.");
        }
        MietvertragKostenartZuordnung zeile = new MietvertragKostenartZuordnung();
        zeile.mietvertrag = vertrag;
        zeile.kostenart = art;
        zeile.kostenschluessel = schluessel;
        zeile.persist();
        return Ansicht.von(zeile);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Zuordnung am Mietvertrag löschen")
    public void loeschen(@PathParam("mietvertragId") String mietvertragId, @PathParam("id") Long id) {
        Mietvertrag vertrag = findenVertrag(mietvertragId);
        MietvertragKostenartZuordnung zeile = MietvertragKostenartZuordnung.findById(id);
        if (zeile == null || !zeile.mietvertrag.id.equals(vertrag.id)) {
            throw status(404, "Zuordnung nicht gefunden.");
        }
        zeile.delete();
    }

    private static Mietvertrag findenVertrag(String id) {
        Mietvertrag vertrag = Mietvertrag.findById(id);
        if (vertrag == null) {
            throw status(404, "Mietvertrag nicht gefunden.");
        }
        return vertrag;
    }

    private static Kostenart kostenart(String name) {
        if (name == null || name.isBlank()) {
            throw status(400, "Kostenart fehlt oder ist unbekannt.");
        }
        Kostenart art = Kostenart.findById(name.trim());
        if (art == null) {
            throw status(400, "Kostenart fehlt oder ist unbekannt.");
        }
        return art;
    }

    private static Kostenschluessel kostenschluessel(String schluesselwert) {
        return Kostenschluessel.von(schluesselwert)
                .orElseThrow(() -> status(400, "Kostenschlüssel fehlt oder ist unbekannt."));
    }

    public record Eingabe(String kostenart, String kostenschluessel) {
    }

    public record Ansicht(
            Long id,
            String mietvertragId,
            String kostenart,
            String kostenartBeschreibung,
            String kostenschluessel,
            String kostenschluesselBeschreibung) {
        static Ansicht von(MietvertragKostenartZuordnung zeile) {
            return new Ansicht(
                    zeile.id,
                    zeile.mietvertrag.id,
                    zeile.kostenart.name,
                    zeile.kostenart.beschreibung,
                    zeile.kostenschluessel.schluesselwert(),
                    zeile.kostenschluessel.beschreibung());
        }
    }
}
