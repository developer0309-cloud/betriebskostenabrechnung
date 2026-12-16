package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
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
 * Textteil aus {@code /templates/nachzahlung.md}, {@code gutschrift.md} oder
 * {@code ausgeglichen.md} je nach {@link Abrechnungsdaten.Vertrag#saldo()}.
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

    private static final String RES_NACHZAHLUNG = "/templates/nachzahlung.md";
    private static final String RES_GUTSCHRIFT = "/templates/gutschrift.md";
    private static final String RES_AUSGEGLICHEN = "/templates/ausgeglichen.md";

    private static final float MARGIN = 25f * MM;
    private static final float FOOTER_Y = 32f;
    private static final float BODY_SIZE = 9.5f;
    private static final float BODY_LINE = 12f;
    private static final float TABLE_ROW_H = 14f;
    private static final float[] NAVY = {0.10f, 0.16f, 0.25f};
    private static final float[] MUTED = {0.35f, 0.40f, 0.45f};
    private static final float[] LINE = {0.55f, 0.58f, 0.62f};
    private static final float[] TABLE_HEADER_BG = {0.945f, 0.957f, 0.965f};
    private static final float[] TABLE_ROW_ALT = {0.98f, 0.985f, 0.99f};
    private static final float[] TABLE_EMPH_BG = {0.91f, 0.953f, 0.941f};

    private EinzelabrechnungAnschreiben() {}

    /**
     * Fügt eine Portrait-Seite „Anschreiben“ für den Mietvertrag ein (Absender/Empfänger im
     * Fensterbereich, Erstellungsdatum der Abrechnung, Textvorlage nach Saldo).
     */
    static void einfuegen(
            PDDocument dokument,
            Abrechnungsdaten daten,
            Abrechnungsdaten.Vertrag vertrag,
            String liegenschaftAdresse,
            String appVersion,
            LocalDate erstellungsdatum)
            throws IOException {
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        float pageW = A4_PORTRAIT.getWidth();
        float pageH = A4_PORTRAIT.getHeight();
        float bottom = FOOTER_Y + 28f;

        PDPage seite = neueSeite(dokument);
        PDPageContentStream cs = new PDPageContentStream(dokument, seite);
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

        for (String anredeZeile : briefanredeZeilen(vertrag)) {
            if (y - BODY_LINE < bottom) {
                cs = neueSeiteNachFuss(
                        cs, dokument, regular, pageW, liegenschaftAdresse, daten, appVersion, erstellungsdatum);
                y = pageH - MARGIN - 12f;
            }
            y -= BODY_LINE;
            AbrechnungPdf.fillTextPublic(
                    cs, regular, BODY_SIZE, MARGIN, y, fuerHelvetica(anredeZeile), NAVY);
        }
        y -= 8f;

        String vorlage = ersetzePlatzhalter(
                ladeVorlage(vorlageRessource(vertrag)),
                daten,
                vertrag,
                erstellungsdatum);
        cs = zeichneVorlagetext(
                cs,
                dokument,
                bold,
                regular,
                pageW,
                pageH,
                bottom,
                y,
                vorlage,
                liegenschaftAdresse,
                daten,
                appVersion,
                erstellungsdatum);

        AbrechnungPdf.zeichneFusszeile(
                cs,
                regular,
                pageW,
                liegenschaftAdresse,
                daten.getAbrechnungsjahr(),
                appVersion,
                erstellungsdatum,
                "Anschreiben");
        cs.close();
    }

    /** Wählt die Textvorlage anhand des Vertragssaldos (Kostenanteil − Vorauszahlung). */
    static String vorlageRessource(Abrechnungsdaten.Vertrag vertrag) {
        if (vertrag == null) {
            return RES_AUSGEGLICHEN;
        }
        int cmp = vertrag.saldo().compareTo(BigDecimal.ZERO);
        if (cmp > 0) {
            return RES_NACHZAHLUNG;
        }
        if (cmp < 0) {
            return RES_GUTSCHRIFT;
        }
        return RES_AUSGEGLICHEN;
    }

    static String ersetzePlatzhalter(
            String roh,
            Abrechnungsdaten daten,
            Abrechnungsdaten.Vertrag vertrag,
            LocalDate erstellungsdatum) {
        BigDecimal kostenanteil = vertrag == null
                ? BigDecimal.ZERO
                : vertrag.summeFinalerKostenanteile();
        BigDecimal voraus = vertrag == null || vertrag.getVorauszahlung() == null
                ? BigDecimal.ZERO
                : vertrag.getVorauszahlung();
        BigDecimal saldo = vertrag == null ? BigDecimal.ZERO : vertrag.saldo();
        String mieter = vertrag == null || vertrag.getMieter() == null || vertrag.getMieter().isBlank()
                ? "-"
                : vertrag.getMieter().trim();
        int jahr = daten == null ? 0 : daten.getAbrechnungsjahr();
        String frist = erstellungsdatum == null
                ? "-"
                : erstellungsdatum.plusDays(14).format(AbrechnungPdf.DATUM);

        return roh
                .replace("<Abrechnungsjahr>", Integer.toString(jahr))
                .replace("<Kostenanteil>", AbrechnungPdf.formatBetrag(kostenanteil))
                .replace("<Vorauszahlungen>", AbrechnungPdf.formatBetrag(voraus))
                .replace("<Nachzahlung>", AbrechnungPdf.formatBetrag(saldo.abs()))
                .replace("<Gutschrift>", AbrechnungPdf.formatBetrag(saldo.abs()))
                .replace("[Erstelldatum + 14 Tage]", frist)
                .replace("[Mieter]", mieter);
    }

    private static PDPageContentStream zeichneVorlagetext(
            PDPageContentStream cs,
            PDDocument dokument,
            PDType1Font bold,
            PDType1Font regular,
            float pageW,
            float pageH,
            float bottom,
            float y,
            String vorlage,
            String liegenschaftAdresse,
            Abrechnungsdaten daten,
            String appVersion,
            LocalDate erstellungsdatum)
            throws IOException {
        float contentW = pageW - 2 * MARGIN;
        String[] zeilen = vorlage.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        int i = 0;
        while (i < zeilen.length) {
            String roh = zeilen[i] == null ? "" : zeilen[i];
            if (istTabellenzeile(roh)) {
                List<String[]> tabelle = new ArrayList<>();
                while (i < zeilen.length && istTabellenzeile(zeilen[i])) {
                    String z = zeilen[i].trim();
                    if (!istTabellenTrenner(z)) {
                        tabelle.add(tabellenZellen(z));
                    }
                    i++;
                }
                RenderZustand zustand = zeichneErgebnistabelle(
                        cs,
                        dokument,
                        bold,
                        regular,
                        pageW,
                        pageH,
                        bottom,
                        y,
                        contentW,
                        tabelle,
                        liegenschaftAdresse,
                        daten,
                        appVersion,
                        erstellungsdatum);
                cs = zustand.cs();
                y = zustand.y() - 10f;
                continue;
            }

            if (roh.isBlank()) {
                y -= 4f;
                i++;
                continue;
            }

            boolean fett = roh.contains("**");
            String text = fuerHelvetica(bereinigeMarkdown(roh));
            PDType1Font font = fett ? bold : regular;
            List<String> umgebrochen = umbrechen(font, BODY_SIZE, text, contentW);
            for (String teil : umgebrochen) {
                if (y - BODY_LINE < bottom) {
                    cs = neueSeiteNachFuss(
                            cs,
                            dokument,
                            regular,
                            pageW,
                            liegenschaftAdresse,
                            daten,
                            appVersion,
                            erstellungsdatum);
                    y = pageH - MARGIN - 12f;
                }
                y -= BODY_LINE;
                AbrechnungPdf.fillTextPublic(cs, font, BODY_SIZE, MARGIN, y, teil, NAVY);
            }
            i++;
        }
        return cs;
    }

    private static RenderZustand zeichneErgebnistabelle(
            PDPageContentStream cs,
            PDDocument dokument,
            PDType1Font bold,
            PDType1Font regular,
            float pageW,
            float pageH,
            float bottom,
            float y,
            float contentW,
            List<String[]> tabelle,
            String liegenschaftAdresse,
            Abrechnungsdaten daten,
            String appVersion,
            LocalDate erstellungsdatum)
            throws IOException {
        if (tabelle.isEmpty()) {
            return new RenderZustand(cs, y);
        }
        float posW = contentW * 0.62f;
        float betragW = contentW - posW;
        float[] colW = {posW, betragW};
        boolean[] rechts = {false, true};

        float noetig = tabelle.size() * TABLE_ROW_H + 4f;
        if (y - noetig < bottom) {
            cs = neueSeiteNachFuss(
                    cs, dokument, regular, pageW, liegenschaftAdresse, daten, appVersion, erstellungsdatum);
            y = pageH - MARGIN - 12f;
        }

        for (int r = 0; r < tabelle.size(); r++) {
            String[] zellen = tabelle.get(r);
            boolean kopf = r == 0;
            boolean betont = !kopf && (zellen[0].contains("Nachzahl") || zellen[0].contains("Guthaben"));
            float rowY = y - TABLE_ROW_H;
            float[] bg = kopf ? TABLE_HEADER_BG : (betont ? TABLE_EMPH_BG : (r % 2 == 0 ? TABLE_ROW_ALT : null));
            if (bg != null) {
                fuelleRechteck(cs, MARGIN, rowY, contentW, TABLE_ROW_H, bg);
            }
            PDType1Font font = kopf || betont ? bold : regular;
            float[] farbe = kopf ? MUTED : NAVY;
            float cursor = MARGIN;
            for (int c = 0; c < 2; c++) {
                String zelle = fuerHelvetica(c < zellen.length ? zellen[c] : "");
                float pad = 6f;
                float maxW = colW[c] - 2f * pad;
                String text = kuerze(font, BODY_SIZE, zelle, maxW);
                float textX = rechts[c]
                        ? cursor + colW[c] - pad - AbrechnungPdf.textWidthPublic(font, BODY_SIZE, text)
                        : cursor + pad;
                AbrechnungPdf.fillTextPublic(cs, font, BODY_SIZE, textX, rowY + 4f, text, farbe);
                cursor += colW[c];
            }
            y = rowY;
        }
        return new RenderZustand(cs, y);
    }

    private static boolean istTabellenzeile(String zeile) {
        return zeile != null && zeile.trim().startsWith("|");
    }

    private static boolean istTabellenTrenner(String zeile) {
        String t = zeile.replace("|", "").replace(":", "").replace("-", "").trim();
        return t.isEmpty();
    }

    private static String[] tabellenZellen(String zeile) {
        String t = zeile.trim();
        if (t.startsWith("|")) {
            t = t.substring(1);
        }
        if (t.endsWith("|")) {
            t = t.substring(0, t.length() - 1);
        }
        String[] teile = t.split("\\|", -1);
        String links = bereinigeMarkdown(teile.length > 0 ? teile[0].trim() : "");
        String rechts = bereinigeMarkdown(teile.length > 1 ? teile[1].trim() : "");
        return new String[] {links, rechts};
    }

    private static String bereinigeMarkdown(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("**", "").trim();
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
        return y - 14f;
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
        String sehr = erste ? "Sehr geehrte/r" : "sehr geehrte/r";
        return sehr + " " + nachname + ",";
    }

    private static PDPageContentStream neueSeiteNachFuss(
            PDPageContentStream alt,
            PDDocument dokument,
            PDType1Font regular,
            float pageW,
            String liegenschaftAdresse,
            Abrechnungsdaten daten,
            String appVersion,
            LocalDate erstellungsdatum)
            throws IOException {
        AbrechnungPdf.zeichneFusszeile(
                alt,
                regular,
                pageW,
                liegenschaftAdresse,
                daten.getAbrechnungsjahr(),
                appVersion,
                erstellungsdatum,
                "Anschreiben");
        alt.close();
        return new PDPageContentStream(dokument, neueSeite(dokument));
    }

    private static PDPage neueSeite(PDDocument dokument) {
        PDPage seite = new PDPage(A4_PORTRAIT);
        dokument.addPage(seite);
        return seite;
    }

    private static String ladeVorlage(String ressource) throws IOException {
        InputStream stream = EinzelabrechnungAnschreiben.class.getResourceAsStream(ressource);
        if (stream == null) {
            throw new IOException("Vorlage nicht gefunden: " + ressource);
        }
        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder text = new StringBuilder();
            String zeile;
            while ((zeile = reader.readLine()) != null) {
                if (!text.isEmpty()) {
                    text.append('\n');
                }
                text.append(zeile);
            }
            return text.toString();
        }
    }

    private static void fuelleRechteck(
            PDPageContentStream cs, float x, float y, float w, float h, float[] rgb)
            throws IOException {
        cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
        cs.addRect(x, y, w, h);
        cs.fill();
    }

    private static String kuerze(PDType1Font font, float size, String text, float maxW)
            throws IOException {
        if (text == null) {
            return "";
        }
        if (AbrechnungPdf.textWidthPublic(font, size, text) <= maxW) {
            return text;
        }
        String ellipsis = "...";
        StringBuilder builder = new StringBuilder(text);
        while (!builder.isEmpty()
                && AbrechnungPdf.textWidthPublic(font, size, builder + ellipsis) > maxW) {
            builder.deleteCharAt(builder.length() - 1);
        }
        return builder + ellipsis;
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

    private record RenderZustand(PDPageContentStream cs, float y) {}
}
