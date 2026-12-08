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
                .body("", hasSize(11))
                .body("[0].name", equalTo("Allgemeinstrom"))
                .body("[0].beschreibung", equalTo(
                        "Allgemeinstrom abzgl. Betriebsstromkosten Heizung VH und abzgl. Betriebsstromkosten Heizung HH"))
                .body("[1].name", equalTo("BetriebsstromHzHH"))
                .body("[1].beschreibung", equalTo(
                        "Betriebsstrom Heizung HH. Ergibt sich aus 3% der Brennstoffkosten für das Hinterhaus"))
                .body("[2].name", equalTo("BetriebsstromHzVH"))
                .body("[2].beschreibung", equalTo(
                        "Betriebsstrom Heizung VH. Ergibt sich aus 3% der Brennstoffkosten für das Vorderhaus"))
                .body("[3].name", equalTo("Gebäudereinigung"))
                .body("[3].beschreibung", equalTo("Gebäudereinigung"))
                .body("[4].name", equalTo("Grundsteuer"))
                .body("[4].beschreibung", equalTo("Grundsteuer"))
                .body("[5].name", equalTo("Müllabfuhr"))
                .body("[5].beschreibung", equalTo("Müllabfuhr/ Müllbeseitigung"))
                .body("[6].name", equalTo("Niederschlagswasser"))
                .body("[6].beschreibung", equalTo("Niederschlagswasser"))
                .body("[7].name", equalTo("Strassenreinigung"))
                .body("[7].beschreibung", equalTo("Strassenreinigung"))
                .body("[8].name", equalTo("Versicherungen"))
                .body("[8].beschreibung", equalTo("Gebäudeversicherung/ Glasversicherung"))
                .body("[9].name", equalTo("Wartung Rauchwarnmelder HH"))
                .body("[9].beschreibung", equalTo("Wartung Rauchwarnmelder Hinterhaus"))
                .body("[10].name", equalTo("Wartung Rauchwarnmelder VH"))
                .body("[10].beschreibung", equalTo("Wartung Rauchwarnmelder Vorderhaus"));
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
