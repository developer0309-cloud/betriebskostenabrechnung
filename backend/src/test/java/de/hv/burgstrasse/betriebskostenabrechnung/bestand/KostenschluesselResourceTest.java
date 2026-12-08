package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class KostenschluesselResourceTest {
    @Test
    void bekannteKostenschluesselWerdenAufgelistet() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/kostenschluessel")
                .then()
                .statusCode(200)
                .body("", hasSize(6))
                .body("[0].schluesselwert", equalTo("Anzahl Rauchwarnmelder"))
                .body("[0].beschreibung", equalTo("Umlage nach Anzahl der installierten Rauchwarnmelder"))
                .body("[1].schluesselwert", equalTo("direkt"))
                .body("[1].beschreibung", equalTo("Direkte Kostenzuordnung"))
                .body("[2].schluesselwert", equalTo("Mietfläche"))
                .body("[2].beschreibung", equalTo("Umlage nach vermieteter Fläche in Quadratmeter"))
                .body("[3].schluesselwert", equalTo("Personen"))
                .body("[3].beschreibung", equalTo("Anzahl Personen"))
                .body("[4].schluesselwert", equalTo("Wohneinheit"))
                .body("[4].beschreibung", equalTo("Umlage nach Anzahl Wohneinheiten"))
                .body("[5].schluesselwert", equalTo("Wohnfläche"))
                .body("[5].beschreibung", equalTo("Umlage nach Wohnfläche in Quadratmeter"));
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
