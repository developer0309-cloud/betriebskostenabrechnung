package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/konstanten")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Konstanten", description = "Katalogwerte mit Kürzel, Beschreibung und Wert. Nur Lesen.")
public class KonstanteResource {
    private static final Collator DEUTSCH = Collator.getInstance(Locale.GERMAN);

    static {
        DEUTSCH.setStrength(Collator.PRIMARY);
    }

    @GET
    @Transactional
    @Operation(summary = "Konstanten auflisten")
    public List<Ansicht> list() {
        return Konstante.<Konstante>listAll().stream()
                .sorted(Comparator.comparing((Konstante k) -> k.kuerzel, DEUTSCH))
                .map(Ansicht::von)
                .toList();
    }

    public record Ansicht(String kuerzel, String beschreibung, BigDecimal wert) {
        static Ansicht von(Konstante konstante) {
            return new Ansicht(konstante.kuerzel, konstante.beschreibung, konstante.wert);
        }
    }
}
