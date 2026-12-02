package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

/**
 * Sammelt Zeilen für die Abrechnungs-Protokolldatei (UTF-8-Text, später Base64 im Response).
 */
public final class Protokoll {
    private final StringBuilder zeilen = new StringBuilder();

    /** Hängt eine Zeile an (ohne abschließendes Zeilenende im Argument). */
    public Protokoll zeile(String text) {
        zeilen.append(text).append('\n');
        return this;
    }

    /** Formatiert und hängt eine Zeile an ({@link String#format}). */
    public Protokoll zeile(String format, Object... args) {
        return zeile(String.format(format, args));
    }

    /** Gesamter Protokolltext (UTF-8 bereit für Base64). */
    public String text() {
        return zeilen.toString();
    }

    @Override
    public String toString() {
        return text();
    }
}
