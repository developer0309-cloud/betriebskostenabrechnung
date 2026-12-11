package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.annotation.security.RolesAllowed;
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
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import static de.hv.burgstrasse.betriebskostenabrechnung.api.ApiFehler.status;

@Path("/api/belege")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Belege", description = "Kosten. Ein Beleg hat eine technische Identifikation, ein Abrechnungsjahr, einen Betrag in EUR, eine optionale Beschreibung, eine Kostenart, das Kennzeichen direkt oder indirekt und ob er abrechnungsrelevant ist. Optional einem Haus zugeordnet. Direkte Kosten tragen die Kostenart Direkte Kosten und einen Mieter. Indirekte Kosten haben keinen Mieter.")
public class BelegResource {
    private static final Collator DEUTSCH = Collator.getInstance(Locale.GERMAN);

    static {
        DEUTSCH.setStrength(Collator.PRIMARY);
    }

    @GET
    @Transactional
    @Operation(summary = "Belege auflisten")
    public List<Ansicht> list() {
        // Kostenart → Mieter (ohne Mieter ans Ende) → Abrechnungsjahr; danach id.
        return Beleg.<Beleg>listAll().stream()
                .sorted(Comparator
                        .comparing((Beleg beleg) -> beleg.kostenart.name, DEUTSCH)
                        .thenComparing(
                                beleg -> beleg.mieter == null
                                        ? null
                                        : MieterResource.sortierschluessel(beleg.mieter),
                                Comparator.nullsLast(DEUTSCH))
                        .thenComparing(
                                beleg -> beleg.mieter == null ? null : beleg.mieter.id,
                                Comparator.nullsLast(Long::compareTo))
                        .thenComparing(beleg -> beleg.abrechnungsjahr.jahr)
                        .thenComparing(beleg -> beleg.id))
                .map(Ansicht::von)
                .toList();
    }

    @GET
    @Path("/kostenarten")
    @Transactional
    @Operation(summary = "Bekannte Kostenarten (Name und Beschreibung)")
    public List<KostenartResource.Ansicht> kostenarten() {
        return Kostenart.<Kostenart>listAll().stream()
                .sorted(Comparator.comparing((Kostenart art) -> art.name, DEUTSCH))
                .map(KostenartResource.Ansicht::von)
                .toList();
    }

    @POST
    @Transactional
    @Operation(summary = "Beleg anlegen")
    public Ansicht anlegen(Eingabe eingabe) {
        Beleg beleg = new Beleg();
        uebernehmen(beleg, eingabe);
        beleg.persist();
        return Ansicht.von(beleg);
    }

    @PUT
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Beleg ändern. Die Identifikation bleibt.")
    public Ansicht aendern(@PathParam("id") Long id, Eingabe eingabe) {
        Beleg beleg = finden(id);
        uebernehmen(beleg, eingabe);
        return Ansicht.von(beleg);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Beleg löschen")
    public void loeschen(@PathParam("id") Long id) {
        finden(id).delete();
    }

    private static Beleg finden(Long id) {
        Beleg beleg = Beleg.findById(id);
        if (beleg == null) {
            throw status(404, "Beleg nicht gefunden.");
        }
        return beleg;
    }

    private static void uebernehmen(Beleg beleg, Eingabe eingabe) {
        if (eingabe == null) {
            throw status(400, "Eingabe fehlt.");
        }
        beleg.abrechnungsjahr = abrechnungsjahr(eingabe.abrechnungsjahr());
        beleg.betrag = geld(eingabe.betrag());
        beleg.beschreibung = beschreibung(eingabe.beschreibung());
        beleg.abrechnungsrelevant = eingabe.abrechnungsrelevant() == null || eingabe.abrechnungsrelevant();
        beleg.gebaeude = haus(eingabe.gebaeudeId());
        zuordnen(beleg, eingabe);
    }

    private static Abrechnungsjahr abrechnungsjahr(Integer jahr) {
        if (jahr == null) {
            throw status(400, "Abrechnungsjahr fehlt.");
        }
        Abrechnungsjahr gefunden = Abrechnungsjahr.findById(jahr);
        if (gefunden == null) {
            throw status(400, "Abrechnungsjahr ist nicht angeboten.");
        }
        return gefunden;
    }

    private static Gebaeude haus(Long gebaeudeId) {
        if (gebaeudeId == null) {
            return null;
        }
        Gebaeude gebaeude = Gebaeude.findById(gebaeudeId);
        if (gebaeude == null) {
            throw status(400, "Haus nicht gefunden.");
        }
        return gebaeude;
    }

    private static void zuordnen(Beleg beleg, Eingabe eingabe) {
        Kostenkennzeichen kennzeichen = Kostenkennzeichen.von(eingabe.kennzeichen())
                .orElseThrow(() -> status(400, "Kennzeichen fehlt oder ist unbekannt."));
        Kostenart art = kostenart(eingabe.kostenart());
        if (kennzeichen == Kostenkennzeichen.DIREKT) {
            if (!Kostenart.DIREKTE_KOSTEN_NAME.equals(art.name)) {
                throw status(400, "Direkte Kosten haben die Kostenart Direkte Kosten.");
            }
            if (eingabe.mieterId() == null) {
                throw status(400, "Direkte Kosten brauchen einen Mieter.");
            }
            Mieter mieter = Mieter.findById(eingabe.mieterId());
            if (mieter == null) {
                throw status(400, "Mieter nicht gefunden.");
            }
            beleg.kennzeichen = kennzeichen;
            beleg.kostenart = art;
            beleg.mieter = mieter;
            return;
        }
        if (Kostenart.DIREKTE_KOSTEN_NAME.equals(art.name)) {
            throw status(400, "Indirekte Kosten haben nicht die Kostenart Direkte Kosten.");
        }
        if (eingabe.mieterId() != null) {
            throw status(400, "Indirekte Kosten haben keinen Mieter.");
        }
        beleg.kennzeichen = kennzeichen;
        beleg.kostenart = art;
        beleg.mieter = null;
    }

    private static BigDecimal geld(BigDecimal wert) {
        if (wert == null || wert.signum() < 0) {
            throw status(400, "Betrag fehlt oder ist negativ.");
        }
        try {
            return wert.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw status(400, "Betrag ist nicht auf den Cent genau.");
        }
    }

    private static String beschreibung(String wert) {
        if (wert == null || wert.isBlank()) {
            return null;
        }
        String text = wert.trim();
        if (text.length() > 500) {
            throw status(400, "Beschreibung ist zu lang.");
        }
        return text;
    }

    private static Kostenart kostenart(String name) {
        if (name == null || name.isBlank()) {
            throw status(400, "Kostenart fehlt oder ist unbekannt.");
        }
        Kostenart gefunden = Kostenart.findById(name.trim());
        if (gefunden == null) {
            throw status(400, "Kostenart fehlt oder ist unbekannt.");
        }
        return gefunden;
    }

    @Schema(description = "Eingabe eines Belegs. Die Identifikation vergibt die Anlage.")
    public record Eingabe(
            @Schema(description = "Abrechnungsjahr aus dem Katalog", required = true) Integer abrechnungsjahr,
            @Schema(description = "Betrag in EUR, auf den Cent genau, größer oder gleich null", required = true) BigDecimal betrag,
            @Schema(description = "Optionale Beschreibung") String beschreibung,
            @Schema(description = "Name der Kostenart aus dem Katalog. Bei direkten Kosten genau Direkte Kosten (sobald angeboten).", required = true) String kostenart,
            @Schema(description = "Kennzeichen direkt oder indirekt", required = true, enumeration = {"direkt", "indirekt"}) String kennzeichen,
            @Schema(description = "Ob der Beleg abrechnungsrelevant ist. Fehlt die Angabe, gilt ja.") Boolean abrechnungsrelevant,
            @Schema(description = "Mieter. Obligate bei direkten Kosten, sonst leer.") Long mieterId,
            @Schema(description = "Optionales Haus (Gebäude-ID).") Long gebaeudeId) {
    }

    @Schema(description = "Beleg der Kosten")
    public record Ansicht(
            @Schema(description = "Technische Identifikation") Long id,
            Integer abrechnungsjahr,
            BigDecimal betrag,
            String beschreibung,
            String kostenart,
            String kennzeichen,
            @Schema(description = "Ob der Beleg abrechnungsrelevant ist") boolean abrechnungsrelevant,
            Long mieterId,
            @Schema(description = "Namen der natürlichen Personen des Mieters. Fehlt bei indirekten Kosten.") String mieterName,
            Long gebaeudeId,
            @Schema(description = "Kürzel des Hauses, falls zugeordnet.") String gebaeudeKuerzel) {
        static Ansicht von(Beleg beleg) {
            return new Ansicht(
                    beleg.id,
                    beleg.abrechnungsjahr.jahr,
                    beleg.betrag,
                    beleg.beschreibung,
                    beleg.kostenart.name,
                    beleg.kennzeichen.bezeichnung(),
                    beleg.abrechnungsrelevant,
                    beleg.mieter == null ? null : beleg.mieter.id,
                    mieterName(beleg.mieter),
                    beleg.gebaeude == null ? null : beleg.gebaeude.id,
                    beleg.gebaeude == null ? null : beleg.gebaeude.kuerzel);
        }

        private static String mieterName(Mieter mieter) {
            if (mieter == null) {
                return null;
            }
            return mieter.personen.stream()
                    .map(person -> person.vorname + " " + person.nachname)
                    .collect(Collectors.joining(", "));
        }
    }
}
