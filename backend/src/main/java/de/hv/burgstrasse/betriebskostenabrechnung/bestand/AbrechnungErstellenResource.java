package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/abrechnung/{jahr}/erstellen")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Abrechnung erstellen", description = "Erstellt die Betriebskostenabrechnung für ein Kalenderjahr.")
public class AbrechnungErstellenResource {
    @Inject
    AbrechnungErstellenService service;

    @POST
    @Operation(
            summary = "Abrechnung für ein Abrechnungsjahr erstellen",
            description =
                    "Liefert HTTP 200 mit fachlichem Status OK oder Error. "
                            + "protokolldatei und abrechnungsdatei sind Base64-kodiert "
                            + "(Protokoll: UTF-8-Text, Abrechnung: PDF-Bytes). "
                            + "abrechnungsdaten enthält transient gesammelte Kostenanteile "
                            + "(auch teilweise bei Error). "
                            + "Bei Error ist abrechnungsdatei null. "
                            + "Technische Fehler bleiben HTTP 4xx/5xx.")
    public Ansicht erstellen(@PathParam("jahr") int jahr) {
        return Ansicht.von(service.erstellen(jahr));
    }

    @Schema(description = "Ergebnis der Abrechnungserstellung")
    public record Ansicht(
            @Schema(description = "Fachlicher Status: OK oder Error", required = true)
                    AbrechnungErstellenStatus status,
            @Schema(
                            description =
                                    "Base64-kodierte Protokolldatei (UTF-8-Text)",
                            required = true)
                    String protokolldatei,
            @Schema(
                            description =
                                    "Base64-kodierte Abrechnungs-PDF; null bei Status Error")
                    String abrechnungsdatei,
            @Schema(
                            description =
                                    "Transient gesammelte Kostenanteile je Mietvertrag und Kostenart")
                    Abrechnungsdaten abrechnungsdaten) {
        static Ansicht von(AbrechnungErstellenService.Ergebnis ergebnis) {
            return new Ansicht(
                    ergebnis.status(),
                    ergebnis.protokolldatei(),
                    ergebnis.abrechnungsdatei(),
                    ergebnis.abrechnungsdaten());
        }
    }
}
