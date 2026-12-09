package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class KostenartResourceTest {
    @Test
    void bekannteKostenartenWerdenAufgelistet() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/kostenarten")
                .then()
                .statusCode(200)
                .body("", hasSize(15))
                .body("[0].name", equalTo("Abwasserkosten HH"))
                .body("[0].beschreibung", equalTo(
                        "Schmutzwasser HH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung HH"))
                .body("[1].name", equalTo("Abwasserkosten VH"))
                .body("[1].beschreibung", equalTo(
                        "Schmutzwasser VH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung VH"))
                .body("[2].name", equalTo("Allgemeinstrom"))
                .body("[2].beschreibung", equalTo(
                        "Allgemeinstrom abzgl. Betriebsstromkosten Heizung VH und abzgl. Betriebsstromkosten Heizung HH"))
                .body("[3].name", equalTo("BetriebsstromHzHH"))
                .body("[3].beschreibung", equalTo(
                        "Betriebsstrom Heizung HH. Ergibt sich aus 3% der Brennstoffkosten für das Hinterhaus"))
                .body("[4].name", equalTo("BetriebsstromHzVH"))
                .body("[4].beschreibung", equalTo(
                        "Betriebsstrom Heizung VH. Ergibt sich aus 3% der Brennstoffkosten für das Vorderhaus"))
                .body("[5].name", equalTo("Gebäudereinigung"))
                .body("[5].beschreibung", equalTo("Gebäudereinigung"))
                .body("[6].name", equalTo("Grundsteuer"))
                .body("[6].beschreibung", equalTo("Grundsteuer"))
                .body("[7].name", equalTo("Müllabfuhr"))
                .body("[7].beschreibung", equalTo("Müllabfuhr/ Müllbeseitigung"))
                .body("[8].name", equalTo("Niederschlagswasser"))
                .body("[8].beschreibung", equalTo("Niederschlagswasser"))
                .body("[9].name", equalTo("Strassenreinigung"))
                .body("[9].beschreibung", equalTo("Strassenreinigung"))
                .body("[10].name", equalTo("Versicherungen"))
                .body("[10].beschreibung", equalTo("Gebäudeversicherung/ Glasversicherung"))
                .body("[11].name", equalTo("Wartung Rauchwarnmelder HH"))
                .body("[11].beschreibung", equalTo("Wartung Rauchwarnmelder Hinterhaus"))
                .body("[12].name", equalTo("Wartung Rauchwarnmelder VH"))
                .body("[12].beschreibung", equalTo("Wartung Rauchwarnmelder Vorderhaus"))
                .body("[13].name", equalTo("Wasserkosten HH"))
                .body("[13].beschreibung", equalTo(
                        "Frischwasser HH/ Verbrauchsmenge ergibt sich aus der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus. Bilde den Quotient aus Verbrauchsmenge und Gesamtmenge und multipliziere mit den Gesamtkosten"))
                .body("[14].name", equalTo("Wasserkosten VH"))
                .body("[14].beschreibung", equalTo(
                        "Frischwasser VH/ Verbrauchsmenge ergibt sich aus dem Gesamtverbrauch abzgl. der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus. Bilde den Quotient aus Verbrauchsmenge und Gesamtmenge und multipliziere mit den Gesamtkosten"));
    }

    private static String token() {
        return given()
                .contentType(ContentType.JSON)
                .body("{\"benutzername\":\"eigentuemer\",\"passwort\":\"bitte-aendern\"}")
                .when()
                .post("/api/auth/login")
                .then()
                .statusCode(200)
                .extract()
                .path("token");
    }
}
