package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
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
 * Erzeugt die Abrechnungs-PDF: Titelseite (A4-Hochformat), dann „01 Gesamtergebnis“, „02
 * Kostenverteilung“, „03 Prüfungen“ (je A4-Querformat), danach je relevanten Mietvertrag
 * zuerst ein Anschreiben (A4-Hochformat, Fenster DIN 680) und die „Einzelabrechnung“
 * (Querformat; Sortierung wie Bestand → Verträge), anschließend die Mieter-Erläuterung zum
 * Kostenanteil. Fußzeile jeder Seite: App-Version und Erstellungsdatum.
 */
public final class AbrechnungPdf {
    static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final ZoneId ZONE_BERLIN = ZoneId.of("Europe/Berlin");
    private static final NumberFormat BETRAG = NumberFormat.getNumberInstance(Locale.GERMANY);
    static final String STANDARD_APP_VERSION = "0.7.0";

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
    /** Kachel-Hintergrund Vorauszahlungen / Box Kostenverteilung. */
    private static final float[] TILE_BLUE = {0.93f, 0.95f, 0.98f};
    /** Kachel-Hintergrund Offene Betriebskosten. */
    private static final float[] TILE_AMBER = {0.97f, 0.94f, 0.90f};
    /** Box Kontrollrechnung. */
    private static final float[] TILE_TEAL_SOFT = {0.92f, 0.96f, 0.95f};
    private static final float[] ROSE = {0.65f, 0.22f, 0.25f};
    private static final float[] AMBER = {0.55f, 0.35f, 0.18f};
    private static final float[] LINE = {0.88f, 0.90f, 0.92f};
    private static final float[] TABLE_HEADER_BG = {0.945f, 0.957f, 0.965f};
    private static final float[] TABLE_ROW_ALT = {0.98f, 0.985f, 0.99f};

    private static final float MARGIN = 36f;
    private static final float RADIUS = 10f;
    private static final float TABLE_FONT = 7.5f;
    private static final float TABLE_ROW_H = 14f;
    /** Spaltenbreiten Summe = contentW bei A4-Querformat mit MARGIN 36. */
    private static final float[] COL_W = {88f, 118f, 58f, 58f, 52f, 72f, 72f, 72f, 78f};
    /**
     * Einzelabrechnung: Kostenarten, Betrag, Schlüssel, Bezugsgröße, Gesamtbezugsgröße, Kostenteil
     * (unkorrigiert), Korrekturfaktor, Kostenanteil.
     */
    private static final float[] EINZEL_COL_W = {118f, 70f, 78f, 72f, 88f, 110f, 78f, 78f};

    private static final NumberFormat FAKTOR = NumberFormat.getNumberInstance(Locale.GERMANY);
    private static final NumberFormat GESAMTBEZUG = NumberFormat.getNumberInstance(Locale.GERMANY);

    static {
        BETRAG.setMinimumFractionDigits(2);
        BETRAG.setMaximumFractionDigits(2);
        FAKTOR.setMinimumFractionDigits(0);
        FAKTOR.setMaximumFractionDigits(10);
        GESAMTBEZUG.setMinimumFractionDigits(7);
        GESAMTBEZUG.setMaximumFractionDigits(7);
    }

    private AbrechnungPdf() {}

    /**
     * PDF-Bytes mit Titelseite, Gesamtergebnis, Kostenverteilung, Prüfungen, Anschreiben je
     * Mietvertrag, Einzelabrechnungen und Mieter-Erläuterung. App-Version
     * {@link #STANDARD_APP_VERSION}, Erstellungsdatum heute (Europe/Berlin).
     */
    public static byte[] erzeugen(Abrechnungsdaten daten, String liegenschaftAdresse) {
        return erzeugen(
                daten, liegenschaftAdresse, STANDARD_APP_VERSION, LocalDate.now(ZONE_BERLIN));
    }

    /**
     * PDF-Bytes mit Titelseite, Gesamtergebnis, Kostenverteilung, Prüfungen, Anschreiben je
     * Mietvertrag, Einzelabrechnungen und Mieter-Erläuterung; Fußzeile mit App-Version und
     * Erstellungsdatum.
     */
    public static byte[] erzeugen(
            Abrechnungsdaten daten,
            String liegenschaftAdresse,
            String appVersion,
            LocalDate erstellungsdatum) {
        Objects.requireNonNull(daten, "daten");
        Objects.requireNonNull(erstellungsdatum, "erstellungsdatum");
        String adresse = liegenschaftAdresse == null || liegenschaftAdresse.isBlank()
                ? ""
                : liegenschaftAdresse.trim();
        String version = appVersion == null || appVersion.isBlank()
                ? STANDARD_APP_VERSION
                : appVersion.trim();
        try (PDDocument dokument = new PDDocument();
                ByteArrayOutputStream ausgabe = new ByteArrayOutputStream()) {
            AbrechnungTitelseite.einfuegen(dokument, daten, adresse, version, erstellungsdatum);
            PDPage deckblatt = new PDPage(A4_LANDSCAPE);
            dokument.addPage(deckblatt);
            zeichneDeckblatt(dokument, deckblatt, daten, adresse, version, erstellungsdatum);
            PDPage kostenverteilung = new PDPage(A4_LANDSCAPE);
            dokument.addPage(kostenverteilung);
            zeichneKostenverteilung(
                    dokument, kostenverteilung, daten, adresse, version, erstellungsdatum);
            PDPage pruefungen = new PDPage(A4_LANDSCAPE);
            dokument.addPage(pruefungen);
            zeichnePruefungen(dokument, pruefungen, daten, adresse, version, erstellungsdatum);
            for (Abrechnungsdaten.Vertrag vertrag : daten.getVertraegeNachUebersicht()) {
                EinzelabrechnungAnschreiben.einfuegen(
                        dokument, daten, vertrag, adresse, version, erstellungsdatum);
                PDPage einzel = new PDPage(A4_LANDSCAPE);
                dokument.addPage(einzel);
                zeichneEinzelabrechnung(
                        dokument, einzel, daten, adresse, vertrag, version, erstellungsdatum);
            }
            MieterErlaeuterungAnhang.anhaengen(dokument, daten, adresse, version, erstellungsdatum);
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

    /**
     * Summe aller positiven Salden ({@link Abrechnungsdaten.Vertrag#saldo}, Nachzahlungen).
     * Kostenarten-Saldo von Wasserkosten/Abwasserkosten HH ist stets 0 ({@link #saldoJeKostenart})
     * und fließt so nicht als Rest in diese Summe.
     */
    static BigDecimal summeNachzahlungen(Abrechnungsdaten daten) {
        return daten.getVertraege().stream()
                .map(Abrechnungsdaten.Vertrag::saldo)
                .filter(Objects::nonNull)
                .filter(saldo -> saldo.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Betragsmäßige Summe aller negativen Salden ({@link Abrechnungsdaten.Vertrag#saldo},
     * Gutschriften). Kostenarten-Saldo von Wasserkosten/Abwasserkosten HH ist stets 0 und fließt
     * so nicht als Rest in diese Summe.
     */
    static BigDecimal summeGutschriften(Abrechnungsdaten daten) {
        return daten.getVertraege().stream()
                .map(Abrechnungsdaten.Vertrag::saldo)
                .filter(Objects::nonNull)
                .filter(saldo -> saldo.compareTo(BigDecimal.ZERO) < 0)
                .map(BigDecimal::abs)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * {@code Betriebskosten − Vorauszahlungen − Nachzahlungen + Gutschriften} (Kachel „Offene
     * Betriebskosten“).
     */
    static BigDecimal summeOffeneBetriebskosten(Abrechnungsdaten daten) {
        return summeUmlagen(daten)
                .subtract(summeVorauszahlungen(daten))
                .subtract(summeNachzahlungen(daten))
                .add(summeGutschriften(daten));
    }

    /** {@code Betriebskosten − Offene Betriebskosten}. */
    static BigDecimal umgelegteBetriebskosten(Abrechnungsdaten daten) {
        return summeUmlagen(daten).subtract(summeOffeneBetriebskosten(daten));
    }

    /** {@code Nachzahlungen − Gutschriften}. */
    static BigDecimal nettoNachzahlung(Abrechnungsdaten daten) {
        return summeNachzahlungen(daten).subtract(summeGutschriften(daten));
    }

    /**
     * {@code Umgelegte Betriebskosten − (Vorauszahlungen + Netto-Nachzahlung)}; bei korrekter
     * Ableitung 0.
     */
    static BigDecimal kontrollDifferenz(Abrechnungsdaten daten) {
        return umgelegteBetriebskosten(daten)
                .subtract(summeVorauszahlungen(daten).add(nettoNachzahlung(daten)));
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

    static String formatFaktor(BigDecimal faktor) {
        return FAKTOR.format(faktor == null ? BigDecimal.ZERO : faktor);
    }

    /** Gesamtbezugsgröße stets mit genau 7 Nachkommastellen. */
    static String formatGesamtbezugsgröße(BigDecimal betrag) {
        return GESAMTBEZUG.format(betrag == null ? BigDecimal.ZERO : betrag);
    }

    private static void zeichneDeckblatt(
            PDDocument dokument,
            PDPage seite,
            Abrechnungsdaten daten,
            String adresse,
            String appVersion,
            LocalDate erstellungsdatum)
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

            zeichneFusszeile(
                    cs,
                    regular,
                    pageW,
                    adresse,
                    daten.getAbrechnungsjahr(),
                    appVersion,
                    erstellungsdatum,
                    "01  /  Gesamtergebnis");
        }
    }

    private static void zeichneKostenverteilung(
            PDDocument dokument,
            PDPage seite,
            Abrechnungsdaten daten,
            String adresse,
            String appVersion,
            LocalDate erstellungsdatum)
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

            zeichneFusszeile(
                    cs,
                    regular,
                    pageW,
                    adresse,
                    daten.getAbrechnungsjahr(),
                    appVersion,
                    erstellungsdatum,
                    "02  /  Kostenverteilung");
        }
    }

    /**
     * Seite 3 analog Vorlage: fünf KPI-Kacheln und Abschnitt „Rechnerische Abstimmung“
     * (Kostenverteilung, Abrechnungssaldo, Kontrollrechnung).
     */
    private static void zeichnePruefungen(
            PDDocument dokument,
            PDPage seite,
            Abrechnungsdaten daten,
            String adresse,
            String appVersion,
            LocalDate erstellungsdatum)
            throws IOException {
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

        BigDecimal betriebskosten = summeUmlagen(daten);
        BigDecimal vorauszahlungen = summeVorauszahlungen(daten);
        BigDecimal nachzahlungen = summeNachzahlungen(daten);
        BigDecimal gutschriften = summeGutschriften(daten);
        BigDecimal offeneBetriebskosten = summeOffeneBetriebskosten(daten);
        BigDecimal umgelegte = umgelegteBetriebskosten(daten);
        BigDecimal netto = nettoNachzahlung(daten);
        BigDecimal differenz = kontrollDifferenz(daten);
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
            fillText(cs, bold, 28f, MARGIN, y, "03 Prüfungen", NAVY);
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

            float gap = 10f;
            float tileW = (contentW - 4f * gap) / 5f;
            float tileH = 72f;
            float tileY = pageH - 148f - tileH;
            zeichnePruefungskachel(
                    cs, bold, regular, MARGIN, tileY, tileW, tileH,
                    "Betriebskosten", betriebskosten, TILE_GRAY, MUTED, NAVY);
            zeichnePruefungskachel(
                    cs, bold, regular, MARGIN + tileW + gap, tileY, tileW, tileH,
                    "Vorauszahlungen", vorauszahlungen, TILE_BLUE, MUTED, NAVY);
            zeichnePruefungskachel(
                    cs, bold, regular, MARGIN + 2f * (tileW + gap), tileY, tileW, tileH,
                    "Nachzahlungen", nachzahlungen, TILE_ROSE, ROSE, ROSE);
            zeichnePruefungskachel(
                    cs, bold, regular, MARGIN + 3f * (tileW + gap), tileY, tileW, tileH,
                    "Gutschriften", gutschriften, TILE_GREEN, TEAL, TEAL);
            zeichnePruefungskachel(
                    cs, bold, regular, MARGIN + 4f * (tileW + gap), tileY, tileW, tileH,
                    "Offene Betriebskosten", offeneBetriebskosten, TILE_AMBER, AMBER, AMBER);

            float sectionY = tileY - 28f;
            fillText(cs, bold, 14f, MARGIN, sectionY, "Rechnerische Abstimmung", NAVY);
            String alleBetraege = "Alle Beträge in EUR";
            fillText(
                    cs,
                    regular,
                    9f,
                    pageW - MARGIN - textWidth(regular, 9f, alleBetraege),
                    sectionY,
                    alleBetraege,
                    MUTED);

            float boxGap = 14f;
            float boxW = (contentW - boxGap) / 2f;
            float boxH = 118f;
            float boxY = sectionY - 18f - boxH;
            zeichneAbstimmungBox(
                    cs,
                    bold,
                    regular,
                    MARGIN,
                    boxY,
                    boxW,
                    boxH,
                    "01  Kostenverteilung",
                    TILE_BLUE,
                    new String[] {"Betriebskosten", "Abzüglich offene Betriebskosten"},
                    new String[] {formatBetrag(betriebskosten), "- " + formatBetrag(offeneBetriebskosten)},
                    "Umgelegte Betriebskosten",
                    formatBetrag(umgelegte));
            zeichneAbstimmungBox(
                    cs,
                    bold,
                    regular,
                    MARGIN + boxW + boxGap,
                    boxY,
                    boxW,
                    boxH,
                    "02  Abrechnungssaldo",
                    TILE_GREEN,
                    new String[] {"Nachzahlungen", "Abzüglich Gutschriften"},
                    new String[] {formatBetrag(nachzahlungen), "- " + formatBetrag(gutschriften)},
                    "Netto-Nachzahlung",
                    formatBetrag(netto));

            float kontrolleH = 108f;
            float kontrolleY = boxY - 14f - kontrolleH;
            zeichneKontrollrechnung(
                    cs,
                    bold,
                    regular,
                    MARGIN,
                    kontrolleY,
                    contentW,
                    kontrolleH,
                    vorauszahlungen,
                    netto,
                    umgelegte,
                    differenz);

            float hinweisY = Math.max(kontrolleY - 18f, 52f);
            fillText(
                    cs,
                    regular,
                    9f,
                    MARGIN,
                    hinweisY,
                    "Die Kontrollrechnung bestätigt die rechnerische Übereinstimmung der dargestellten Summen.",
                    MUTED);

            zeichneFusszeile(
                    cs,
                    regular,
                    pageW,
                    adresse,
                    daten.getAbrechnungsjahr(),
                    appVersion,
                    erstellungsdatum,
                    "03  /  Prüfungen");
        }
    }

    /**
     * Eine Seite „Einzelabrechnung“ je Mietvertrag: Titel und Kopf mit Wohneinheit, Mieter und
     * Nutzungszeitraum (Nutzungsdauer = Schnitt Abrechnungsjahr ∩ Mietvertragsgültigkeit).
     */
    private static void zeichneEinzelabrechnung(
            PDDocument dokument,
            PDPage seite,
            Abrechnungsdaten daten,
            String adresse,
            Abrechnungsdaten.Vertrag vertrag,
            String appVersion,
            LocalDate erstellungsdatum)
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
            fillText(cs, bold, 28f, MARGIN, y, "Einzelabrechnung", NAVY);
            String zeitraumLabel = "ABRECHNUNGSZEITRAUM";
            String zeitraumWert = formatZeitraum(daten.getZeitraum());
            String dauerText = "(" + daten.getJahresdauer() + " Tage)";
            float zeitraumWertW = textWidth(regular, 12f, zeitraumWert);
            float dauerW = textWidth(regular, 12f, dauerText);
            float dauerGap = 12f;
            float zeitraumBlockW = zeitraumWertW + dauerGap + dauerW;
            float labelW = textWidth(bold, 9f, zeitraumLabel);
            float blockW = Math.max(zeitraumBlockW, labelW);
            fillText(cs, bold, 9f, pageW - MARGIN - blockW, y + 16f, zeitraumLabel, MUTED);
            fillText(
                    cs,
                    regular,
                    12f,
                    pageW - MARGIN - blockW,
                    y - 2f,
                    zeitraumWert,
                    NAVY);
            fillText(
                    cs,
                    regular,
                    12f,
                    pageW - MARGIN - dauerW,
                    y - 2f,
                    dauerText,
                    NAVY);

            y = pageH - 128f;
            if (!adresse.isEmpty()) {
                fillText(cs, regular, 14f, MARGIN, y, adresse, MUTED);
            }

            float kopfTop = pageH - 168f;
            float kopfH = 56f;
            float gap = 14f;
            float feldW = (contentW - 2f * gap) / 3f;
            Nutzungsdauer nutzung = nutzungsdauer(vertrag, daten.getZeitraum());
            int nutzungTage = nutzung.tage();
            String[] labels = {"WOHNEINHEIT", "MIETER", "NUTZUNGSZEITRAUM"};
            String[] werte = {
                leerAlsStrich(vertrag.getMieteinheit()),
                leerAlsStrich(vertrag.getMieter()),
                formatNutzungszeitraum(nutzung.von(), nutzung.bis())
            };
            for (int i = 0; i < 3; i++) {
                float x = MARGIN + i * (feldW + gap);
                float feldY = kopfTop - kopfH;
                roundedRect(cs, x, feldY, feldW, kopfH, RADIUS, TILE_GRAY, null);
                fillText(cs, bold, 9f, x + 14f, feldY + kopfH - 20f, labels[i], MUTED);
                if (i == 2 && nutzungTage > 0) {
                    String tageText = "(" + nutzungTage + " Tage)";
                    float tageW = textWidth(regular, 12f, tageText);
                    float tageX = x + feldW - 14f - tageW;
                    fillText(cs, regular, 12f, tageX, feldY + 16f, tageText, NAVY);
                    float maxZeitraumW = Math.max(24f, tageX - (x + 14f) - 8f);
                    String zeitraumText = kuerze(regular, 13f, werte[i], maxZeitraumW);
                    fillText(cs, regular, 13f, x + 14f, feldY + 16f, zeitraumText, NAVY);
                } else {
                    String wert = kuerze(regular, 13f, werte[i], feldW - 28f);
                    fillText(cs, regular, 13f, x + 14f, feldY + 16f, wert, NAVY);
                }
            }

            float tableTop = kopfTop - kopfH - 18f;
            float footerY = 32f;
            float tileH = 70f;
            float tileGap = 14f;
            float tableBottomLimit = footerY + 22f + tileH + tileGap;
            float tableBottom = zeichneEinzelabrechnungstabelle(
                    cs, bold, regular, MARGIN, tableTop, contentW, tableBottomLimit, vertrag);

            BigDecimal vorauszahlungen = vertrag.getVorauszahlung() == null
                    ? BigDecimal.ZERO
                    : vertrag.getVorauszahlung();
            BigDecimal kostenanteil = vertrag.summeFinalerKostenanteile();
            BigDecimal differenz = differenzBetrag(vorauszahlungen, kostenanteil);
            String differenzTitel = differenzTitel(differenz);
            BigDecimal differenzAnzeige = differenz.abs();
            boolean gutschrift = differenz.compareTo(BigDecimal.ZERO) >= 0;

            float tileW = (contentW - 2f * tileGap) / 3f;
            float tileY = Math.max(footerY + 22f, tableBottom - tileGap - tileH);
            float[] tileXs = {
                MARGIN, MARGIN + tileW + tileGap, MARGIN + 2f * (tileW + tileGap)
            };
            zeichneKachel(
                    cs,
                    bold,
                    regular,
                    tileXs[0],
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
                    tileXs[1],
                    tileY,
                    tileW,
                    tileH,
                    "Kostenanteil",
                    kostenanteil,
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
                    differenzTitel,
                    differenzAnzeige,
                    gutschrift ? TILE_GREEN : TILE_ROSE,
                    gutschrift ? TEAL : ROSE,
                    gutschrift ? TEAL : ROSE);

            zeichneFusszeile(
                    cs,
                    regular,
                    pageW,
                    adresse,
                    daten.getAbrechnungsjahr(),
                    appVersion,
                    erstellungsdatum,
                    "Einzelabrechnung");
        }
    }

    /**
     * Tabelle der umgelegten Kostenarten eines Mietvertrags: Betrag, Schlüssel, Bezugsgrößen,
     * unkorregierter Kostenteil, Korrekturfaktor und finaler Kostenanteil; Summenzeile über die
     * finalen Kostenanteile.
     *
     * @return Unterkante der letzten gezeichneten Zeile (Summenzeile bzw. letzte Datenzeile)
     */
    private static float zeichneEinzelabrechnungstabelle(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float top,
            float contentW,
            float bottomLimit,
            Abrechnungsdaten.Vertrag vertrag)
            throws IOException {
        float[] colW = einzelSpaltenbreiten(contentW);
        String[] headers = {
            "Kostenarten",
            "Betrag",
            "Schlüssel",
            "Bezugsgröße",
            "Gesamtbezugsgröße",
            "Kostenteil (unkorrigiert)",
            "Korrekturfaktor",
            "Kostenanteil"
        };
        boolean[] rechtsBuendig = {false, true, false, true, true, true, true, true};

        float y = top - TABLE_ROW_H;
        roundedRect(cs, x, y, contentW, TABLE_ROW_H, 0f, TABLE_HEADER_BG, null);
        zeichneTabellenzeile(cs, bold, x, y + 4f, colW, headers, rechtsBuendig, MUTED);
        cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
        cs.setLineWidth(0.6f);
        cs.moveTo(x, y);
        cs.lineTo(x + contentW, y);
        cs.stroke();

        List<Abrechnungsdaten.KostenartUmlage> zeilen = kostenartenDesVertrags(vertrag);
        float datenLimit = bottomLimit + TABLE_ROW_H + 2f;
        int row = 0;
        for (Abrechnungsdaten.KostenartUmlage umlage : zeilen) {
            float rowY = y - TABLE_ROW_H;
            if (rowY < datenLimit) {
                break;
            }
            y = rowY;
            if (row % 2 == 1) {
                roundedRect(cs, x, y, contentW, TABLE_ROW_H, 0f, TABLE_ROW_ALT, null);
            }
            String[] zellen = {
                leerAlsStrich(umlage.kostenart()),
                formatBetrag(umlage.belegbetrag()),
                leerAlsStrich(umlage.umlageschluessel()),
                formatBetrag(umlage.individuelleBezugsgröße()),
                formatGesamtbezugsgröße(umlage.gesamtbezugsgröße()),
                formatBetrag(umlage.vorlaeufigerKostenanteil()),
                formatFaktor(umlage.korrekturfaktor()),
                formatBetrag(umlage.finalerKostenanteil())
            };
            zeichneTabellenzeile(cs, regular, x, y + 4f, colW, zellen, rechtsBuendig, NAVY);
            row++;
        }

        float sumY = y - TABLE_ROW_H;
        if (sumY >= bottomLimit) {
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
                "",
                "",
                formatBetrag(vertrag.summeFinalerKostenanteile())
            };
            zeichneTabellenzeile(cs, bold, x, sumY + 4f, colW, summenZellen, rechtsBuendig, NAVY);
            return sumY;
        }
        return y;
    }

    /** Umgelegte Kostenarten eines Vertrags, alphabetisch (case-insensitive). */
    static List<Abrechnungsdaten.KostenartUmlage> kostenartenDesVertrags(
            Abrechnungsdaten.Vertrag vertrag) {
        if (vertrag == null) {
            return List.of();
        }
        List<Abrechnungsdaten.KostenartUmlage> zeilen = new ArrayList<>(vertrag.getKostenarten());
        zeilen.sort(Comparator.comparing(
                u -> u.kostenart() == null ? "" : u.kostenart(), String.CASE_INSENSITIVE_ORDER));
        return zeilen;
    }

    private static float[] einzelSpaltenbreiten(float contentW) {
        float summe = 0f;
        for (float w : EINZEL_COL_W) {
            summe += w;
        }
        float faktor = contentW / summe;
        float[] angepasst = new float[EINZEL_COL_W.length];
        float verbraucht = 0f;
        for (int i = 0; i < EINZEL_COL_W.length; i++) {
            if (i == EINZEL_COL_W.length - 1) {
                angepasst[i] = contentW - verbraucht;
            } else {
                angepasst[i] = EINZEL_COL_W[i] * faktor;
                verbraucht += angepasst[i];
            }
        }
        return angepasst;
    }

    private static void zeichnePruefungskachel(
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
        float titelSize = textWidth(bold, 10f, titel) <= w - 20f ? 10f : 8.5f;
        fillText(
                cs,
                bold,
                titelSize,
                x + 12f,
                y + h - 20f,
                kuerze(bold, titelSize, titel, w - 24f),
                titelFarbe);
        String zahl = formatBetrag(betrag);
        float zahlSize = textWidth(bold, 22f, zahl) <= w - 24f ? 22f : 18f;
        fillText(cs, bold, zahlSize, x + 12f, y + 28f, zahl, wertFarbe);
        fillText(cs, regular, 9f, x + 12f, y + 12f, "EUR", MUTED);
    }

    private static void zeichneAbstimmungBox(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float y,
            float w,
            float h,
            String titel,
            float[] hintergrund,
            String[] zeilenLinks,
            String[] zeilenRechts,
            String ergebnisLinks,
            String ergebnisRechts)
            throws IOException {
        roundedRect(cs, x, y, w, h, RADIUS, hintergrund, null);
        fillText(cs, bold, 12f, x + 16f, y + h - 24f, titel, TEAL);
        float rowY = y + h - 48f;
        for (int i = 0; i < zeilenLinks.length; i++) {
            fillText(cs, regular, 11f, x + 16f, rowY, zeilenLinks[i], NAVY);
            float rw = textWidth(regular, 11f, zeilenRechts[i]);
            fillText(cs, regular, 11f, x + w - 16f - rw, rowY, zeilenRechts[i], NAVY);
            rowY -= 22f;
        }
        cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
        cs.setLineWidth(0.7f);
        cs.moveTo(x + 16f, rowY + 12f);
        cs.lineTo(x + w - 16f, rowY + 12f);
        cs.stroke();
        fillText(cs, bold, 12f, x + 16f, rowY - 6f, ergebnisLinks, NAVY);
        float erw = textWidth(bold, 12f, ergebnisRechts);
        fillText(cs, bold, 12f, x + w - 16f - erw, rowY - 6f, ergebnisRechts, NAVY);
    }

    private static void zeichneKontrollrechnung(
            PDPageContentStream cs,
            PDType1Font bold,
            PDType1Font regular,
            float x,
            float y,
            float w,
            float h,
            BigDecimal vorauszahlungen,
            BigDecimal netto,
            BigDecimal umgelegte,
            BigDecimal differenz)
            throws IOException {
        roundedRect(cs, x, y, w, h, RADIUS, TILE_TEAL_SOFT, null);
        fillText(cs, bold, 12f, x + 16f, y + h - 22f, "03  Kontrollrechnung", TEAL);
        fillText(
                cs,
                regular,
                11f,
                x + 16f,
                y + h - 46f,
                "Vorauszahlungen + Netto-Nachzahlung = umgelegte Betriebskosten",
                NAVY);
        String gleichung = formatBetrag(vorauszahlungen)
                + " + "
                + formatBetrag(netto)
                + " = "
                + formatBetrag(umgelegte);
        float gleichungW = textWidth(bold, 18f, gleichung);
        fillText(cs, bold, 18f, x + (w - gleichungW) / 2f, y + 34f, gleichung, NAVY);

        String diffLabel = "Differenz";
        String diffWert = formatBetrag(differenz) + " EUR";
        float diffBlockX = x + w - 16f;
        float diffWertW = textWidth(bold, 20f, diffWert);
        float diffLabelW = textWidth(bold, 10f, diffLabel);
        fillText(cs, bold, 10f, diffBlockX - Math.max(diffWertW, diffLabelW), y + h - 28f, diffLabel, TEAL);
        fillText(cs, bold, 20f, diffBlockX - diffWertW, y + h - 52f, diffWert, TEAL);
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
            BigDecimal saldo = saldoJeKostenart(kostenart, gesamt, umgelegt);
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

    /**
     * Saldo Kostenart = Gesamt − Umgelegt. Sonderfälle
     * {@link AbwasserkostenHhBerechnung#KOSTENART_NAME} und
     * {@link WasserkostenHhBerechnung#KOSTENART_NAME}: Rest nach Umlage ist fachlich 0
     * (über Direkte Kosten; in {@link Abrechnungsdaten} bereits Belegsumme = umgelegter Betrag),
     * Absicherung hier ebenfalls Saldo 0.
     */
    static BigDecimal saldoJeKostenart(String kostenart, BigDecimal gesamt, BigDecimal umgelegt) {
        if (AbwasserkostenHhBerechnung.KOSTENART_NAME.equals(kostenart)
                || WasserkostenHhBerechnung.KOSTENART_NAME.equals(kostenart)) {
            return BigDecimal.ZERO;
        }
        BigDecimal g = gesamt == null ? BigDecimal.ZERO : gesamt;
        BigDecimal u = umgelegt == null ? BigDecimal.ZERO : umgelegt;
        return g.subtract(u);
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
                    : "Nachzahlung".equals(ergebnisText) ? ROSE : TEAL;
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
        float titelSize = textWidth(bold, 11f, titel) <= w - 20f ? 11f : 9f;
        fillText(
                cs,
                bold,
                titelSize,
                x + 10f,
                y + h - 22f,
                kuerze(bold, titelSize, titel, w - 20f),
                titelFarbe);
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

    static void zeichneFusszeile(
            PDPageContentStream cs,
            PDType1Font regular,
            float pageW,
            String adresse,
            int abrechnungsjahr,
            String appVersion,
            LocalDate erstellungsdatum,
            String rechtsLabel)
            throws IOException {
        float footerY = 32f;
        cs.setStrokingColor(LINE[0], LINE[1], LINE[2]);
        cs.setLineWidth(0.8f);
        cs.moveTo(MARGIN, footerY + 14f);
        cs.lineTo(pageW - MARGIN, footerY + 14f);
        cs.stroke();
        String links = (adresse == null || adresse.isEmpty() ? "" : adresse + "  /  ")
                + "Abrechnungsjahr "
                + abrechnungsjahr
                + "  /  Version "
                + (appVersion == null || appVersion.isBlank() ? STANDARD_APP_VERSION : appVersion)
                + "  /  "
                + erstellungsdatum.format(DATUM);
        fillText(cs, regular, 9f, MARGIN, footerY, kuerze(regular, 9f, links, pageW * 0.62f), MUTED);
        String rechts = rechtsLabel == null ? "" : rechtsLabel;
        float rechtsW = textWidth(regular, 9f, rechts);
        fillText(cs, regular, 9f, pageW - MARGIN - rechtsW, footerY, rechts, MUTED);
    }

    /** Package-sichtbar für {@link MieterErlaeuterungAnhang}. */
    static void fillTextPublic(
            PDPageContentStream cs,
            PDType1Font font,
            float size,
            float x,
            float y,
            String inhalt,
            float[] rgb)
            throws IOException {
        fillText(cs, font, size, x, y, inhalt, rgb);
    }

    /** Package-sichtbar für {@link MieterErlaeuterungAnhang}. */
    static float textWidthPublic(PDType1Font font, float size, String text) throws IOException {
        return textWidth(font, size, text);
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
        if (zeitraum == null) {
            return "";
        }
        return formatNutzungszeitraum(zeitraum.von(), zeitraum.bis());
    }

    private static String formatNutzungszeitraum(LocalDate von, LocalDate bis) {
        if (von == null && bis == null) {
            return "-";
        }
        return formatDatum(von) + " - " + formatDatum(bis);
    }

    /**
     * Nutzungsdauer = Schnitt Abrechnungsjahr ∩ Mietvertragsgültigkeit (inklusive beider Enden).
     * Ohne Schnitt: leerer Zeitraum mit 0 Tagen.
     */
    static Nutzungsdauer nutzungsdauer(
            Abrechnungsdaten.Vertrag vertrag, Abrechnungsdaten.Zeitraum jahr) {
        if (vertrag == null
                || jahr == null
                || vertrag.getVon() == null
                || vertrag.getBis() == null
                || jahr.von() == null
                || jahr.bis() == null) {
            return new Nutzungsdauer(null, null);
        }
        LocalDate von = vertrag.getVon().isAfter(jahr.von()) ? vertrag.getVon() : jahr.von();
        LocalDate bis = vertrag.getBis().isBefore(jahr.bis()) ? vertrag.getBis() : jahr.bis();
        if (von.isAfter(bis)) {
            return new Nutzungsdauer(null, null);
        }
        return new Nutzungsdauer(von, bis);
    }

    /** Anzahl Tage inklusive Start- und Enddatum; ungültig/leer → 0. */
    static int nutzungsTage(LocalDate von, LocalDate bis) {
        if (von == null || bis == null || von.isAfter(bis)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(von, bis) + 1;
    }

    /** Schnittzeitraum für den Kopf der Einzelabrechnung. */
    record Nutzungsdauer(LocalDate von, LocalDate bis) {
        int tage() {
            return nutzungsTage(von, bis);
        }
    }
}
