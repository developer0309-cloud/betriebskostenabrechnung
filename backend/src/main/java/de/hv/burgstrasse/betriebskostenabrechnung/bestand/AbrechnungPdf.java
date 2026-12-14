package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/**
 * Erzeugt die Abrechnungs-PDF (A4-Querformat): Seite 1 Deckblatt „01 Gesamtergebnis“,
 * Seite 2 „02 Kostenverteilung“ (Kostenarten mit Belegsummen).
 */
public final class AbrechnungPdf {
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final NumberFormat BETRAG = NumberFormat.getNumberInstance(Locale.GERMANY);

    /** A4 Querformat (Breite = Hochformat-Höhe). */
    private static final PDRectangle A4_LANDSCAPE =
            new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth());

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
    private static final float[] TABLE_HEADER_BG = {0.945f, 0.957f, 0.965f};
    private static final float[] TABLE_ROW_ALT = {0.98f, 0.985f, 0.99f};

    private static final float MARGIN = 36f;
    private static final float RADIUS = 10f;
    private static final float TABLE_FONT = 7.5f;
    private static final float TABLE_ROW_H = 14f;
    /** Spaltenbreiten Summe = contentW bei A4-Querformat mit MARGIN 36. */
    private static final float[] COL_W = {88f, 118f, 58f, 58f, 52f, 72f, 72f, 72f, 78f};

    static {
        BETRAG.setMinimumFractionDigits(2);
        BETRAG.setMaximumFractionDigits(2);
    }

    private AbrechnungPdf() {}

    /** PDF-Bytes mit Deckblatt und Kostenverteilung aus {@link Abrechnungsdaten}. */
    public static byte[] erzeugen(Abrechnungsdaten daten, String liegenschaftAdresse) {
        Objects.requireNonNull(daten, "daten");
        String adresse = liegenschaftAdresse == null || liegenschaftAdresse.isBlank()
                ? ""
                : liegenschaftAdresse.trim();
        try (PDDocument dokument = new PDDocument();
                ByteArrayOutputStream ausgabe = new ByteArrayOutputStream()) {
            PDPage deckblatt = new PDPage(A4_LANDSCAPE);
            dokument.addPage(deckblatt);
            zeichneDeckblatt(dokument, deckblatt, daten, adresse);
            PDPage kostenverteilung = new PDPage(A4_LANDSCAPE);
            dokument.addPage(kostenverteilung);
            zeichneKostenverteilung(dokument, kostenverteilung, daten, adresse);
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
            float y = pageH - 48f;
            fillText(cs, bold, 10f, MARGIN, y, "BETRIEBSKOSTENABRECHNUNG", TEAL);
            String jahr = Integer.toString(daten.getAbrechnungsjahr());
            float jahrW = textWidth(bold, 14f, jahr);
            fillText(cs, bold, 14f, pageW - MARGIN - jahrW, y, jahr, NAVY);

            // Titel links, Abrechnungszeitraum rechts
            y = pageH - 96f;
            fillText(cs, bold, 28f, MARGIN, y, "01 Gesamtergebnis", NAVY);
            String zeitraumLabel = "ABRECHNUNGSZEITRAUM";
            String zeitraumWert = formatZeitraum(daten.getZeitraum());
            float zeitraumWertW = textWidth(regular, 12f, zeitraumWert);
            fillText(
                    cs,
                    bold,
                    9f,
                    pageW - MARGIN - Math.max(zeitraumWertW, textWidth(bold, 9f, zeitraumLabel)),
                    y + 16f,
                    zeitraumLabel,
                    MUTED);
            fillText(cs, regular, 12f, pageW - MARGIN - zeitraumWertW, y - 2f, zeitraumWert, NAVY);

            y = pageH - 128f;
            if (!adresse.isEmpty()) {
                fillText(cs, regular, 14f, MARGIN, y, adresse, MUTED);
            }

            // Vier Kacheln in einer Zeile
            float gap = 14f;
            float tileW = (contentW - 3f * gap) / 4f;
            float tileH = 70f;
            float tileTop = pageH - 150f;
            float tileY = tileTop - tileH;
            float[] tileXs = {
                MARGIN,
                MARGIN + tileW + gap,
                MARGIN + 2f * (tileW + gap),
                MARGIN + 3f * (tileW + gap)
            };

            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    tileXs[0],
                    tileY,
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
                    tileXs[1],
                    tileY,
                    tileW,
                    tileH,
                    "Vorauszahlungen",
                    vorauszahlungen,
                    TILE_GRAY,
                    MUTED,
                    NAVY);
            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    tileXs[2],
                    tileY,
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
                    tileXs[3],
                    tileY,
                    tileW,
                    tileH,
                    differenzTitel,
                    differenzAnzeige,
                    gutschrift ? TILE_GREEN : TILE_ROSE,
                    gutschrift ? TEAL : ROSE,
                    gutschrift ? TEAL : ROSE);

            // Tabelle Abrechnung je Mietverhältnis
            float sectionY = tileY - 28f;
            fillText(cs, bold, 12f, MARGIN, sectionY, "Abrechnung je Mietverhältnis", NAVY);
            float tableTop = sectionY - 14f;
            float footerY = 32f;
            float tableBottomLimit = footerY + 22f;
            zeichneVertragstabelle(
                    cs, bold, regular, MARGIN, tableTop, contentW, tableBottomLimit, daten);

            // Fußzeile
            cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
            cs.setLineWidth(0.8f);
            cs.moveTo(MARGIN, footerY + 14f);
            cs.lineTo(pageW - MARGIN, footerY + 14f);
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

    private static void zeichneKostenverteilung(
            PDDocument dokument, PDPage seite, Abrechnungsdaten daten, String adresse)
            throws IOException {
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

        float pageW = seite.getMediaBox().getWidth();
        float pageH = seite.getMediaBox().getHeight();
        float contentW = pageW - 2 * MARGIN;

        try (PDPageContentStream cs = new PDPageContentStream(dokument, seite)) {
            float y = pageH - 48f;
            fillText(cs, bold, 10f, MARGIN, y, "BETRIEBSKOSTENABRECHNUNG", TEAL);
            String jahr = Integer.toString(daten.getAbrechnungsjahr());
            float jahrW = textWidth(bold, 14f, jahr);
            fillText(cs, bold, 14f, pageW - MARGIN - jahrW, y, jahr, NAVY);

            y = pageH - 96f;
            fillText(cs, bold, 28f, MARGIN, y, "02 Kostenverteilung", NAVY);
            String zeitraumLabel = "ABRECHNUNGSZEITRAUM";
            String zeitraumWert = formatZeitraum(daten.getZeitraum());
            float zeitraumWertW = textWidth(regular, 12f, zeitraumWert);
            fillText(
                    cs,
                    bold,
                    9f,
                    pageW - MARGIN - Math.max(zeitraumWertW, textWidth(bold, 9f, zeitraumLabel)),
                    y + 16f,
                    zeitraumLabel,
                    MUTED);
            fillText(cs, regular, 12f, pageW - MARGIN - zeitraumWertW, y - 2f, zeitraumWert, NAVY);

            y = pageH - 128f;
            if (!adresse.isEmpty()) {
                fillText(cs, regular, 14f, MARGIN, y, adresse, MUTED);
            }

            float tableTop = pageH - 150f;
            float footerY = 32f;
            float tableBottomLimit = footerY + 22f;
            zeichneKostenverteilungstabelle(
                    cs, bold, regular, MARGIN, tableTop, contentW, tableBottomLimit, daten);

            cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
            cs.setLineWidth(0.8f);
            cs.moveTo(MARGIN, footerY + 14f);
            cs.lineTo(pageW - MARGIN, footerY + 14f);
            cs.stroke();
            String links = (adresse.isEmpty() ? "" : adresse + "  /  ")
                    + "Abrechnungsjahr "
                    + daten.getAbrechnungsjahr();
            fillText(cs, regular, 9f, MARGIN, footerY, links, MUTED);
            String rechts = "02  /  Kostenverteilung";
            float rechtsW = textWidth(regular, 9f, rechts);
            fillText(cs, regular, 9f, pageW - MARGIN - rechtsW, footerY, rechts, MUTED);
        }
    }

    private static void zeichneKostenverteilungstabelle(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float top,
            float contentW,
            float bottomLimit,
            Abrechnungsdaten daten)
            throws IOException {
        List<String> kostenarten = kostenartenDerVertraege(daten);
        List<Abrechnungsdaten.Vertrag> vertraege = daten.getVertraegeNachUebersicht();
        // Kostenart | Gesamt | Umgelegt | Saldo | je MV …
        int spalten = 4 + vertraege.size();
        float nameCol = Math.min(140f, contentW * 0.24f);
        float betragCol = Math.min(58f, contentW * 0.08f);
        float rest = Math.max(contentW - nameCol - 3f * betragCol, 0f);
        float vertragCol = vertraege.isEmpty() ? 0f : rest / vertraege.size();

        float[] colW = new float[spalten];
        colW[0] = nameCol;
        colW[1] = betragCol;
        colW[2] = betragCol;
        colW[3] = betragCol;
        float verbraucht = nameCol + 3f * betragCol;
        for (int i = 0; i < vertraege.size(); i++) {
            if (i == vertraege.size() - 1) {
                colW[4 + i] = contentW - verbraucht;
            } else {
                colW[4 + i] = vertragCol;
                verbraucht += vertragCol;
            }
        }

        boolean[] rechtsBuendig = new boolean[spalten];
        rechtsBuendig[0] = false;
        for (int i = 1; i < spalten; i++) {
            rechtsBuendig[i] = true;
        }

        String[] headers = new String[spalten];
        headers[0] = "Kostenart";
        headers[1] = "Gesamt";
        headers[2] = "Umgelegt";
        headers[3] = "Saldo";
        for (int i = 0; i < vertraege.size(); i++) {
            headers[4 + i] = vertraege.get(i).kostenverteilungSpaltenkopf();
        }

        float y = top - TABLE_ROW_H;
        roundedRect(cs, x, y, contentW, TABLE_ROW_H, 0f, TABLE_HEADER_BG, null);
        zeichneTabellenzeile(cs, bold, x, y + 4f, colW, headers, rechtsBuendig, MUTED);
        cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
        cs.setLineWidth(0.6f);
        cs.moveTo(x, y);
        cs.lineTo(x + contentW, y);
        cs.stroke();

        float datenLimit = bottomLimit + TABLE_ROW_H + 2f;
        int row = 0;
        BigDecimal summeGesamt = BigDecimal.ZERO;
        BigDecimal summeUmgelegt = BigDecimal.ZERO;
        BigDecimal summeSaldo = BigDecimal.ZERO;
        for (String kostenart : kostenarten) {
            float rowY = y - TABLE_ROW_H;
            if (rowY < datenLimit) {
                break;
            }
            y = rowY;
            if (row % 2 == 1) {
                roundedRect(cs, x, y, contentW, TABLE_ROW_H, 0f, TABLE_ROW_ALT, null);
            }
            BigDecimal gesamt = belegkostenJeKostenart(daten, kostenart);
            BigDecimal umgelegt = umgelegtJeKostenart(vertraege, kostenart);
            BigDecimal saldo = gesamt.subtract(umgelegt);
            summeGesamt = summeGesamt.add(gesamt);
            summeUmgelegt = summeUmgelegt.add(umgelegt);
            summeSaldo = summeSaldo.add(saldo);
            String[] zellen = new String[spalten];
            zellen[0] = kostenart;
            zellen[1] = formatBetrag(gesamt);
            zellen[2] = formatBetrag(umgelegt);
            zellen[3] = formatBetrag(saldo);
            for (int i = 0; i < vertraege.size(); i++) {
                BigDecimal anteil = anteilFuerKostenart(vertraege.get(i), kostenart);
                zellen[4 + i] = anteil == null ? "-" : formatBetrag(anteil);
            }
            zeichneTabellenzeile(cs, regular, x, y + 4f, colW, zellen, rechtsBuendig, NAVY);
            row++;
        }

        float sumY = y - TABLE_ROW_H;
        if (sumY >= bottomLimit && !kostenarten.isEmpty()) {
            cs.setStrokingColor(NAVY[0], NAVY[1], NAVY[2]);
            cs.setLineWidth(1.1f);
            cs.moveTo(x, y);
            cs.lineTo(x + contentW, y);
            cs.stroke();
            roundedRect(cs, x, sumY, contentW, TABLE_ROW_H, 0f, TABLE_HEADER_BG, null);
            String[] summenZellen = new String[spalten];
            summenZellen[0] = "Summe";
            summenZellen[1] = formatBetrag(summeGesamt);
            summenZellen[2] = formatBetrag(summeUmgelegt);
            summenZellen[3] = formatBetrag(summeSaldo);
            for (int i = 0; i < vertraege.size(); i++) {
                summenZellen[4 + i] = formatBetrag(vertraege.get(i).summeFinalerKostenanteile());
            }
            zeichneTabellenzeile(cs, bold, x, sumY + 4f, colW, summenZellen, rechtsBuendig, NAVY);
        }
    }

    /** Summe der finalen Kostenanteile einer Kostenart über die relevanten Mietverträge. */
    static BigDecimal umgelegtJeKostenart(
            List<Abrechnungsdaten.Vertrag> vertraege, String kostenart) {
        BigDecimal summe = BigDecimal.ZERO;
        for (Abrechnungsdaten.Vertrag vertrag : vertraege) {
            BigDecimal anteil = anteilFuerKostenart(vertrag, kostenart);
            if (anteil != null) {
                summe = summe.add(anteil);
            }
        }
        return summe;
    }

    private static BigDecimal anteilFuerKostenart(Abrechnungsdaten.Vertrag vertrag, String kostenart) {
        for (Abrechnungsdaten.KostenartUmlage umlage : vertrag.getKostenarten()) {
            if (kostenart.equals(umlage.kostenart())) {
                return umlage.finalerKostenanteil();
            }
        }
        return null;
    }

    /** Kostenarten der relevanten Mietverträge, case-insensitive alphabetisch. */
    static List<String> kostenartenDerVertraege(Abrechnungsdaten daten) {
        Set<String> namen = new LinkedHashSet<>();
        for (Abrechnungsdaten.Vertrag vertrag : daten.getVertraegeNachUebersicht()) {
            for (Abrechnungsdaten.KostenartUmlage umlage : vertrag.getKostenarten()) {
                if (umlage.kostenart() != null && !umlage.kostenart().isBlank()) {
                    namen.add(umlage.kostenart());
                }
            }
        }
        List<String> sortiert = new ArrayList<>(namen);
        sortiert.sort(String.CASE_INSENSITIVE_ORDER);
        return sortiert;
    }

    /** Summierte Belegkosten je Kostenart ({@code umlagenNachKostenart}, sonst 0). */
    static BigDecimal belegkostenJeKostenart(Abrechnungsdaten daten, String kostenart) {
        BigDecimal betrag = daten.getUmlagenNachKostenart().get(kostenart);
        return betrag == null ? BigDecimal.ZERO : betrag;
    }

    private static void zeichneVertragstabelle(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float top,
            float contentW,
            float bottomLimit,
            Abrechnungsdaten daten)
            throws IOException {
        float[] colW = spaltenbreiten(contentW);
        String[] headers = {
            "Mieteinheit",
            "Mieter",
            "Von",
            "Bis",
            "Wohnfläche",
            "Kostenanteil",
            "Vorauszahlung",
            "Saldo",
            "Ergebnis"
        };
        boolean[] rechtsBuendig = {false, false, false, false, true, true, true, true, false};

        float y = top - TABLE_ROW_H;
        roundedRect(cs, x, y, contentW, TABLE_ROW_H, 0f, TABLE_HEADER_BG, null);
        zeichneTabellenzeile(cs, bold, x, y + 4f, colW, headers, rechtsBuendig, MUTED);
        cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
        cs.setLineWidth(0.6f);
        cs.moveTo(x, y);
        cs.lineTo(x + contentW, y);
        cs.stroke();

        List<Abrechnungsdaten.Vertrag> zeilen = daten.getVertraegeNachUebersicht();
        float datenLimit = bottomLimit + TABLE_ROW_H + 2f;
        int row = 0;
        for (Abrechnungsdaten.Vertrag vertrag : zeilen) {
            float rowY = y - TABLE_ROW_H;
            if (rowY < datenLimit) {
                break;
            }
            y = rowY;
            if (row % 2 == 1) {
                roundedRect(cs, x, y, contentW, TABLE_ROW_H, 0f, TABLE_ROW_ALT, null);
            }
            BigDecimal kostenanteil = vertrag.summeFinalerKostenanteile();
            BigDecimal vorauszahlung =
                    vertrag.getVorauszahlung() == null ? BigDecimal.ZERO : vertrag.getVorauszahlung();
            BigDecimal saldo = vertrag.saldo();
            String[] zellen = {
                leerAlsStrich(vertrag.getMieteinheit()),
                leerAlsStrich(vertrag.getMieter()),
                formatDatum(vertrag.getVon()),
                formatDatum(vertrag.getBis()),
                formatBetrag(vertrag.getWohnflaeche()),
                formatBetrag(kostenanteil),
                formatBetrag(vorauszahlung),
                formatBetrag(saldo),
                vertrag.ergebnis()
            };
            String ergebnisText = vertrag.ergebnis();
            float[] farbe = ergebnisText.isEmpty()
                    ? NAVY
                    : "Nachforderung".equals(ergebnisText) ? ROSE : TEAL;
            float[][] zellenFarben = {
                NAVY, NAVY, NAVY, NAVY, NAVY, NAVY, NAVY, NAVY, farbe
            };
            zeichneTabellenzeileFarbig(
                    cs, regular, x, y + 4f, colW, zellen, rechtsBuendig, zellenFarben);
            row++;
        }

        float sumY = y - TABLE_ROW_H;
        if (sumY >= bottomLimit) {
            BigDecimal summeKosten = BigDecimal.ZERO;
            BigDecimal summeVoraus = BigDecimal.ZERO;
            BigDecimal summeSaldo = BigDecimal.ZERO;
            for (Abrechnungsdaten.Vertrag vertrag : zeilen) {
                summeKosten = summeKosten.add(vertrag.summeFinalerKostenanteile());
                summeVoraus = summeVoraus.add(
                        vertrag.getVorauszahlung() == null ? BigDecimal.ZERO : vertrag.getVorauszahlung());
                summeSaldo = summeSaldo.add(vertrag.saldo());
            }
            cs.setStrokingColor(NAVY[0], NAVY[1], NAVY[2]);
            cs.setLineWidth(1.1f);
            cs.moveTo(x, y);
            cs.lineTo(x + contentW, y);
            cs.stroke();
            roundedRect(cs, x, sumY, contentW, TABLE_ROW_H, 0f, TABLE_HEADER_BG, null);
            String[] summenZellen = {
                "Summe",
                "",
                "",
                "",
                "",
                formatBetrag(summeKosten),
                formatBetrag(summeVoraus),
                formatBetrag(summeSaldo),
                ""
            };
            zeichneTabellenzeile(cs, bold, x, sumY + 4f, colW, summenZellen, rechtsBuendig, NAVY);
        }
    }

    private static float[] spaltenbreiten(float contentW) {
        float summe = 0f;
        for (float w : COL_W) {
            summe += w;
        }
        float faktor = contentW / summe;
        float[] angepasst = new float[COL_W.length];
        float verbraucht = 0f;
        for (int i = 0; i < COL_W.length; i++) {
            if (i == COL_W.length - 1) {
                angepasst[i] = contentW - verbraucht;
            } else {
                angepasst[i] = COL_W[i] * faktor;
                verbraucht += angepasst[i];
            }
        }
        return angepasst;
    }

    private static void zeichneTabellenzeile(
            PDPageContentStream cs,
            PDType1Font font,
            float x,
            float baseline,
            float[] colW,
            String[] zellen,
            boolean[] rechtsBuendig,
            float[] farbe)
            throws IOException {
        float[][] farben = new float[zellen.length][];
        for (int i = 0; i < zellen.length; i++) {
            farben[i] = farbe;
        }
        zeichneTabellenzeileFarbig(cs, font, x, baseline, colW, zellen, rechtsBuendig, farben);
    }

    private static void zeichneTabellenzeileFarbig(
            PDPageContentStream cs,
            PDType1Font font,
            float x,
            float baseline,
            float[] colW,
            String[] zellen,
            boolean[] rechtsBuendig,
            float[][] farben)
            throws IOException {
        float cursor = x;
        for (int i = 0; i < zellen.length; i++) {
            float pad = 4f;
            float maxW = colW[i] - 2f * pad;
            String text = kuerze(font, TABLE_FONT, zellen[i], maxW);
            float textX = rechtsBuendig[i]
                    ? cursor + colW[i] - pad - textWidth(font, TABLE_FONT, text)
                    : cursor + pad;
            fillText(cs, font, TABLE_FONT, textX, baseline, text, farben[i]);
            cursor += colW[i];
        }
    }

    private static String kuerze(PDType1Font font, float size, String text, float maxW)
            throws IOException {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (textWidth(font, size, text) <= maxW) {
            return text;
        }
        String ellipsis = "...";
        float ellipsisW = textWidth(font, size, ellipsis);
        if (ellipsisW >= maxW) {
            return ellipsis;
        }
        StringBuilder builder = new StringBuilder(text);
        while (builder.length() > 0
                && textWidth(font, size, builder + ellipsis) > maxW) {
            builder.deleteCharAt(builder.length() - 1);
        }
        return builder + ellipsis;
    }

    private static String leerAlsStrich(String wert) {
        return wert == null || wert.isBlank() ? "-" : wert;
    }

    private static String formatDatum(LocalDate datum) {
        return datum == null ? "-" : datum.format(DATUM);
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
        fillText(cs, bold, 11f, x + 14f, y + h - 22f, titel, titelFarbe);
        String zahl = formatBetrag(betrag);
        fillText(cs, bold, 24f, x + 14f, y + 18f, zahl, wertFarbe);
        float eurW = textWidth(regular, 9f, "EUR");
        fillText(cs, regular, 9f, x + w - 14f - eurW, y + 20f, "EUR", MUTED);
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
