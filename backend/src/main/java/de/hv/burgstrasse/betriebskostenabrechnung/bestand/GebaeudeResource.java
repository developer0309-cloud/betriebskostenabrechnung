package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/gebaeude")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Gebäude", description = "Häuser der Liegenschaft. Kürzel und Beschreibung.")
public class GebaeudeResource {
    @GET
    @Operation(summary = "Häuser auflisten")
    public List<Ansicht> list() {
        return Gebaeude.<Gebaeude>list("order by kuerzel").stream().map(Ansicht::von).toList();
    }

    public record Ansicht(Long id, String kuerzel, String beschreibung) {
        static Ansicht von(Gebaeude gebaeude) {
            return new Ansicht(gebaeude.id, gebaeude.kuerzel, gebaeude.beschreibung);
        }
    }
}
