package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class BetriebskostenvorauszahlungResourceTest {
    @Test
    void vorauszahlungWirdAngelegtGeaendertUndGeloescht() {
        String token = token();
        int personId = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"vorname\":\"Ada\",\"nachname\":\"Beispiel\"}")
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

        Integer id = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"mieterId":%d,"abrechnungsjahr":2026,"betrag":480.00}
                        """.formatted(mieterId))
                .when()
                .post("/api/betriebskostenvorauszahlungen")
                .then()
                .statusCode(200)
                .body("id", notNullValue())
                .body("mieterId", equalTo(mieterId))
                .body("mieterName", equalTo("Ada Beispiel"))
                .body("abrechnungsjahr", equalTo(2026))
                .body("betrag", equalTo(480.00f))
                .extract()
                .path("id");

        try {
            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"mieterId":%d,"abrechnungsjahr":2026,"betrag":10.00}
                            """.formatted(mieterId))
                    .when()
                    .post("/api/betriebskostenvorauszahlungen")
                    .then()
                    .statusCode(409)
                    .body("meldung", equalTo("Für diesen Mieter ist das Abrechnungsjahr 2026 schon erfasst."));

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"mieterId":%d,"abrechnungsjahr":2027,"betrag":10.00}
                            """.formatted(mieterId))
                    .when()
                    .post("/api/betriebskostenvorauszahlungen")
                    .then()
                    .statusCode(400)
                    .body("meldung", equalTo("Abrechnungsjahr ist nicht angeboten."));

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"mieterId":%d,"abrechnungsjahr":2025,"betrag":240.50}
                            """.formatted(mieterId))
                    .when()
                    .put("/api/betriebskostenvorauszahlungen/" + id)
                    .then()
                    .statusCode(200)
                    .body("abrechnungsjahr", equalTo(2025))
                    .body("betrag", equalTo(240.50f));

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .get("/api/betriebskostenvorauszahlungen")
                    .then()
                    .statusCode(200)
                    .body("find { it.id == " + id + " }.mieterName", equalTo("Ada Beispiel"));

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .delete("/api/mieter/" + mieterId)
                    .then()
                    .statusCode(409);
        } finally {
            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .delete("/api/betriebskostenvorauszahlungen/" + id)
                    .then()
                    .statusCode(204);
        }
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
