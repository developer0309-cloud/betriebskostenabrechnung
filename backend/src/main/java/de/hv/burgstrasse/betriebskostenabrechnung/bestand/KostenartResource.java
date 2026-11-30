package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/kostenarten")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Kostenarten", description = "Katalog: Name und Beschreibung. Nur Lesen.")
public class KostenartResource {
    private static final Collator DEUTSCH = Collator.getInstance(Locale.GERMAN);

    static {
        DEUTSCH.setStrength(Collator.PRIMARY);
    }

    @GET
    @Transactional
    @Operation(summary = "Kostenarten auflisten")
    public List<Ansicht> list() {
        return Kostenart.<Kostenart>listAll().stream()
                .sorted(Comparator.comparing((Kostenart art) -> art.name, DEUTSCH))
                .map(Ansicht::von)
                .toList();
    }

    public record Ansicht(String name, String beschreibung) {
        static Ansicht von(Kostenart art) {
            return new Ansicht(art.name, art.beschreibung);
        }
    }
}
