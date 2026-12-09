package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/**
 * Erzeugt die Abrechnungs-PDF. Die erste Seite ist das Deckblatt „01 Gesamtergebnis“,
 * optisch an der Referenz-Gestaltung orientiert (Typografie, Kacheln, Farben).
 */
public final class AbrechnungPdf {
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final NumberFormat BETRAG = NumberFormat.getNumberInstance(Locale.GERMANY);

    /** Teal-Akzent wie in der Referenz. */
    private static final float[] TEAL = {0.05f, 0.55f, 0.52f};
    /** Dunkles Navy für Titel und Hauptwerte. */
    private static final float[] NAVY = {0.10f, 0.16f, 0.25f};
    /** Sekundärtext. */
    private static final float[] MUTED = {0.45f, 0.50f, 0.55f};
    /** Kachel-Hintergrund grau. */
    private static final float[] TILE_GRAY = {0.945f, 0.957f, 0.965f};
    /** Kachel-Hintergrund positiv (Gutschrift). */
    private static final float[] TILE_GREEN = {0.91f, 0.953f, 0.941f};
    /** Kachel-Hintergrund Nachzahlung. */
    private static final float[] TILE_ROSE = {0.98f, 0.93f, 0.93f};
    private static final float[] ROSE = {0.65f, 0.22f, 0.25f};
    private static final float[] LINE = {0.88f, 0.90f, 0.92f};
    private static final float[] BAR_TRACK = {0.93f, 0.94f, 0.95f};

    private static final float MARGIN = 44f;
    private static final float RADIUS = 10f;

    static {
        BETRAG.setMinimumFractionDigits(2);
        BETRAG.setMaximumFractionDigits(2);
    }

    private AbrechnungPdf() {}

    /** PDF-Bytes mit Deckblatt aus {@link Abrechnungsdaten} und Liegenschaftsadresse. */
    public static byte[] erzeugen(Abrechnungsdaten daten, String liegenschaftAdresse) {
        Objects.requireNonNull(daten, "daten");
        String adresse = liegenschaftAdresse == null || liegenschaftAdresse.isBlank()
                ? ""
                : liegenschaftAdresse.trim();
        try (PDDocument dokument = new PDDocument();
                ByteArrayOutputStream ausgabe = new ByteArrayOutputStream()) {
            PDPage seite = new PDPage(PDRectangle.A4);
            dokument.addPage(seite);
            zeichneDeckblatt(dokument, seite, daten, adresse);
            dokument.save(ausgabe);
            return ausgabe.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Abrechnungs-PDF konnte nicht erzeugt werden", ex);
        }
    }

    static BigDecimal summeUmlagen(Abrechnungsdaten daten) {
        return daten.getUmlagenNachKostenart().values().stream()
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal summeVorauszahlungen(Abrechnungsdaten daten) {
        return daten.getVertraege().stream()
                .map(Abrechnungsdaten.Vertrag::getVorauszahlung)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal summeUmgelegt(Abrechnungsdaten daten) {
        return daten.getUmgelegtNachKostenart().values().stream()
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** {@code Vorauszahlungen − Umgelegt}. Negativ → Nachzahlung, sonst Gutschrift. */
    static String differenzTitel(BigDecimal differenz) {
        return differenz.compareTo(BigDecimal.ZERO) < 0 ? "Nachzahlung" : "Gutschrift";
    }

    static BigDecimal differenzBetrag(BigDecimal vorauszahlungen, BigDecimal umgelegt) {
        return vorauszahlungen.subtract(umgelegt);
    }

    static String formatBetrag(BigDecimal betrag) {
        return BETRAG.format(betrag == null ? BigDecimal.ZERO : betrag);
    }

    static String formatEuro(BigDecimal betrag) {
        return formatBetrag(betrag) + " EUR";
    }

    private static void zeichneDeckblatt(
            PDDocument dokument, PDPage seite, Abrechnungsdaten daten, String adresse)
            throws IOException {
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

        BigDecimal betriebskosten = summeUmlagen(daten);
        BigDecimal vorauszahlungen = summeVorauszahlungen(daten);
        BigDecimal umgelegt = summeUmgelegt(daten);
        BigDecimal differenz = differenzBetrag(vorauszahlungen, umgelegt);
        String differenzTitel = differenzTitel(differenz);
        BigDecimal differenzAnzeige = differenz.abs();
        boolean gutschrift = differenz.compareTo(BigDecimal.ZERO) >= 0;

        float pageW = seite.getMediaBox().getWidth();
        float pageH = seite.getMediaBox().getHeight();
        float contentW = pageW - 2 * MARGIN;

        try (PDPageContentStream cs = new PDPageContentStream(dokument, seite)) {
            // Kopfzeile
            float y = pageH - 57f;
            fillText(cs, bold, 10f, MARGIN, y, "BETRIEBSKOSTENABRECHNUNG", TEAL);
            String jahr = Integer.toString(daten.getAbrechnungsjahr());
            float jahrW = textWidth(bold, 14f, jahr);
            fillText(cs, bold, 14f, pageW - MARGIN - jahrW, y, jahr, NAVY);

            // Großer Titel (Spec: 01 Gesamtergebnis; Referenz setzt 01 in die Fußzeile)
            y = pageH - 101f;
            fillText(cs, bold, 32f, MARGIN, y, "Gesamtergebnis", NAVY);

            y = pageH - 130f;
            if (!adresse.isEmpty()) {
                fillText(cs, regular, 15f, MARGIN, y, adresse, MUTED);
            }

            y = pageH - 163f;
            fillText(cs, bold, 9f, MARGIN, y, "ABRECHNUNGSZEITRAUM", MUTED);
            y = pageH - 182f;
            fillText(cs, regular, 12f, MARGIN, y, formatZeitraum(daten.getZeitraum()), NAVY);

            // 2x2 Kacheln
            float gap = 16f;
            float tileW = (contentW - gap) / 2f;
            float tileH = 78f;
            float tileTop = pageH - 220f;
            float leftX = MARGIN;
            float rightX = MARGIN + tileW + gap;

            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    leftX,
                    tileTop - tileH,
                    tileW,
                    tileH,
                    "Betriebskosten",
                    betriebskosten,
                    TILE_GRAY,
                    MUTED,
                    NAVY);
            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    rightX,
                    tileTop - tileH,
                    tileW,
                    tileH,
                    "Vorauszahlungen",
                    vorauszahlungen,
                    TILE_GRAY,
                    MUTED,
                    NAVY);

            float row2Top = tileTop - tileH - gap;
            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    leftX,
                    row2Top - tileH,
                    tileW,
                    tileH,
                    "Umgelegt",
                    umgelegt,
                    TILE_GRAY,
                    MUTED,
                    NAVY);
            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    rightX,
                    row2Top - tileH,
                    tileW,
                    tileH,
                    differenzTitel,
                    differenzAnzeige,
                    gutschrift ? TILE_GREEN : TILE_ROSE,
                    gutschrift ? TEAL : ROSE,
                    gutschrift ? TEAL : ROSE);

            // Vergleichsbalken (gleiche Daten, Referenz-Layout)
            float sectionY = row2Top - tileH - 48f;
            fillText(
                    cs,
                    bold,
                    13f,
                    MARGIN,
                    sectionY,
                    "Vorauszahlungen und umgelegte Betriebskosten",
                    NAVY);

            BigDecimal barMax = vorauszahlungen.max(umgelegt).max(BigDecimal.ONE);
            float barY1 = sectionY - 52f;
            zeichneBalkenzeile(
                    cs,
                    bold,
                    regular,
                    MARGIN,
                    barY1,
                    contentW,
                    "Vorauszahlungen",
                    vorauszahlungen,
                    barMax,
                    NAVY);
            float barY2 = barY1 - 60f;
            zeichneBalkenzeile(
                    cs,
                    bold,
                    regular,
                    MARGIN,
                    barY2,
                    contentW,
                    "Umgelegt",
                    umgelegt,
                    barMax,
                    TEAL);

            // Ermittlungsbox
            float boxH = 64f;
            float boxY = barY2 - 28f - boxH;
            float[] boxFill = gutschrift ? TILE_GREEN : TILE_ROSE;
            float[] boxAccent = gutschrift ? TEAL : ROSE;
            roundedRect(cs, MARGIN, boxY, contentW, boxH, RADIUS, boxFill, null);
            fillText(
                    cs,
                    bold,
                    9f,
                    MARGIN + 16f,
                    boxY + boxH - 18f,
                    "ERMITTLUNG DER " + differenzTitel.toUpperCase(Locale.GERMAN),
                    boxAccent);
            String gleichung = formatEuro(vorauszahlungen) + "  -  " + formatEuro(umgelegt);
            fillText(cs, regular, 15f, MARGIN + 16f, boxY + 18f, gleichung, NAVY);
            String ergebnis = formatEuro(differenzAnzeige);
            float ergebnisW = textWidth(bold, 18f, ergebnis);
            fillText(cs, bold, 18f, pageW - MARGIN - 16f - ergebnisW, boxY + 18f, ergebnis, boxAccent);

            // Fußzeile
            float footerY = 44f;
            cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
            cs.setLineWidth(0.8f);
            cs.moveTo(MARGIN, footerY + 18f);
            cs.lineTo(pageW - MARGIN, footerY + 18f);
            cs.stroke();
            String links = (adresse.isEmpty() ? "" : adresse + "  /  ")
                    + "Abrechnungsjahr "
                    + daten.getAbrechnungsjahr();
            fillText(cs, regular, 9f, MARGIN, footerY, links, MUTED);
            String rechts = "01  /  Gesamtergebnis";
            float rechtsW = textWidth(regular, 9f, rechts);
            fillText(cs, regular, 9f, pageW - MARGIN - rechtsW, footerY, rechts, MUTED);
        }
    }

    private static void zeichneKachel(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float y,
            float w,
            float h,
            String titel,
            BigDecimal betrag,
            float[] hintergrund,
            float[] titelFarbe,
            float[] wertFarbe)
            throws IOException {
        roundedRect(cs, x, y, w, h, RADIUS, hintergrund, null);
        fillText(cs, bold, 12f, x + 16f, y + h - 24f, titel, titelFarbe);
        String zahl = formatBetrag(betrag);
        fillText(cs, bold, 27f, x + 16f, y + 22f, zahl, wertFarbe);
        float eurW = textWidth(regular, 10f, "EUR");
        fillText(cs, regular, 10f, x + w - 16f - eurW, y + 24f, "EUR", MUTED);
    }

    private static void zeichneBalkenzeile(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float y,
            float w,
            String label,
            BigDecimal wert,
            BigDecimal max,
            float[] balkenFarbe)
            throws IOException {
        fillText(cs, regular, 11f, x, y + 18f, label, MUTED);
        String betrag = formatEuro(wert);
        float betragW = textWidth(bold, 11f, betrag);
        fillText(cs, bold, 11f, x + w - betragW, y + 18f, betrag, NAVY);

        float barH = 10f;
        float barY = y;
        roundedRect(cs, x, barY, w, barH, 5f, BAR_TRACK, null);
        float ratio = max.compareTo(BigDecimal.ZERO) == 0
                ? 0f
                : wert.divide(max, 4, java.math.RoundingMode.HALF_UP).floatValue();
        float fillW = Math.max(0f, Math.min(w, w * ratio));
        if (fillW > 1f) {
            roundedRect(cs, x, barY, fillW, barH, 5f, balkenFarbe, null);
        }
    }

    private static void roundedRect(
            PDPageContentStream cs,
            float x,
            float y,
            float w,
            float h,
            float r,
            float[] fill,
            float[] stroke)
            throws IOException {
        float radius = Math.min(r, Math.min(w, h) / 2f);
        cs.moveTo(x + radius, y);
        cs.lineTo(x + w - radius, y);
        cs.curveTo(x + w, y, x + w, y, x + w, y + radius);
        cs.lineTo(x + w, y + h - radius);
        cs.curveTo(x + w, y + h, x + w, y + h, x + w - radius, y + h);
        cs.lineTo(x + radius, y + h);
        cs.curveTo(x, y + h, x, y + h, x, y + h - radius);
        cs.lineTo(x, y + radius);
        cs.curveTo(x, y, x, y, x + radius, y);
        cs.closePath();
        if (fill != null) {
            cs.setNonStrokingColor(fill[0], fill[1], fill[2]);
            if (stroke != null) {
                cs.setStrokingColor(stroke[0], stroke[1], stroke[2]);
                cs.fillAndStroke();
            } else {
                cs.fill();
            }
        } else if (stroke != null) {
            cs.setStrokingColor(stroke[0], stroke[1], stroke[2]);
            cs.stroke();
        }
    }

    private static void fillText(
            PDPageContentStream cs,
            PDType1Font font,
            float size,
            float x,
            float y,
            String inhalt,
            float[] rgb)
            throws IOException {
        cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(inhalt == null ? "" : inhalt);
        cs.endText();
    }

    private static float textWidth(PDType1Font font, float size, String text) throws IOException {
        return font.getStringWidth(text == null ? "" : text) / 1000f * size;
    }

    private static String formatZeitraum(Abrechnungsdaten.Zeitraum zeitraum) {
        if (zeitraum == null || zeitraum.von() == null || zeitraum.bis() == null) {
            return "";
        }
        return zeitraum.von().format(DATUM) + " - " + zeitraum.bis().format(DATUM);
    }
}
