package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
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
    void erstellenOhneRelevanteVertraegeLiefertErrorMitProtokoll() {
        String token = token();
        Response antwort = given()
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/abrechnung/2025/erstellen")
                .then()
                .statusCode(200)
                .body("status", equalTo("Error"))
                .body("protokolldatei", notNullValue())
                .body("abrechnungsdatei", nullValue())
                .extract()
                .response();

        String protokolldatei = antwort.jsonPath().getString("protokolldatei");
        String protokoll =
                new String(Base64.getDecoder().decode(protokolldatei), StandardCharsets.UTF_8);
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Abrechnung erstellen für Kalenderjahr 2025"));
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("aktive Mietverträge im Abrechnungsjahrzeitraum"));
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Berechnung Allgemeinstrom"));
        org.hamcrest.MatcherAssert.assertThat(protokoll, containsString("Jahresdauer:"));
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Allgemeinstrom Belegbetrag:"));
        org.hamcrest.MatcherAssert.assertThat(
                protokoll, containsString("Keine relevanten Mietverträge"));
        org.hamcrest.MatcherAssert.assertThat(protokoll, containsString("Fehler:"));
        assertTrue(protokoll.length() > 0);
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
