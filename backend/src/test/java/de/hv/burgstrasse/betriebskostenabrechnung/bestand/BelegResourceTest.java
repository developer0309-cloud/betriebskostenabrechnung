package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class BelegResourceTest {
    @Test
    void allgemeinstromBelegWirdAngelegt() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/belege/kostenarten")
                .then()
                .statusCode(200)
                .body("", hasSize(15))
                .body("[0].name", equalTo("Abwasserkosten HH"))
                .body("find { it.name == 'Allgemeinstrom' }.name", equalTo("Allgemeinstrom"));

        Integer id = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":123.45,"beschreibung":"Strom","kostenart":"Allgemeinstrom","kennzeichen":"indirekt"}
                        """)
                .when()
                .post("/api/belege")
                .then()
                .statusCode(200)
                .body("id", notNullValue())
                .body("kostenart", equalTo("Allgemeinstrom"))
                .body("kennzeichen", equalTo("indirekt"))
                .body("abrechnungsrelevant", equalTo(true))
                .extract()
                .path("id");

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":10.00,"kostenart":"Allgemeinstrom","kennzeichen":"indirekt","abrechnungsrelevant":false}
                        """)
                .when()
                .put("/api/belege/" + id)
                .then()
                .statusCode(200)
                .body("abrechnungsrelevant", equalTo(false));

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":10.00,"kostenart":"Unbekannt","kennzeichen":"indirekt"}
                        """)
                .when()
                .post("/api/belege")
                .then()
                .statusCode(400)
                .body("meldung", equalTo("Kostenart fehlt oder ist unbekannt."));

        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/api/belege/" + id)
                .then()
                .statusCode(204);
    }

    @Test
    void direkterBelegOhneKostenartWirdAngelegt() {
        String token = token();
        int personId = personAnlegen(token, "Direkt", "Mieter");
        int mieterId = mieterAnlegen(token, personId);

        Integer id = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":50.00,"beschreibung":"Sonder","kennzeichen":"direkt","mieterId":%d}
                        """.formatted(mieterId))
                .when()
                .post("/api/belege")
                .then()
                .statusCode(200)
                .body("id", notNullValue())
                .body("kennzeichen", equalTo("direkt"))
                .body("mieterId", equalTo(mieterId))
                .body("kostenart", nullValue())
                .extract()
                .path("id");

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":50.00,"kostenart":"Allgemeinstrom","kennzeichen":"direkt","mieterId":%d}
                        """.formatted(mieterId))
                .when()
                .put("/api/belege/" + id)
                .then()
                .statusCode(200)
                .body("kostenart", equalTo("Allgemeinstrom"));

        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/api/belege/" + id)
                .then()
                .statusCode(204);

        mieterUndPersonLoeschen(token, mieterId, personId);
    }

    @Test
    void direkterBelegDarfNegativenBetragHaben() {
        String token = token();
        int personId = personAnlegen(token, "Negativ", "Direkt");
        int mieterId = mieterAnlegen(token, personId);

        Integer id = given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":-12.50,"beschreibung":"Korrektur","kennzeichen":"direkt","mieterId":%d}
                        """.formatted(mieterId))
                .when()
                .post("/api/belege")
                .then()
                .statusCode(200)
                .body("betrag", equalTo(-12.5f))
                .body("kennzeichen", equalTo("direkt"))
                .extract()
                .path("id");

        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/api/belege/" + id)
                .then()
                .statusCode(204);

        mieterUndPersonLoeschen(token, mieterId, personId);
    }

    @Test
    void indirekterBelegMitNegativemBetragWirdAbgelehnt() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("""
                        {"abrechnungsjahr":2026,"betrag":-1.00,"kostenart":"Allgemeinstrom","kennzeichen":"indirekt"}
                        """)
                .when()
                .post("/api/belege")
                .then()
                .statusCode(400)
                .body("meldung", equalTo("Betrag fehlt oder ist negativ."));
    }

    @Test
    void gebaeudeListeBleibtErreichbar() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/gebaeude")
                .then()
                .statusCode(200)
                .body("size()", equalTo(2))
                .body("find { it.kuerzel == 'VH' }.beschreibung", equalTo("Vorderhaus"))
                .body("find { it.kuerzel == 'HH' }.beschreibung", equalTo("Hinterhaus"));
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

    private static int personAnlegen(String token, String vorname, String nachname) {
        return given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"vorname\":\"%s\",\"nachname\":\"%s\"}".formatted(vorname, nachname))
                .when()
                .post("/api/personen")
                .then()
                .statusCode(200)
                .extract()
                .path("id");
    }

    private static int mieterAnlegen(String token, int personId) {
        return given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"personIds\":[" + personId + "]}")
                .when()
                .post("/api/mieter")
                .then()
                .statusCode(200)
                .extract()
                .path("id");
    }

    private static void mieterUndPersonLoeschen(String token, int mieterId, int personId) {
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
