package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AbrechnungsjahrResourceTest {
    @Test
    void angeboteneAbrechnungsjahreWerdenAufgelistet() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/abrechnungsjahre")
                .then()
                .statusCode(200)
                .body("", hasSize(2))
                .body("[0].jahr", equalTo(2025))
                .body("[0].von", equalTo("2025-01-01"))
                .body("[0].bis", equalTo("2025-12-31"))
                .body("[1].jahr", equalTo(2026))
                .body("[1].von", equalTo("2026-01-01"))
                .body("[1].bis", equalTo("2026-12-31"));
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
