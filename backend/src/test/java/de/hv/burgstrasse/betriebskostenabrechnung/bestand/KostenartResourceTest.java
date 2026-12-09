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
                .body("", hasSize(13))
                .body("[0].name", equalTo("Abwasserkosten VH"))
                .body("[0].beschreibung", equalTo(
                        "Schmutzwasser VH/ Gewichte die Gesamtkosten mit dem Quotienten aus der Frischwasserberechnung"))
                .body("[1].name", equalTo("Allgemeinstrom"))
                .body("[1].beschreibung", equalTo(
                        "Allgemeinstrom abzgl. Betriebsstromkosten Heizung VH und abzgl. Betriebsstromkosten Heizung HH"))
                .body("[2].name", equalTo("BetriebsstromHzHH"))
                .body("[2].beschreibung", equalTo(
                        "Betriebsstrom Heizung HH. Ergibt sich aus 3% der Brennstoffkosten für das Hinterhaus"))
                .body("[3].name", equalTo("BetriebsstromHzVH"))
                .body("[3].beschreibung", equalTo(
                        "Betriebsstrom Heizung VH. Ergibt sich aus 3% der Brennstoffkosten für das Vorderhaus"))
                .body("[4].name", equalTo("Gebäudereinigung"))
                .body("[4].beschreibung", equalTo("Gebäudereinigung"))
                .body("[5].name", equalTo("Grundsteuer"))
                .body("[5].beschreibung", equalTo("Grundsteuer"))
                .body("[6].name", equalTo("Müllabfuhr"))
                .body("[6].beschreibung", equalTo("Müllabfuhr/ Müllbeseitigung"))
                .body("[7].name", equalTo("Niederschlagswasser"))
                .body("[7].beschreibung", equalTo("Niederschlagswasser"))
                .body("[8].name", equalTo("Strassenreinigung"))
                .body("[8].beschreibung", equalTo("Strassenreinigung"))
                .body("[9].name", equalTo("Versicherungen"))
                .body("[9].beschreibung", equalTo("Gebäudeversicherung/ Glasversicherung"))
                .body("[10].name", equalTo("Wartung Rauchwarnmelder HH"))
                .body("[10].beschreibung", equalTo("Wartung Rauchwarnmelder Hinterhaus"))
                .body("[11].name", equalTo("Wartung Rauchwarnmelder VH"))
                .body("[11].beschreibung", equalTo("Wartung Rauchwarnmelder Vorderhaus"))
                .body("[12].name", equalTo("Wasserkosten VH"))
                .body("[12].beschreibung", equalTo(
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
