package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AbrechnungspruefungResourceTest {
    @Test
    void unbekanntesJahrScheitertAmAbrechnungsjahr() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/abrechnung/1999/pruefung")
                .then()
                .statusCode(200)
                .body("jahr", equalTo(1999))
                .body("abrechnungMoeglich", equalTo(false))
                .body("punkte", hasSize(14))
                .body("punkte.find { it.code == 'ABRECHNUNGSJAHR' }.bestanden", equalTo(false));
    }

    @Test
    void leererBestandScheitertAnBelegen() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/abrechnung/2025/pruefung")
                .then()
                .statusCode(200)
                .body("jahr", equalTo(2025))
                .body("abrechnungMoeglich", equalTo(false))
                .body("punkte", hasSize(14))
                .body("punkte.code", hasItem("BELEGE"))
                .body("punkte.code", hasItem("VERTRAEGE_OHNE_UEBERLAPPUNG"))
                .body("punkte.code", hasItem("EINHEITEN_STAMMDATEN"))
                .body("punkte.code", hasItem("BELEGE_GUELTIG"))
                .body("punkte.code", hasItem("ALLGEMEINSTROM_SCHLUESSEL"))
                .body("punkte.code", hasItem("NIEDERSCHLAGSWASSER_SCHLUESSEL"))
                .body("punkte.code", hasItem("MUELLABFUHR_SCHLUESSEL"))
                .body("punkte.code", hasItem("STRASSENREINIGUNG_SCHLUESSEL"))
                .body("punkte.code", hasItem("GRUNDSTEUER_SCHLUESSEL"))
                .body("punkte.code", hasItem("VERSICHERUNGEN_SCHLUESSEL"))
                .body("punkte.code", hasItem("GEBAEUDEREINIGUNG_SCHLUESSEL"))
                .body("punkte.find { it.code == 'BELEGE' }.bestanden", equalTo(false))
                .body("punkte.find { it.code == 'BELEGE_GUELTIG' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'ALLGEMEINSTROM_SCHLUESSEL' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'NIEDERSCHLAGSWASSER_SCHLUESSEL' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'MUELLABFUHR_SCHLUESSEL' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'STRASSENREINIGUNG_SCHLUESSEL' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'GRUNDSTEUER_SCHLUESSEL' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'VERSICHERUNGEN_SCHLUESSEL' }.bestanden", equalTo(true))
                .body("punkte.find { it.code == 'GEBAEUDEREINIGUNG_SCHLUESSEL' }.bestanden", equalTo(true));
    }

    @Test
    void vollstaendigeDatenlageBesteht() {
        String token = token();
        int personId = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"vorname\":\"Voll\",\"nachname\":\"Daten\"}")
                .when()
                .post("/api/personen")
                .then()
                .statusCode(200)
                .extract()
                .path("id");
        int mieterId = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"personIds\":[" + personId + "]}")
                .when()
                .post("/api/mieter")
                .then()
                .statusCode(200)
                .extract()
                .path("id");

        String vertragId = null;
        Integer belegId = null;
        try {
            vertragId = given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {
                              "mieteinheitId": 1,
                              "mieterId": %d,
                              "vertragsbeginn": "2025-01-01",
                              "vertragsende": "2025-12-31"
                            }
                            """.formatted(mieterId))
                    .when()
                    .post("/api/mietvertraege")
                    .then()
                    .statusCode(200)
                    .extract()
                    .path("id");

            belegId = given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {
                              "abrechnungsjahr": 2025,
                              "betrag": 10.00,
                              "kostenart": "Allgemeinstrom",
                              "kennzeichen": "indirekt"
                            }
                            """)
                    .when()
                    .post("/api/belege")
                    .then()
                    .statusCode(200)
                    .extract()
                    .path("id");

            Integer zuordnungId = given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"kostenart":"Allgemeinstrom","kostenschluessel":"Wohnfläche"}
                            """)
                    .when()
                    .post("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(200)
                    .extract()
                    .path("id");

            try {
                given()
                        .header("Authorization", "Bearer " + token)
                        .when()
                        .get("/api/abrechnung/2025/pruefung")
                        .then()
                        .statusCode(200)
                        .body("abrechnungMoeglich", equalTo(true))
                        .body("mietvertraege", hasSize(1))
                        .body("punkte.find { it.code == 'BELEGE' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'VERTRAEGE_OHNE_UEBERLAPPUNG' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'EINHEITEN_STAMMDATEN' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'BELEGE_GUELTIG' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'ALLGEMEINSTROM_SCHLUESSEL' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'NIEDERSCHLAGSWASSER_SCHLUESSEL' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'MUELLABFUHR_SCHLUESSEL' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'STRASSENREINIGUNG_SCHLUESSEL' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'GRUNDSTEUER_SCHLUESSEL' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'VERSICHERUNGEN_SCHLUESSEL' }.bestanden", equalTo(true))
                        .body("punkte.find { it.code == 'GEBAEUDEREINIGUNG_SCHLUESSEL' }.bestanden", equalTo(true));
            } finally {
                given()
                        .header("Authorization", "Bearer " + token)
                        .when()
                        .delete("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen/" + zuordnungId)
                        .then()
                        .statusCode(204);
            }
        } finally {
            if (belegId != null) {
                given()
                        .header("Authorization", "Bearer " + token)
                        .when()
                        .delete("/api/belege/" + belegId)
                        .then()
                        .statusCode(204);
            }
            if (vertragId != null) {
                given()
                        .header("Authorization", "Bearer " + token)
                        .when()
                        .delete("/api/mietvertraege/" + encode(vertragId))
                        .then()
                        .statusCode(204);
            }
            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .delete("/api/mieter/" + mieterId)
                    .then()
                    .statusCode(204);
            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .delete("/api/personen/" + personId)
                    .then()
                    .statusCode(204);
        }
    }

    private static String encode(String wert) {
        return URLEncoder.encode(wert, StandardCharsets.UTF_8);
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
