package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class MietvertragResourceTest {
    @Test
    void vertragWirdAngelegtGeaendertUndGeloescht() {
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

        String vertragId = null;
        try {
            vertragId = given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body(vertrag(mieterId, "2026-01-01", "2027-12-31"))
                    .when()
                    .post("/api/mietvertraege")
                    .then()
                    .statusCode(200)
                    .body("id", equalTo("VH-EG-1"))
                    .body("mieterId", equalTo(mieterId))
                    .body("mieterName", equalTo("Ada Beispiel"))
                    .body("vertragsbeginn", equalTo("2026-01-01"))
                    .body("vertragsende", equalTo("2027-12-31"))
                    .extract()
                    .path("id");

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body(vertrag(mieterId, "2026-06-01", "2027-06-30"))
                    .when()
                    .put("/api/mietvertraege/" + vertragId)
                    .then()
                    .statusCode(200)
                    .body("id", equalTo(vertragId))
                    .body("vertragsbeginn", equalTo("2026-06-01"))
                    .body("vertragsende", equalTo("2027-06-30"));
        } finally {
            if (vertragId != null) {
                given()
                        .header("Authorization", "Bearer " + token)
                        .when()
                        .delete("/api/mietvertraege/" + vertragId)
                        .then()
                        .statusCode(204);
            }
        }
    }

    private static String vertrag(int mieterId, String beginn, String ende) {
        return """
                {
                  "mieteinheitId": 1,
                  "mieterId": %d,
                  "vertragsbeginn": "%s",
                  "vertragsende": "%s"
                }
                """.formatted(mieterId, beginn, ende);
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
