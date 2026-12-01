package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.LocalDate;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/abrechnungsjahre")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Abrechnungsjahre", description = "Kalenderjahre der Abrechnung (1.1.–31.12.). Katalog, nur Lesen.")
public class AbrechnungsjahrResource {
    @GET
    @Transactional
    @Operation(summary = "Abrechnungsjahre auflisten")
    public List<Ansicht> list() {
        return Abrechnungsjahr.<Abrechnungsjahr>list("order by jahr").stream()
                .map(Ansicht::von)
                .toList();
    }

    public record Ansicht(Integer jahr, LocalDate von, LocalDate bis) {
        static Ansicht von(Abrechnungsjahr jahr) {
            return new Ansicht(jahr.jahr, jahr.von(), jahr.bis());
        }
    }
}
