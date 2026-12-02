package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ProtokollTest {
    @Test
    void zeilenWerdenMitZeilenendeGesammelt() {
        Protokoll protokoll = new Protokoll();
        protokoll.zeile("Erste");
        protokoll.zeile("Jahr %d", 2025);
        assertEquals("Erste\nJahr 2025\n", protokoll.text());
    }
}
