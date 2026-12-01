package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.text.Collator;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/mietvertraege/kostenart-zuordnungen")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(
        name = "Mietvertrag-Kostenart-Zuordnungen",
        description = "Übersicht aller Kostenart→Kostenschlüssel-Zuordnungen über alle Mietverträge.")
public class MietvertragKostenartZuordnungUebersichtResource {
    private static final Collator DEUTSCH = Collator.getInstance(Locale.GERMAN);

    static {
        DEUTSCH.setStrength(Collator.PRIMARY);
    }

    @GET
    @Transactional
    @Operation(summary = "Umlage-Zuordnungen aller Mietverträge auflisten")
    public List<Ansicht> list() {
        return MietvertragKostenartZuordnung
                .<MietvertragKostenartZuordnung>listAll()
                .stream()
                .sorted(Comparator
                        .comparing((MietvertragKostenartZuordnung zeile) -> zeile.mietvertrag.mieteinheit.gebaeude.id)
                        .thenComparing(zeile -> zeile.mietvertrag.mieteinheit.id)
                        .thenComparing(zeile -> zeile.mietvertrag.vertragsbeginn)
                        .thenComparing(zeile -> nameDesMieters(zeile.mietvertrag.mieter), Comparator.nullsLast(DEUTSCH))
                        .thenComparing(zeile -> zeile.kostenart.name, DEUTSCH)
                        .thenComparing(zeile -> zeile.id))
                .map(Ansicht::von)
                .toList();
    }

    private static String nameDesMieters(Mieter mieter) {
        if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
            return null;
        }
        return mieter.personen.stream()
                .map(person -> person.vorname + " " + person.nachname)
                .collect(Collectors.joining(", "));
    }

    public record Ansicht(
            Long id,
            String mietvertragId,
            String kuerzel,
            String bezeichnung,
            LocalDate vertragsbeginn,
            String mieterName,
            String kostenart,
            String kostenartBeschreibung,
            String kostenschluessel,
            String kostenschluesselBeschreibung) {
        static Ansicht von(MietvertragKostenartZuordnung zeile) {
            Mietvertrag vertrag = zeile.mietvertrag;
            return new Ansicht(
                    zeile.id,
                    vertrag.id,
                    vertrag.mieteinheit.gebaeude.kuerzel,
                    vertrag.mieteinheit.bezeichnung,
                    vertrag.vertragsbeginn,
                    nameDesMieters(vertrag.mieter),
                    zeile.kostenart.name,
                    zeile.kostenart.beschreibung,
                    zeile.kostenschluessel.schluesselwert(),
                    zeile.kostenschluessel.beschreibung());
        }
    }
}
