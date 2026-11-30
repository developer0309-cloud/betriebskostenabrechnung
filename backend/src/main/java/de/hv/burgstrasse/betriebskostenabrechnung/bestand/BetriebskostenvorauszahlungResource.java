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
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import static de.hv.burgstrasse.betriebskostenabrechnung.api.ApiFehler.status;

@Path("/api/betriebskostenvorauszahlungen")
@RolesAllowed("eigentuemer")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Betriebskostenvorauszahlungen", description = "Geleistete Vorauszahlung eines Mieters je Abrechnungsjahr.")
public class BetriebskostenvorauszahlungResource {
    @GET
    @Transactional
    @Operation(summary = "Betriebskostenvorauszahlungen auflisten")
    public List<Ansicht> list() {
        return Betriebskostenvorauszahlung.<Betriebskostenvorauszahlung>listAll().stream()
                .sorted(Comparator
                        .comparing((Betriebskostenvorauszahlung zeile) -> zeile.abrechnungsjahr.jahr)
                        .thenComparing(zeile -> MieterResource.sortierschluessel(zeile.mieter), MieterResource.DEUTSCH)
                        .thenComparing(zeile -> zeile.mieter.id)
                        .thenComparing(zeile -> zeile.id))
                .map(Ansicht::von)
                .toList();
    }

    @POST
    @Transactional
    @Operation(summary = "Betriebskostenvorauszahlung anlegen")
    public Ansicht anlegen(Eingabe eingabe) {
        Betriebskostenvorauszahlung zeile = new Betriebskostenvorauszahlung();
        uebernehmen(zeile, eingabe, null);
        zeile.persist();
        return Ansicht.von(zeile);
    }

    @PUT
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Betriebskostenvorauszahlung ändern")
    public Ansicht aendern(@PathParam("id") Long id, Eingabe eingabe) {
        Betriebskostenvorauszahlung zeile = finden(id);
        uebernehmen(zeile, eingabe, id);
        return Ansicht.von(zeile);
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Betriebskostenvorauszahlung löschen")
    public void loeschen(@PathParam("id") Long id) {
        finden(id).delete();
    }

    private static Betriebskostenvorauszahlung finden(Long id) {
        Betriebskostenvorauszahlung zeile = Betriebskostenvorauszahlung.findById(id);
        if (zeile == null) {
            throw status(404, "Betriebskostenvorauszahlung nicht gefunden.");
        }
        return zeile;
    }

    private static void uebernehmen(Betriebskostenvorauszahlung zeile, Eingabe eingabe, Long eigeneId) {
        if (eingabe == null) {
            throw status(400, "Eingabe fehlt.");
        }
        Abrechnungsjahr abrechnungsjahr = abrechnungsjahr(eingabe.abrechnungsjahr());
        Mieter mieter = mieter(eingabe.mieterId());
        long konflikt = eigeneId == null
                ? Betriebskostenvorauszahlung.count("mieter = ?1 and abrechnungsjahr = ?2", mieter, abrechnungsjahr)
                : Betriebskostenvorauszahlung.count(
                        "mieter = ?1 and abrechnungsjahr = ?2 and id <> ?3", mieter, abrechnungsjahr, eigeneId);
        if (konflikt > 0) {
            throw status(409, "Für diesen Mieter ist das Abrechnungsjahr " + abrechnungsjahr.jahr + " schon erfasst.");
        }
        zeile.mieter = mieter;
        zeile.abrechnungsjahr = abrechnungsjahr;
        zeile.betrag = geld(eingabe.betrag());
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

    public record Eingabe(Long mieterId, Integer abrechnungsjahr, BigDecimal betrag) {
    }

    public record Ansicht(Long id, Long mieterId, String mieterName, Integer abrechnungsjahr, BigDecimal betrag) {
        static Ansicht von(Betriebskostenvorauszahlung zeile) {
            return new Ansicht(
                    zeile.id,
                    zeile.mieter.id,
                    mieterName(zeile.mieter),
                    zeile.abrechnungsjahr.jahr,
                    zeile.betrag);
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
