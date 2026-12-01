package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static de.hv.burgstrasse.betriebskostenabrechnung.api.ApiFehler.status;

@Path("/api/mietvertraege")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MietvertragResource {
    static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    @Inject
    Clock clock;

    @GET
    @Transactional
    public List<Ansicht> list() {
        // Analog Mieteinheiten: VH vor HH, dann Mieteinheit-ID; danach Vertragsbeginn (Von).
        return Mietvertrag.<Mietvertrag>listAll().stream()
                .sorted(Comparator
                        .comparing((Mietvertrag vertrag) -> vertrag.mieteinheit.gebaeude.id)
                        .thenComparing(vertrag -> vertrag.mieteinheit.id)
                        .thenComparing(vertrag -> vertrag.vertragsbeginn)
                        .thenComparing(vertrag -> vertrag.id))
                .map(Ansicht::von)
                .toList();
    }

    @POST
    @Transactional
    public Ansicht anlegen(Eingabe eingabe) {
        Mieteinheit einheit = einheit(eingabe.mieteinheitId());
        Mieter mieter = mieter(eingabe.mieterId());
        Zeitraum zeitraum = zeitraum(eingabe);
        LocalDate heute = LocalDate.now(clock);
        long nummer = Vertragsregeln.naechsteNummer(
                Mietvertrag.<Mietvertrag>listAll().stream().map(vertrag -> vertrag.id).toList());
        String id = Vertragsregeln.identifikation(einheit.gebaeude.kuerzel, einheit.bezeichnung, nummer);
        if (Mietvertrag.findById(id) != null) {
            throw status(409, "Die Mietvertrags-Identifikation ist schon vergeben.");
        }
        pruefeUeberlappung(einheit, zeitraum, null);
        Mietvertrag vertrag = new Mietvertrag();
        vertrag.id = id;
        vertrag.mieteinheit = einheit;
        vertrag.mieter = mieter;
        vertrag.erstelltAm = heute;
        vertrag.vertragsbeginn = zeitraum.beginn();
        vertrag.vertragsende = zeitraum.ende();
        vertrag.persist();
        return Ansicht.von(vertrag);
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Ansicht aendern(@PathParam("id") String id, Eingabe eingabe) {
        Mietvertrag vertrag = finden(id);
        if (!vertrag.mieteinheit.id.equals(eingabe.mieteinheitId())) {
            throw status(400, "Die Mieteinheit eines Vertrags bleibt.");
        }
        Zeitraum zeitraum = zeitraum(eingabe);
        pruefeUeberlappung(vertrag.mieteinheit, zeitraum, vertrag.id);
        vertrag.mieter = mieter(eingabe.mieterId());
        vertrag.vertragsbeginn = zeitraum.beginn();
        vertrag.vertragsende = zeitraum.ende();
        return Ansicht.von(vertrag);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void loeschen(@PathParam("id") String id) {
        Mietvertrag vertrag = finden(id);
        MietvertragKostenartZuordnung.delete("mietvertrag", vertrag);
        vertrag.delete();
    }

    private static void pruefeUeberlappung(Mieteinheit einheit, Zeitraum zeitraum, String eigeneId) {
        List<Mietvertrag> vorhandene = Mietvertrag.list("mieteinheit", einheit);
        for (Mietvertrag anderer : vorhandene) {
            if (anderer.id.equals(eigeneId)) {
                continue;
            }
            if (Vertragsregeln.ueberschneidet(
                    zeitraum.beginn(), zeitraum.ende(), anderer.vertragsbeginn, anderer.vertragsende)) {
                throw status(409, "Die Vertragszeit überschneidet einen anderen Vertrag dieser Mieteinheit.");
            }
        }
    }

    private static Mietvertrag finden(String id) {
        Mietvertrag vertrag = Mietvertrag.findById(id);
        if (vertrag == null) {
            throw status(404, "Mietvertrag nicht gefunden.");
        }
        return vertrag;
    }

    private static Mieteinheit einheit(Long id) {
        if (id == null) {
            throw status(400, "Mieteinheit fehlt.");
        }
        Mieteinheit einheit = Mieteinheit.findById(id);
        if (einheit == null) {
            throw status(400, "Mieteinheit nicht gefunden.");
        }
        return einheit;
    }

    private static Mieter mieter(Long id) {
        if (id == null) {
            throw status(400, "Mieter fehlt.");
        }
        Mieter mieter = Mieter.findById(id);
        if (mieter == null) {
            throw status(400, "Mieter nicht gefunden.");
        }
        return mieter;
    }

    private static Zeitraum zeitraum(Eingabe eingabe) {
        if (eingabe.vertragsbeginn() == null || eingabe.vertragsende() == null) {
            throw status(400, "Vertragsbeginn und Vertragsende fehlen.");
        }
        if (eingabe.vertragsbeginn().isAfter(eingabe.vertragsende())) {
            throw status(400, "Der Vertragsbeginn liegt nach dem Vertragsende.");
        }
        return new Zeitraum(eingabe.vertragsbeginn(), eingabe.vertragsende());
    }

    public record Eingabe(
            Long mieteinheitId,
            Long mieterId,
            LocalDate vertragsbeginn,
            LocalDate vertragsende) {
    }

    public record Zeitraum(LocalDate beginn, LocalDate ende) {
    }

    public record Ansicht(
            String id,
            Long mieteinheitId,
            String kuerzel,
            String bezeichnung,
            Long mieterId,
            String mieterName,
            LocalDate vertragsbeginn,
            LocalDate vertragsende) {
        static Ansicht von(Mietvertrag vertrag) {
            return new Ansicht(
                    vertrag.id,
                    vertrag.mieteinheit.id,
                    vertrag.mieteinheit.gebaeude.kuerzel,
                    vertrag.mieteinheit.bezeichnung,
                    vertrag.mieter.id,
                    mieterName(vertrag.mieter),
                    vertrag.vertragsbeginn,
                    vertrag.vertragsende);
        }

        private static String mieterName(Mieter mieter) {
            if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
                return null;
            }
            return mieter.personen.stream()
                    .map(person -> person.vorname + " " + person.nachname)
                    .collect(Collectors.joining(", "));
        }
    }
}
