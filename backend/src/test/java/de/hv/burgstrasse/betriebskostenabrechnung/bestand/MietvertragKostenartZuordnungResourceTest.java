package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class MietvertragKostenartZuordnungResourceTest {
    @Test
    void zuordnungWirdAngelegtAufgelistetUndGeloescht_doppelteKostenartIstKonflikt() {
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
        Integer zuordnungId = null;
        try {
            vertragId = given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body(vertrag(mieterId))
                    .when()
                    .post("/api/mietvertraege")
                    .then()
                    .statusCode(200)
                    .extract()
                    .path("id");

            zuordnungId = given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"kostenart":"Allgemeinstrom","kostenschluessel":"Wohnfläche"}
                            """)
                    .when()
                    .post("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(200)
                    .body("id", notNullValue())
                    .body("mietvertragId", equalTo(vertragId))
                    .body("kostenart", equalTo("Allgemeinstrom"))
                    .body("kostenschluessel", equalTo("Wohnfläche"))
                    .body("kostenschluesselBeschreibung", equalTo("Umlage nach Wohnfläche in Quadratmeter"))
                    .extract()
                    .path("id");

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"kostenart":"Allgemeinstrom","kostenschluessel":"Personen"}
                            """)
                    .when()
                    .post("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(409)
                    .body("meldung", equalTo("Diese Kostenart ist für den Mietvertrag schon zugeordnet."));

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"kostenart":"Unbekannt","kostenschluessel":"Wohnfläche"}
                            """)
                    .when()
                    .post("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(400)
                    .body("meldung", equalTo("Kostenart fehlt oder ist unbekannt."));

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"kostenart":"Allgemeinstrom","kostenschluessel":"Unbekannt"}
                            """)
                    .when()
                    .post("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(400)
                    .body("meldung", equalTo("Kostenschlüssel fehlt oder ist unbekannt."));

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .get("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(200)
                    .body("", hasSize(1))
                    .body("[0].id", equalTo(zuordnungId))
                    .body("[0].kostenart", equalTo("Allgemeinstrom"));

            given()
                    .header("Authorization", "Bearer " + token)
                    .contentType(ContentType.JSON)
                    .body("""
                            {"kostenart":"BetriebsstromHzHH","kostenschluessel":"Wohnfläche"}
                            """)
                    .when()
                    .post("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(200);

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .get("/api/mietvertraege/kostenart-zuordnungen")
                    .then()
                    .statusCode(200)
                    .body("findAll { it.mietvertragId == '" + vertragId + "' }", hasSize(2))
                    .body("findAll { it.mietvertragId == '" + vertragId + "' }.kostenart", equalTo(
                            java.util.List.of("Allgemeinstrom", "BetriebsstromHzHH")))
                    .body("find { it.id == " + zuordnungId + " }.kuerzel", notNullValue())
                    .body("find { it.id == " + zuordnungId + " }.bezeichnung", notNullValue())
                    .body("find { it.id == " + zuordnungId + " }.vertragsbeginn", equalTo("2026-01-01"))
                    .body("find { it.id == " + zuordnungId + " }.mieterName", equalTo("Ada Beispiel"))
                    .body("find { it.id == " + zuordnungId + " }.kostenschluessel", equalTo("Wohnfläche"));

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .delete("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen/" + zuordnungId)
                    .then()
                    .statusCode(204);

            Integer restId = given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .get("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(200)
                    .body("", hasSize(1))
                    .body("[0].kostenart", equalTo("BetriebsstromHzHH"))
                    .extract()
                    .path("[0].id");

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .delete("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen/" + restId)
                    .then()
                    .statusCode(204);

            given()
                    .header("Authorization", "Bearer " + token)
                    .when()
                    .get("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen")
                    .then()
                    .statusCode(200)
                    .body("", hasSize(0));

            zuordnungId = null;
        } finally {
            if (zuordnungId != null && vertragId != null) {
                given()
                        .header("Authorization", "Bearer " + token)
                        .when()
                        .delete("/api/mietvertraege/" + encode(vertragId) + "/kostenart-zuordnungen/" + zuordnungId)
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
        }
    }

    private static String vertrag(int mieterId) {
        return """
                {
                  "mieteinheitId": 1,
                  "mieterId": %d,
                  "vertragsbeginn": "2026-01-01",
                  "vertragsende": "2027-12-31"
                }
                """.formatted(mieterId);
    }

    private static String encode(String id) {
        return id.replace(" ", "%20");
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
