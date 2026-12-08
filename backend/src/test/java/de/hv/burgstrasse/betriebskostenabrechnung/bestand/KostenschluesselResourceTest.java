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
                .body("", hasSize(5))
                .body("[0].schluesselwert", equalTo("direkt"))
                .body("[0].beschreibung", equalTo("Direkte Kostenzuordnung"))
                .body("[1].schluesselwert", equalTo("Mietfläche"))
                .body("[1].beschreibung", equalTo("Umlage nach vermieteter Fläche in Quadratmeter"))
                .body("[2].schluesselwert", equalTo("Personen"))
                .body("[2].beschreibung", equalTo("Anzahl Personen"))
                .body("[3].schluesselwert", equalTo("Wohneinheit"))
                .body("[3].beschreibung", equalTo("Umlage nach Anzahl Wohneinheiten"))
                .body("[4].schluesselwert", equalTo("Wohnfläche"))
                .body("[4].beschreibung", equalTo("Umlage nach Wohnfläche in Quadratmeter"));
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
