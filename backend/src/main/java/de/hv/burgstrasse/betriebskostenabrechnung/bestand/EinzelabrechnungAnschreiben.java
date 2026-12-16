package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.IOException;
import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;

/**
 * Anschreiben im A4-Hochformat vor jeder Einzelabrechnung, ausgelegt für Briefkuvert mit
 * Sichtfenster nach DIN 680 (Adressfeld nach DIN 5008 Form B).
 *
 * <p>Briefanrede: Personen des Mieters, sortiert Frau → Herr → ohne Anrede, dann Nachname.
 * Ohne Anrede: Fallback {@code Sehr geehrte/r} bzw. {@code sehr geehrte/r} + Nachname. Ohne
 * Personen: {@code Sehr geehrte Damen und Herren,}.
 */
final class EinzelabrechnungAnschreiben {
    /** A4 Hochformat (Portrait). */
    private static final PDRectangle A4_PORTRAIT = PDRectangle.A4;
    private static final float MM = 72f / 25.4f;

    /**
     * Adressfenster DIN 5008 Form B: 20 mm vom linken Rand, 45 mm von oben, 85 × 45 mm – sichtbar
     * im Fensterumschlag DIN 680.
     */
    private static final float FENSTER_LINKS = 20f * MM;
    private static final float FENSTER_OBEN = 45f * MM;
    private static final float FENSTER_BREITE = 85f * MM;
    private static final float FENSTER_HOEHE = 45f * MM;

    /**
     * Feste Absenderzeilen fürs Fenster: „E-Mail:“ und Adresse bewusst in einer Zeile (kein
     * Auto-Umbruch dazwischen).
     */
    private static final List<String> ABSENDER_ZEILEN = List.of(
            "Christine Weiler, Postfach 1213, 61102 Bad Vilbel,",
            "E-Mail: info@hv-burgstrasse.de");
    private static final String EMPFAENGER_STRASSE = "Burgstrasse 37";
    private static final String EMPFAENGER_ORT = "60316 Frankfurt am Main";
    /** Orts-/Adressanteil der Anschreiben-Überschrift (ohne Gebäude/Lage der Einheit). */
    private static final String UEBERSCHRIFT_ORT_ADRESSE = "60316 Frankfurt/M., Burgstraße 37";

    private static final float MARGIN = 25f * MM;
    private static final float[] NAVY = {0.10f, 0.16f, 0.25f};
    private static final float[] MUTED = {0.35f, 0.40f, 0.45f};
    private static final float[] LINE = {0.55f, 0.58f, 0.62f};

    private EinzelabrechnungAnschreiben() {}

    /**
     * Fügt eine Portrait-Seite „Anschreiben“ für den Mietvertrag ein (Absender/Empfänger im
     * Fensterbereich, Erstellungsdatum der Abrechnung).
     */
    static void einfuegen(
            PDDocument dokument,
            Abrechnungsdaten daten,
            Abrechnungsdaten.Vertrag vertrag,
            String liegenschaftAdresse,
            String appVersion,
            LocalDate erstellungsdatum)
            throws IOException {
        PDPage seite = new PDPage(A4_PORTRAIT);
        dokument.addPage(seite);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        float pageW = A4_PORTRAIT.getWidth();
        float pageH = A4_PORTRAIT.getHeight();

        try (PDPageContentStream cs = new PDPageContentStream(dokument, seite)) {
            zeichneFensteradresse(cs, bold, regular, pageH, vertrag);
            float y = zeichneDatumUndBetreff(
                    cs,
                    bold,
                    regular,
                    pageW,
                    pageH,
                    daten.getAbrechnungsjahr(),
                    erstellungsdatum,
                    vertrag);
            y = zeichneBrieftext(cs, regular, pageW, y, vertrag, daten.getAbrechnungsjahr());
            zeichneGruss(cs, regular, y);
            AbrechnungPdf.zeichneFusszeile(
                    cs,
                    regular,
                    pageW,
                    liegenschaftAdresse,
                    daten.getAbrechnungsjahr(),
                    appVersion,
                    erstellungsdatum,
                    "Anschreiben");
        }
    }

    private static void zeichneFensteradresse(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float pageH,
            Abrechnungsdaten.Vertrag vertrag)
            throws IOException {
        float fensterObenY = pageH - FENSTER_OBEN;
        float absenderY = fensterObenY - 10f;
        float absenderSize = 7f;
        for (String roh : ABSENDER_ZEILEN) {
            String zeile = fuerHelvetica(roh);
            AbrechnungPdf.fillTextPublic(cs, regular, absenderSize, FENSTER_LINKS, absenderY, zeile, MUTED);
            absenderY -= 9f;
        }
        float linieY = absenderY + 4f;
        cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
        cs.setLineWidth(0.6f);
        cs.moveTo(FENSTER_LINKS, linieY);
        cs.lineTo(FENSTER_LINKS + FENSTER_BREITE, linieY);
        cs.stroke();

        float empfaengerY = linieY - 14f;
        float fensterUnten = fensterObenY - FENSTER_HOEHE;
        String mieter = vertrag.getMieter() == null || vertrag.getMieter().isBlank()
                ? "-"
                : fuerHelvetica(vertrag.getMieter().trim());
        List<String> mieterZeilen = umbrechen(bold, 10f, mieter, FENSTER_BREITE);
        for (String zeile : mieterZeilen) {
            if (empfaengerY < fensterUnten + 8f) {
                break;
            }
            AbrechnungPdf.fillTextPublic(cs, bold, 10f, FENSTER_LINKS, empfaengerY, zeile, NAVY);
            empfaengerY -= 13f;
        }
        if (empfaengerY >= fensterUnten + 8f) {
            AbrechnungPdf.fillTextPublic(
                    cs, regular, 10f, FENSTER_LINKS, empfaengerY, EMPFAENGER_STRASSE, NAVY);
            empfaengerY -= 13f;
        }
        if (empfaengerY >= fensterUnten + 8f) {
            AbrechnungPdf.fillTextPublic(
                    cs, regular, 10f, FENSTER_LINKS, empfaengerY, EMPFAENGER_ORT, NAVY);
        }
    }

    private static float zeichneDatumUndBetreff(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float pageW,
            float pageH,
            int abrechnungsjahr,
            LocalDate erstellungsdatum,
            Abrechnungsdaten.Vertrag vertrag)
            throws IOException {
        // Briefbeginn unterhalb des Fensters / Faltbereichs (~105 mm von oben, DIN 5008).
        float y = pageH - 105f * MM;
        String datumText = "Bad Vilbel, " + erstellungsdatum.format(AbrechnungPdf.DATUM);
        float datumW = AbrechnungPdf.textWidthPublic(regular, 11f, datumText);
        AbrechnungPdf.fillTextPublic(
                cs, regular, 11f, pageW - MARGIN - datumW, y, fuerHelvetica(datumText), NAVY);

        y -= 28f;
        String zeile1 = "Betriebs-/Nebenkostenabrechnung für das Jahr " + abrechnungsjahr;
        AbrechnungPdf.fillTextPublic(cs, bold, 12f, MARGIN, y, fuerHelvetica(zeile1), NAVY);
        y -= 16f;
        String zeile2 = ueberschriftLage(vertrag);
        AbrechnungPdf.fillTextPublic(cs, bold, 11f, MARGIN, y, fuerHelvetica(zeile2), NAVY);
        return y - 22f;
    }

    /**
     * Zweite Überschriftzeile: PLZ/Ort, Adresse, Gebäudebeschreibung und
     * Mieteinheit-Bezeichnung (Lage), z. B. {@code 60316 Frankfurt/M., Burgstraße 37, Vorderhaus, 1. OG}.
     */
    static String ueberschriftLage(Abrechnungsdaten.Vertrag vertrag) {
        StringBuilder lage = new StringBuilder(UEBERSCHRIFT_ORT_ADRESSE);
        if (vertrag != null) {
            String haus = vertrag.getGebaeudeBeschreibung();
            if (haus != null && !haus.isBlank()) {
                lage.append(", ").append(haus.trim());
            }
            String einheit = vertrag.getMieteinheitBezeichnung();
            if (einheit != null && !einheit.isBlank()) {
                lage.append(", ").append(einheit.trim());
            }
        }
        return lage.toString();
    }

    private static float zeichneBrieftext(
            PDPageContentStream cs,
            PDType1Font regular,
            float pageW,
            float y,
            Abrechnungsdaten.Vertrag vertrag,
            int abrechnungsjahr)
            throws IOException {
        float contentW = pageW - 2 * MARGIN;
        for (String anredeZeile : briefanredeZeilen(vertrag)) {
            y -= 15f;
            AbrechnungPdf.fillTextPublic(
                    cs, regular, 11f, MARGIN, y, fuerHelvetica(anredeZeile), NAVY);
        }
        y -= 16f;

        String wohneinheit = vertrag.getMieteinheit() == null || vertrag.getMieteinheit().isBlank()
                ? "Ihrer Wohnung"
                : "der Wohneinheit " + vertrag.getMieteinheit().trim();
        String absatz1 = "anbei erhalten Sie die Betriebskostenabrechnung für das Jahr "
                + abrechnungsjahr
                + " zu "
                + wohneinheit
                + " in der "
                + EMPFAENGER_STRASSE
                + ", "
                + EMPFAENGER_ORT
                + ".";
        y = schreibeAbsatz(cs, regular, 11f, MARGIN, y, contentW, fuerHelvetica(absatz1), 14f);

        String absatz2 =
                "Die Einzelabrechnung und eine Erläuterung zur Berechnung Ihres Kostenanteils "
                        + "finden Sie auf den folgenden Seiten.";
        return schreibeAbsatz(cs, regular, 11f, MARGIN, y, contentW, fuerHelvetica(absatz2), 18f);
    }

    /**
     * Briefanredezeilen je Person (Komma am Ende). Sortierung: Frau, Herr, ohne Anrede; dann
     * Nachname (deutsches Collator). Erste Zeile großes „Sehr“, weitere kleines „sehr“.
     * Fallback ohne Anrede: {@code Sehr geehrte/r} / {@code sehr geehrte/r} + Nachname.
     */
    static List<String> briefanredeZeilen(Abrechnungsdaten.Vertrag vertrag) {
        List<Abrechnungsdaten.Briefperson> personen = vertrag == null
                ? List.of()
                : sortiereBriefpersonen(vertrag.getBriefpersonen());
        if (personen.isEmpty()) {
            return List.of("Sehr geehrte Damen und Herren,");
        }
        List<String> zeilen = new ArrayList<>(personen.size());
        for (int i = 0; i < personen.size(); i++) {
            zeilen.add(briefanredeZeile(personen.get(i), i == 0));
        }
        return zeilen;
    }

    static List<Abrechnungsdaten.Briefperson> sortiereBriefpersonen(
            List<Abrechnungsdaten.Briefperson> personen) {
        if (personen == null || personen.isEmpty()) {
            return List.of();
        }
        Collator collator = Collator.getInstance(Locale.GERMAN);
        collator.setStrength(Collator.PRIMARY);
        return personen.stream()
                .sorted(Comparator
                        .comparingInt((Abrechnungsdaten.Briefperson p) -> anredeRang(p.anrede()))
                        .thenComparing(
                                p -> p.nachname() == null ? "" : p.nachname(), collator))
                .toList();
    }

    private static int anredeRang(Anrede anrede) {
        if (anrede == Anrede.FRAU) {
            return 0;
        }
        if (anrede == Anrede.HERR) {
            return 1;
        }
        return 2;
    }

    private static String briefanredeZeile(Abrechnungsdaten.Briefperson person, boolean erste) {
        String nachname = person.nachname() == null ? "" : person.nachname().trim();
        if (person.anrede() == Anrede.FRAU) {
            String sehr = erste ? "Sehr geehrte" : "sehr geehrte";
            return sehr + " Frau " + nachname + ",";
        }
        if (person.anrede() == Anrede.HERR) {
            String sehr = erste ? "Sehr geehrter" : "sehr geehrter";
            return sehr + " Herr " + nachname + ",";
        }
        // Fallback ohne Anrede: geschlechtsneutral „geehrte/r“
        String sehr = erste ? "Sehr geehrte/r" : "sehr geehrte/r";
        return sehr + " " + nachname + ",";
    }

    private static void zeichneGruss(PDPageContentStream cs, PDType1Font regular, float y)
            throws IOException {
        AbrechnungPdf.fillTextPublic(
                cs, regular, 11f, MARGIN, y, fuerHelvetica("Mit freundlichen Grüßen"), NAVY);
        y -= 36f;
        AbrechnungPdf.fillTextPublic(cs, regular, 11f, MARGIN, y, "Christine Weiler", NAVY);
    }

    private static float schreibeAbsatz(
            PDPageContentStream cs,
            PDType1Font font,
            float size,
            float x,
            float y,
            float maxW,
            String text,
            float nachAbstand)
            throws IOException {
        List<String> zeilen = umbrechen(font, size, text, maxW);
        for (String zeile : zeilen) {
            y -= 15f;
            AbrechnungPdf.fillTextPublic(cs, font, size, x, y, zeile, NAVY);
        }
        return y - nachAbstand;
    }

    private static List<String> umbrechen(PDType1Font font, float size, String text, float maxW)
            throws IOException {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> zeilen = new ArrayList<>();
        String[] woerter = text.split("\\s+");
        StringBuilder aktuell = new StringBuilder();
        for (String wort : woerter) {
            String kandidat = aktuell.isEmpty() ? wort : aktuell + " " + wort;
            if (AbrechnungPdf.textWidthPublic(font, size, kandidat) <= maxW) {
                aktuell.setLength(0);
                aktuell.append(kandidat);
            } else {
                if (!aktuell.isEmpty()) {
                    zeilen.add(aktuell.toString());
                }
                aktuell.setLength(0);
                aktuell.append(wort);
            }
        }
        if (!aktuell.isEmpty()) {
            zeilen.add(aktuell.toString());
        }
        return zeilen;
    }

    /** Ersetzt Zeichen, die Helvetica/WinAnsi nicht kennt. */
    private static String fuerHelvetica(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String vorbereitet = text
                .replace('\u2212', '-')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace('\u00A0', ' ')
                .replace('\u201E', '"')
                .replace('\u201C', '"')
                .replace('\u201D', '"')
                .replace('\u201A', '\'')
                .replace('\u2018', '\'')
                .replace('\u2019', '\'');
        StringBuilder sicher = new StringBuilder(vorbereitet.length());
        for (int i = 0; i < vorbereitet.length(); i++) {
            char c = vorbereitet.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t' || WinAnsiEncoding.INSTANCE.contains(c)) {
                sicher.append(c == '\t' ? ' ' : c);
            } else {
                sicher.append('?');
            }
        }
        return sicher.toString();
    }
}
