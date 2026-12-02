package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AbrechnungErstellenResourceTest {
    @Test
    void erstellenLiefertOkMitProtokollUndPdf() {
        String token = token();
        Response antwort = given()
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/abrechnung/2025/erstellen")
                .then()
                .statusCode(200)
                .body("status", equalTo("OK"))
                .body("protokolldatei", notNullValue())
                .body("abrechnungsdatei", notNullValue())
                .extract()
                .response();

        String protokolldatei = antwort.jsonPath().getString("protokolldatei");
        String abrechnungsdatei = antwort.jsonPath().getString("abrechnungsdatei");
        String protokoll =
                new String(Base64.getDecoder().decode(protokolldatei), StandardCharsets.UTF_8);
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Abrechnung erstellen für Kalenderjahr 2025"));
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Berechnung Allgemeinstrom"));
        org.hamcrest.MatcherAssert.assertThat(protokoll, containsString("Jahresdauer:"));
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Allgemeinstrom Belegbetrag:"));

        byte[] pdf = Base64.getDecoder().decode(abrechnungsdatei);
        org.hamcrest.MatcherAssert.assertThat(
                new String(pdf, StandardCharsets.US_ASCII), startsWith("%PDF-"));
        assertTrue(pdf.length > 0);
    }

    @Test
    void erstellenOhneTokenIstUnauthorized() {
        given().when().post("/api/abrechnung/2025/erstellen").then().statusCode(401);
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
