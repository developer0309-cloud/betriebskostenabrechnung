package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class KonstanteResourceTest {
    @Test
    void liegenschaftsflaecheWirdAufgelistet() {
        String token = token();
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/konstanten")
                .then()
                .statusCode(200)
                .body("", hasSize(7))
                .body("[0].kuerzel", equalTo("LFl"))
                .body("[0].beschreibung", equalTo("Liegenschaftsfläche"))
                .body("[0].wert", equalTo(554.30f))
                .body("[1].kuerzel", equalTo("MietFlHH"))
                .body("[1].beschreibung", equalTo("Mietfläche Hinterhaus"))
                .body("[1].wert", equalTo(174.85f))
                .body("[2].kuerzel", equalTo("MietFlVH"))
                .body("[2].beschreibung", equalTo("Mietfläche Vorderhaus"))
                .body("[2].wert", equalTo(379.45f))
                .body("[3].kuerzel", equalTo("RWMHH"))
                .body("[3].beschreibung", equalTo("Rauchwarnmelder Hinterhaus"))
                .body("[3].wert", equalTo(8.00f))
                .body("[4].kuerzel", equalTo("RWMVH"))
                .body("[4].beschreibung", equalTo("Rauchwarnmelder Vorderhaus"))
                .body("[4].wert", equalTo(13.00f))
                .body("[5].kuerzel", equalTo("WohnFlHH"))
                .body("[5].beschreibung", equalTo("Wohnfläche Hinterhaus"))
                .body("[5].wert", equalTo(128.73f))
                .body("[6].kuerzel", equalTo("WohnFlVH"))
                .body("[6].beschreibung", equalTo("Wohnfläche Vorderhaus"))
                .body("[6].wert", equalTo(379.45f));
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
