package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Subroutine für die Kostenart Allgemeinstrom (Katalogname {@link #KOSTENART_NAME}).
 *
 * <p>Belegbetrag: Belege mit Abrechnungsjahr = Kalenderjahr und Kostenart Allgemeinstrom.
 * Ein Beleg → dessen Betrag; mehrere Belege → Summe der Beträge; kein Beleg → 0.
 *
 * <p>Jahresdauer: {@link Abrechnungsjahrdauer} aus dem {@link Abrechnungsjahrzeitraum}
 * (365 bzw. 366 im Schaltjahr).
 *
 * <p>Umlage: vorläufige Kostenanteile je relevantem Mietvertrag nach Wohnfläche bzw. Personen.
 * Relevante MV = aus der übergebenen Menge aktiver MV jene mit Umlage Kostenart Allgemeinstrom
 * (Jahr-Schnitt liegt bei der Einstiegsfunktion der Abrechnungserstellung).
 * Gesamtbezugsgröße Wohnfläche bzw. Personen = Summe
 * {@code (individuelle Bezugsgröße × Abrechnungsdauer / Abrechnungsjahrdauer)} über die
 * relevanten MV mit dem jeweiligen Schlüssel.
 */
@ApplicationScoped
public class AllgemeinstromBerechnung {
    public static final String KOSTENART_NAME = "Allgemeinstrom";

    /** Rechengenauigkeit der vorläufigen Anteile und der zeitgewichteten Gesamtbezugsgrößen. */
    static final int ANTEIL_SKALA = 10;

    /**
     * @param aktiveImJahr aktive Mietverträge im Abrechnungsjahrzeitraum (bereits gefiltert und
     *     sortiert von der Einstiegsfunktion der Abrechnungserstellung)
     */
    public void berechnen(int jahr, Protokoll protokoll, List<Mietvertrag> aktiveImJahr) {
        protokoll.zeile("Kalenderjahr %d — Berechnung Allgemeinstrom", jahr);
        Abrechnungsjahrzeitraum zeitraum = Abrechnungsjahrzeitraum.aus(jahr);
        Abrechnungsjahrdauer jahresdauer = zeitraum.dauer();
        protokoll.zeile(
                "Kalenderjahr %d — Zeitraum: %s bis %s, Jahresdauer: %d Tage",
                jahr, zeitraum.von(), zeitraum.bis(), jahresdauer.tage());
        BigDecimal betrag = belegbetrag(jahr, protokoll);
        protokoll.zeile(
                "Kalenderjahr %d — Allgemeinstrom Belegbetrag: %s EUR",
                jahr, betrag.toPlainString());

        List<RelevanterVertrag> relevante = relevanteMietvertraege(aktiveImJahr, zeitraum);
        if (relevante.isEmpty()) {
            String meldung = "Keine relevanten Mietverträge für Allgemeinstrom im Kalenderjahr " + jahr;
            protokoll.zeile("Kalenderjahr %d — %s", jahr, meldung);
            throw new IllegalStateException(meldung);
        }
        protokoll.zeile(
                "Kalenderjahr %d — %d relevante Mietverträge für Allgemeinstrom",
                jahr, relevante.size());

        BigDecimal summeWohnflaeche = summeWohnflaecheGesamtbezugsgröße(relevante, jahresdauer);
        BigDecimal summePersonen = summePersonenGesamtbezugsgröße(relevante, jahresdauer);

        BigDecimal vorlaeufigeGesamtsumme = BigDecimal.ZERO;
        for (RelevanterVertrag eintrag : relevante) {
            BigDecimal gesamtgroesse = eintrag.schluessel() == Kostenschluessel.WOHNFLAECHE
                    ? summeWohnflaeche
                    : summePersonen;
            if (gesamtgroesse.compareTo(BigDecimal.ZERO) == 0) {
                String meldung = "Gesamtbezugsgröße 0 für Schlüssel "
                        + eintrag.schluessel().schluesselwert()
                        + " (Division durch null) bei Mietvertrag "
                        + eintrag.vertrag().id;
                protokoll.zeile("Kalenderjahr %d — %s", jahr, meldung);
                throw new IllegalStateException(meldung);
            }

            BigDecimal vorlaeufigerAnteil = betrag
                    .multiply(eintrag.individuelleBezugsgröße())
                    .multiply(BigDecimal.valueOf(eintrag.abrechnungsdauer().tage()))
                    .divide(
                            gesamtgroesse.multiply(BigDecimal.valueOf(jahresdauer.tage())),
                            ANTEIL_SKALA,
                            RoundingMode.HALF_UP);

            protokoll.zeile(
                    "MV %s — Mieter: %s, Umlagenschlüssel: %s, individuelle Bezugsgröße: %s,"
                            + " Abrechnungsdauer: %d, Gesamtbezugsgröße: %s,"
                            + " Abrechnungsjahrdauer: %d, Belegbetrag: %s,"
                            + " vorläufiger Kostenanteil: %s",
                    eintrag.vertrag().id,
                    mieterName(eintrag.vertrag().mieter),
                    eintrag.schluessel().schluesselwert(),
                    eintrag.individuelleBezugsgröße().toPlainString(),
                    eintrag.abrechnungsdauer().tage(),
                    gesamtgroesse.toPlainString(),
                    jahresdauer.tage(),
                    betrag.toPlainString(),
                    vorlaeufigerAnteil.toPlainString());

            vorlaeufigeGesamtsumme = vorlaeufigeGesamtsumme.add(vorlaeufigerAnteil);
        }

        protokoll.zeile(
                "Kalenderjahr %d — vorläufige Gesamtsumme Allgemeinstrom: %s EUR",
                jahr, vorlaeufigeGesamtsumme.toPlainString());
    }

    /** Anzahl Tage des Kalenderjahres als {@link Abrechnungsjahrdauer} aus dem Zeitraum. */
    Abrechnungsjahrdauer jahresdauer(int jahr) {
        return Abrechnungsjahrzeitraum.aus(jahr).dauer();
    }

    /**
     * Ermittelt den Belegbetrag für Jahr und Kostenart Allgemeinstrom.
     *
     * @return Betrag eines einzelnen Belegs, Summe mehrerer Belege, oder 0 wenn keiner vorhanden
     */
    BigDecimal belegbetrag(int jahr, Protokoll protokoll) {
        List<Beleg> belege = Beleg.list(
                "abrechnungsjahr.jahr = ?1 and kostenart.name = ?2", jahr, KOSTENART_NAME);
        if (belege.isEmpty()) {
            protokoll.zeile(
                    "Kalenderjahr %d — kein Beleg für Kostenart %s; Belegbetrag 0",
                    jahr, KOSTENART_NAME);
            return BigDecimal.ZERO;
        }
        if (belege.size() == 1) {
            Beleg beleg = belege.get(0);
            protokoll.zeile(
                    "Kalenderjahr %d — einzelner Beleg id=%d, Betrag %s EUR",
                    jahr, beleg.id, beleg.betrag.toPlainString());
            return beleg.betrag;
        }
        BigDecimal summe = belege.stream()
                .map(beleg -> beleg.betrag)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        protokoll.zeile(
                "Kalenderjahr %d — Summe aus %d Belegen, Betrag %s EUR",
                jahr, belege.size(), summe.toPlainString());
        return summe;
    }

    /**
     * Filtert aus den aktiven Mietverträgen jene mit Umlage Kostenart Allgemeinstrom.
     * Reihenfolge der Eingabeliste bleibt erhalten (Übersichtssortierung der Einstiegsfunktion).
     */
    List<RelevanterVertrag> relevanteMietvertraege(
            List<Mietvertrag> aktiveImJahr, Abrechnungsjahrzeitraum zeitraum) {
        Map<String, MietvertragKostenartZuordnung> zuordnungNachVertragId =
                MietvertragKostenartZuordnung.<MietvertragKostenartZuordnung>list(
                                "kostenart.name", KOSTENART_NAME)
                        .stream()
                        .collect(Collectors.toMap(
                                zeile -> zeile.mietvertrag.id, zeile -> zeile, (a, b) -> a));
        return aktiveImJahr.stream()
                .map(vertrag -> zuordnungNachVertragId.get(vertrag.id))
                .filter(Objects::nonNull)
                .map(zeile -> RelevanterVertrag.aus(zeile, zeitraum))
                .toList();
    }

    /**
     * Zeitgewichtete Wohnfläche-Gesamtbezugsgröße: Summe über relevante MV mit Wohnfläche-Schlüssel von
     * {@code Wohnfläche × Abrechnungsdauer / Abrechnungsjahrdauer}.
     */
    private static BigDecimal summeWohnflaecheGesamtbezugsgröße(
            List<RelevanterVertrag> relevante, Abrechnungsjahrdauer jahresdauer) {
        return summeZeitgewichtet(relevante, Kostenschluessel.WOHNFLAECHE, jahresdauer);
    }

    /**
     * Zeitgewichtete Personen-Gesamtbezugsgröße: Summe über relevante MV mit Personen-Schlüssel von
     * {@code Personen × Abrechnungsdauer / Abrechnungsjahrdauer}.
     */
    private static BigDecimal summePersonenGesamtbezugsgröße(
            List<RelevanterVertrag> relevante, Abrechnungsjahrdauer jahresdauer) {
        return summeZeitgewichtet(relevante, Kostenschluessel.PERSONEN, jahresdauer);
    }

    private static BigDecimal summeZeitgewichtet(
            List<RelevanterVertrag> relevante,
            Kostenschluessel schluessel,
            Abrechnungsjahrdauer jahresdauer) {
        BigDecimal jahresTage = BigDecimal.valueOf(jahresdauer.tage());
        return relevante.stream()
                .filter(eintrag -> eintrag.schluessel() == schluessel)
                .map(eintrag -> eintrag.individuelleBezugsgröße()
                        .multiply(BigDecimal.valueOf(eintrag.abrechnungsdauer().tage()))
                        .divide(jahresTage, ANTEIL_SKALA, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String mieterName(Mieter mieter) {
        if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
            return "(ohne Personen)";
        }
        return mieter.personen.stream()
                .map(person -> person.vorname + " " + person.nachname)
                .collect(Collectors.joining(", "));
    }

    /**
     * Ein für die Allgemeinstrom-Umlage relevanter Mietvertrag mit ermittelten Bezugsgrößen.
     */
    record RelevanterVertrag(
            Mietvertrag vertrag,
            Kostenschluessel schluessel,
            BigDecimal individuelleBezugsgröße,
            Abrechnungsdauer abrechnungsdauer) {

        static RelevanterVertrag aus(MietvertragKostenartZuordnung zeile, Abrechnungsjahrzeitraum zeitraum) {
            Kostenschluessel schluessel = zeile.kostenschluessel;
            if (schluessel != Kostenschluessel.WOHNFLAECHE && schluessel != Kostenschluessel.PERSONEN) {
                throw new IllegalStateException(
                        "Unzulässiger Umlagenschlüssel für Allgemeinstrom bei Mietvertrag "
                                + zeile.mietvertrag.id
                                + ": "
                                + (schluessel == null ? "null" : schluessel.schluesselwert()));
            }
            BigDecimal bezugsgröße = individuelleBezugsgröße(zeile.mietvertrag, schluessel);
            Abrechnungsdauer dauer = Abrechnungsdauer.aus(zeile.mietvertrag, zeitraum);
            return new RelevanterVertrag(zeile.mietvertrag, schluessel, bezugsgröße, dauer);
        }

        private static BigDecimal individuelleBezugsgröße(Mietvertrag vertrag, Kostenschluessel schluessel) {
            if (schluessel == Kostenschluessel.WOHNFLAECHE) {
                BigDecimal wohnflaeche = vertrag.mieteinheit.wohnflaeche;
                if (wohnflaeche == null) {
                    throw new IllegalStateException(
                            "Wohnfläche fehlt bei Mietvertrag " + vertrag.id);
                }
                return wohnflaeche;
            }
            int anzahl = vertrag.mieter == null || vertrag.mieter.personen == null
                    ? 0
                    : vertrag.mieter.personen.size();
            return BigDecimal.valueOf(anzahl);
        }
    }
}
