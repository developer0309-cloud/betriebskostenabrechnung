package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.IOException;
import java.time.LocalDate;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/**
 * Titelseite (A4-Hochformat) als erste Seite der Abrechnungs-PDF: Jahr, Objekt, Absender —
 * ruhiges Layout in Navy/Teal, ohne Zier-Effekte.
 */
final class AbrechnungTitelseite {
    private static final PDRectangle A4_PORTRAIT = PDRectangle.A4;
    private static final float MM = 72f / 25.4f;
    private static final float ACCENT_W = 14f * MM;
    private static final float MARGIN_L = ACCENT_W + 22f * MM;
    private static final float MARGIN_R = 22f * MM;
    private static final float MARGIN_Y = 28f * MM;

    private static final float[] TEAL = {0.05f, 0.55f, 0.52f};
    private static final float[] NAVY = {0.10f, 0.16f, 0.25f};
    private static final float[] MUTED = {0.45f, 0.50f, 0.55f};
    private static final float[] PANEL = {0.965f, 0.972f, 0.978f};
    private static final float[] LINE = {0.88f, 0.90f, 0.92f};

    private static final String ORT = "60316 Frankfurt am Main";
    private static final String ABSENDER = "Christine Weiler";
    private static final String EMAIL = "info@hv-burgstrasse.de";

    private AbrechnungTitelseite() {}

    static void einfuegen(
            PDDocument dokument,
            Abrechnungsdaten daten,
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
        String adresse = liegenschaftAdresse == null || liegenschaftAdresse.isBlank()
                ? "Burgstraße 37"
                : liegenschaftAdresse.trim();

        try (PDPageContentStream cs = new PDPageContentStream(dokument, seite)) {
            // Linker Akzentstreifen
            cs.setNonStrokingColor(TEAL[0], TEAL[1], TEAL[2]);
            cs.addRect(0, 0, ACCENT_W, pageH);
            cs.fill();

            float y = pageH - MARGIN_Y;
            AbrechnungPdf.fillTextPublic(cs, bold, 11f, MARGIN_L, y, "BETRIEBSKOSTENABRECHNUNG", TEAL);

            y -= 56f;
            String jahr = Integer.toString(daten.getAbrechnungsjahr());
            AbrechnungPdf.fillTextPublic(cs, bold, 64f, MARGIN_L, y, jahr, NAVY);

            y -= 36f;
            AbrechnungPdf.fillTextPublic(
                    cs, bold, 22f, MARGIN_L, y, "Betriebskostenabrechnung", NAVY);

            y -= 20f;
            AbrechnungPdf.fillTextPublic(
                    cs,
                    regular,
                    12f,
                    MARGIN_L,
                    y,
                    "für die Liegenschaft · Abrechnungsjahr " + jahr,
                    MUTED);

            // Objekt-Panel
            y -= 36f;
            float panelH = 88f;
            float panelW = pageW - MARGIN_L - MARGIN_R;
            float panelY = y - panelH;
            cs.setNonStrokingColor(PANEL[0], PANEL[1], PANEL[2]);
            cs.addRect(MARGIN_L, panelY, panelW, panelH);
            cs.fill();
            cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
            cs.setLineWidth(0.8f);
            cs.moveTo(MARGIN_L, panelY + panelH);
            cs.lineTo(MARGIN_L + panelW, panelY + panelH);
            cs.stroke();

            float py = panelY + panelH - 26f;
            AbrechnungPdf.fillTextPublic(cs, bold, 8f, MARGIN_L + 16f, py, "OBJEKT", MUTED);
            py -= 18f;
            AbrechnungPdf.fillTextPublic(cs, bold, 14f, MARGIN_L + 16f, py, adresse, NAVY);
            py -= 16f;
            AbrechnungPdf.fillTextPublic(cs, regular, 12f, MARGIN_L + 16f, py, ORT, NAVY);
            py -= 18f;
            String zeitraum = formatZeitraum(daten);
            AbrechnungPdf.fillTextPublic(
                    cs, regular, 10f, MARGIN_L + 16f, py, "Zeitraum  " + zeitraum, MUTED);

            y = panelY - 40f;
            AbrechnungPdf.fillTextPublic(cs, bold, 8f, MARGIN_L, y, "ERSTELLT", MUTED);
            y -= 16f;
            AbrechnungPdf.fillTextPublic(
                    cs,
                    regular,
                    12f,
                    MARGIN_L,
                    y,
                    erstellungsdatum.format(AbrechnungPdf.DATUM),
                    NAVY);

            // Absender unten
            float absenderY = MARGIN_Y + 28f;
            cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
            cs.setLineWidth(0.7f);
            cs.moveTo(MARGIN_L, absenderY + 22f);
            cs.lineTo(pageW - MARGIN_R, absenderY + 22f);
            cs.stroke();
            AbrechnungPdf.fillTextPublic(cs, bold, 11f, MARGIN_L, absenderY + 6f, ABSENDER, NAVY);
            AbrechnungPdf.fillTextPublic(cs, regular, 10f, MARGIN_L, absenderY - 10f, EMAIL, TEAL);

            AbrechnungPdf.zeichneFusszeile(
                    cs,
                    regular,
                    pageW,
                    adresse,
                    daten.getAbrechnungsjahr(),
                    appVersion,
                    erstellungsdatum,
                    "Titelseite");
        }
    }

    private static String formatZeitraum(Abrechnungsdaten daten) {
        if (daten == null || daten.getZeitraum() == null) {
            return "-";
        }
        LocalDate von = daten.getZeitraum().von();
        LocalDate bis = daten.getZeitraum().bis();
        String vonText = von == null ? "-" : von.format(AbrechnungPdf.DATUM);
        String bisText = bis == null ? "-" : bis.format(AbrechnungPdf.DATUM);
        return vonText + " - " + bisText;
    }
}
