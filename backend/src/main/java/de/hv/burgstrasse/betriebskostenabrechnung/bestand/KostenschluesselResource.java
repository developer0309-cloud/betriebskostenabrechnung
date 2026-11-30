package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.text.Collator;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/kostenschluessel")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Kostenschlüssel", description = "Bekannte Kostenschlüssel. Schlüsselwert und Beschreibung. Nur Lesen.")
public class KostenschluesselResource {
    private static final Collator DEUTSCH = Collator.getInstance(Locale.GERMAN);

    static {
        DEUTSCH.setStrength(Collator.PRIMARY);
    }

    @GET
    @Operation(summary = "Kostenschlüssel auflisten")
    public List<Ansicht> list() {
        return Arrays.stream(Kostenschluessel.values())
                .sorted(Comparator.comparing(Kostenschluessel::schluesselwert, DEUTSCH))
                .map(Ansicht::von)
                .toList();
    }

    public record Ansicht(String schluesselwert, String beschreibung) {
        static Ansicht von(Kostenschluessel schluessel) {
            return new Ansicht(schluessel.schluesselwert(), schluessel.beschreibung());
        }
    }
}
