package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AnredeTest {
    @Test
    void erkenntHerrUndFrau() {
        assertEquals(Anrede.HERR, Anrede.von("Herr").orElseThrow());
        assertEquals(Anrede.FRAU, Anrede.von(" Frau ").orElseThrow());
        assertTrue(Anrede.von(null).isEmpty());
        assertTrue(Anrede.von("").isEmpty());
        assertTrue(Anrede.von("Dr.").isEmpty());
    }

    @Test
    void jsonWertIstBezeichnung() {
        assertEquals("Herr", Anrede.HERR.bezeichnung());
        assertEquals(Anrede.FRAU, Anrede.vonJson("Frau"));
        assertEquals(null, Anrede.vonJson(null));
        assertThrows(IllegalArgumentException.class, () -> Anrede.vonJson("Divers"));
    }
}
