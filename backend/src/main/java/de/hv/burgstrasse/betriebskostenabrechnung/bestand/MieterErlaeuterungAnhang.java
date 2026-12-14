package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;

/**
 * Hängt die Mieter-Erläuterung ({@code docs/kostenanteil-berechnung-mieter.md}) als PDF-Seiten
 * im A4-Hochformat an die Abrechnung an.
 */
final class MieterErlaeuterungAnhang {
    private static final String RESOURCE = "/docs/kostenanteil-berechnung-mieter.md";
    /** A4 Hochformat (Portrait). */
    private static final PDRectangle A4_PORTRAIT = PDRectangle.A4;
    private static final float MARGIN = 36f;
    private static final float FOOTER_Y = 32f;
    private static final float[] TEAL = {0.05f, 0.55f, 0.52f};
    private static final float[] NAVY = {0.10f, 0.16f, 0.25f};
    private static final float[] MUTED = {0.45f, 0.50f, 0.55f};
    private static final float[] LINE = {0.88f, 0.90f, 0.92f};

    private MieterErlaeuterungAnhang() {}

    static void anhaengen(
            PDDocument dokument,
            Abrechnungsdaten daten,
            String adresse,
            String appVersion,
            LocalDate erstelltAm)
            throws IOException {
        List<String> zeilen = ladeMarkdownZeilen();
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        float pageW = A4_PORTRAIT.getWidth();
        float pageH = A4_PORTRAIT.getHeight();
        float contentW = pageW - 2 * MARGIN;
        float bottom = FOOTER_Y + 28f;

        PDPage seite = neueSeite(dokument);
        PDPageContentStream cs = new PDPageContentStream(dokument, seite);
        float y = zeichneKopf(cs, bold, regular, pageW, pageH, daten.getAbrechnungsjahr());

        for (String roh : zeilen) {
            String zeile = roh == null ? "" : roh;
            if (zeile.trim().equals("---")) {
                y -= 10f;
                if (y < bottom) {
                    cs = neueSeiteNachFuss(
                            cs, dokument, bold, regular, pageW, pageH, daten, adresse, appVersion, erstelltAm);
                    y = zeichneKopf(cs, bold, regular, pageW, pageH, daten.getAbrechnungsjahr());
                }
                cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
                cs.setLineWidth(0.7f);
                cs.moveTo(MARGIN, y);
                cs.lineTo(pageW - MARGIN, y);
                cs.stroke();
                y -= 14f;
                continue;
            }
            if (zeile.isBlank()) {
                y -= 8f;
                continue;
            }

            Stil stil = stilFuer(zeile);
            String text = bereinigeMarkdown(zeile);
            if (text.isBlank()) {
                continue;
            }
            float fontSize = stil.fontSize;
            float lineH = stil.lineHeight;
            PDType1Font font = stil.bold ? bold : regular;
            float indent = stil.indent;
            float maxW = contentW - indent;

            List<String> umgebrochen = umbrechen(font, fontSize, text, maxW);
            for (String teil : umgebrochen) {
                if (y - lineH < bottom) {
                    cs = neueSeiteNachFuss(
                            cs, dokument, bold, regular, pageW, pageH, daten, adresse, appVersion, erstelltAm);
                    y = zeichneKopf(cs, bold, regular, pageW, pageH, daten.getAbrechnungsjahr());
                }
                y -= lineH;
                AbrechnungPdf.fillTextPublic(
                        cs, font, fontSize, MARGIN + indent, y, teil, stil.farbe);
            }
            y -= stil.nachAbstand;
        }

        AbrechnungPdf.zeichneFusszeile(
                cs,
                regular,
                pageW,
                adresse,
                daten.getAbrechnungsjahr(),
                appVersion,
                erstelltAm,
                "Erläuterung Kostenanteil");
        cs.close();
    }

    private static PDPageContentStream neueSeiteNachFuss(
            PDPageContentStream alt,
            PDDocument dokument,
            PDType1Font bold,
            PDType1Font regular,
            float pageW,
            float pageH,
            Abrechnungsdaten daten,
            String adresse,
            String appVersion,
            LocalDate erstelltAm)
            throws IOException {
        AbrechnungPdf.zeichneFusszeile(
                alt,
                regular,
                pageW,
                adresse,
                daten.getAbrechnungsjahr(),
                appVersion,
                erstelltAm,
                "Erläuterung Kostenanteil");
        alt.close();
        PDPage seite = neueSeite(dokument);
        return new PDPageContentStream(dokument, seite);
    }

    private static PDPage neueSeite(PDDocument dokument) {
        PDPage seite = new PDPage(A4_PORTRAIT);
        dokument.addPage(seite);
        return seite;
    }

    private static float zeichneKopf(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float pageW,
            float pageH,
            int jahr)
            throws IOException {
        float y = pageH - 48f;
        AbrechnungPdf.fillTextPublic(cs, bold, 10f, MARGIN, y, "BETRIEBSKOSTENABRECHNUNG", TEAL);
        String jahrText = Integer.toString(jahr);
        float jahrW = AbrechnungPdf.textWidthPublic(bold, 14f, jahrText);
        AbrechnungPdf.fillTextPublic(cs, bold, 14f, pageW - MARGIN - jahrW, y, jahrText, NAVY);
        y = pageH - 88f;
        AbrechnungPdf.fillTextPublic(cs, bold, 22f, MARGIN, y, "Erläuterung für Mieter", NAVY);
        y = pageH - 112f;
        AbrechnungPdf.fillTextPublic(
                cs, regular, 11f, MARGIN, y, "Wie Ihr Kostenanteil berechnet wird", MUTED);
        return y - 18f;
    }

    private static List<String> ladeMarkdownZeilen() throws IOException {
        InputStream stream = MieterErlaeuterungAnhang.class.getResourceAsStream(RESOURCE);
        if (stream == null) {
            throw new IOException("Ressource nicht gefunden: " + RESOURCE);
        }
        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            List<String> zeilen = new ArrayList<>();
            String zeile;
            while ((zeile = reader.readLine()) != null) {
                zeilen.add(zeile);
            }
            return zeilen;
        }
    }

    private static Stil stilFuer(String zeile) {
        String t = zeile.trim();
        if (t.startsWith("# ")) {
            return new Stil(20f, 24f, 6f, 0f, true, NAVY);
        }
        if (t.startsWith("## ")) {
            return new Stil(14f, 18f, 8f, 0f, true, NAVY);
        }
        if (t.startsWith("### ")) {
            return new Stil(11f, 15f, 4f, 0f, true, TEAL);
        }
        if (t.startsWith("> ")) {
            return new Stil(10f, 14f, 4f, 16f, false, NAVY);
        }
        if (t.startsWith("- ") || t.startsWith("* ")) {
            return new Stil(10f, 14f, 2f, 12f, false, NAVY);
        }
        if (t.startsWith("|")) {
            return new Stil(9f, 12f, 2f, 8f, false, MUTED);
        }
        if (t.matches("^\\d+\\.\\s+.*")) {
            return new Stil(10f, 14f, 2f, 12f, false, NAVY);
        }
        return new Stil(10.5f, 14.5f, 4f, 0f, false, NAVY);
    }

    private static String bereinigeMarkdown(String zeile) {
        String t = zeile.trim();
        if (t.startsWith("# ")) {
            t = t.substring(2);
        } else if (t.startsWith("## ")) {
            t = t.substring(3);
        } else if (t.startsWith("### ")) {
            t = t.substring(4);
        } else if (t.startsWith("> ")) {
            t = t.substring(2);
        } else if (t.startsWith("- ") || t.startsWith("* ")) {
            t = "- " + t.substring(2);
        }
        if (t.startsWith("|")) {
            t = t.replace("|", "  ").replaceAll("-{3,}", "").trim();
            if (t.isBlank()) {
                return "";
            }
        }
        return fuerHelvetica(t.replace("**", "").replace("`", ""));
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
                .replace('\u2248', '~') // ≈
                .replace('\u00A0', ' ')
                .replace('\u2022', '-')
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

    private record Stil(
            float fontSize,
            float lineHeight,
            float nachAbstand,
            float indent,
            boolean bold,
            float[] farbe) {}
}
