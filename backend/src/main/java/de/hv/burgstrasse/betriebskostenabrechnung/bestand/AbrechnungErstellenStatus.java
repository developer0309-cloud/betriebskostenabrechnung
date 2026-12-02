package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

/**
 * Fachlicher Status der Abrechnungserstellung.
 * Unabhängig vom HTTP-Status: OK und Error werden als HTTP 200 mit Body geliefert.
 */
public enum AbrechnungErstellenStatus {
    OK,
    Error
}
