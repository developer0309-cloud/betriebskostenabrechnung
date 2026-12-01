package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/abrechnung/{jahr}/pruefung")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(
        name = "Abrechnungsprüfung",
        description = "Prüft die Datengrundlage vor der Erstellung der Betriebskostenabrechnung.")
public class AbrechnungspruefungResource {
    @Inject
    AbrechnungspruefungService service;

    @GET
    @Transactional
    @Operation(summary = "Datengrundlage für ein Abrechnungsjahr prüfen")
    public Ansicht pruefen(@PathParam("jahr") int jahr) {
        AbrechnungspruefungService.Ergebnis ergebnis = service.pruefen(jahr);
        return Ansicht.von(ergebnis);
    }

    @Schema(description = "Ergebnis der Prüfung der Datengrundlage für ein Abrechnungsjahr")
    public record Ansicht(
            @Schema(description = "Geprüftes Kalenderjahr", required = true) int jahr,
            @Schema(description = "Geprüfte Punkte", required = true) List<PunktAnsicht> punkte,
            @Schema(description = "Ob die Abrechnung erstellt werden kann", required = true)
                    boolean abrechnungMoeglich,
            @Schema(
                    description = "Mietverträge, die das Kalenderjahr schneiden oder berühren",
                    required = true)
                    List<MietvertragAnsicht> mietvertraege) {
        static Ansicht von(AbrechnungspruefungService.Ergebnis ergebnis) {
            return new Ansicht(
                    ergebnis.jahr(),
                    ergebnis.punkte().stream().map(PunktAnsicht::von).toList(),
                    ergebnis.abrechnungMoeglich(),
                    ergebnis.mietvertraege().stream().map(MietvertragAnsicht::von).toList());
        }
    }

    @Schema(description = "Einzelner Prüfpunkt")
    public record PunktAnsicht(
            @Schema(description = "Technischer Code", required = true) String code,
            @Schema(description = "Fachliche Bezeichnung", required = true) String bezeichnung,
            @Schema(description = "Ob der Punkt bestanden ist", required = true) boolean bestanden,
            @Schema(description = "Optionaler Hinweis bei Problemen") String hinweis) {
        static PunktAnsicht von(AbrechnungspruefungService.Pruefpunkt punkt) {
            return new PunktAnsicht(punkt.code(), punkt.bezeichnung(), punkt.bestanden(), punkt.hinweis());
        }
    }

    @Schema(description = "Für die Abrechnung relevanter Mietvertrag")
    public record MietvertragAnsicht(
            @Schema(description = "Namen der natürlichen Personen des Mieters") String mieter,
            @Schema(description = "Mieteinheit als Gebäudekürzel-ID", required = true) String mieteinheit,
            @Schema(description = "Vertragsbeginn", required = true) LocalDate von,
            @Schema(description = "Vertragsende", required = true) LocalDate bis) {
        static MietvertragAnsicht von(AbrechnungspruefungService.RelevanterMietvertrag vertrag) {
            return new MietvertragAnsicht(vertrag.mieter(), vertrag.mieteinheit(), vertrag.von(), vertrag.bis());
        }
    }
}
