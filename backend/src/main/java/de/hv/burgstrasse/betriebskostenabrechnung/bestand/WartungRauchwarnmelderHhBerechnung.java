package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Subroutine für die Kostenart Wartung Rauchwarnmelder HH (Katalogname {@link #KOSTENART_NAME}).
 *
 * <p>Belegbetrag: Belege mit Abrechnungsjahr = Kalenderjahr und Kostenart Wartung Rauchwarnmelder HH.
 * Ein Beleg → dessen Betrag; mehrere Belege → Summe der Beträge; kein Beleg → 0.
 *
 * <p>Jahresdauer: {@link Abrechnungsjahrdauer} aus dem {@link Abrechnungsjahrzeitraum}
 * (365 bzw. 366 im Schaltjahr).
 *
 * <p>Umlage: vorläufige Kostenanteile je relevantem Mietvertrag nach Anzahl Rauchwarnmelder
 * oder Wohnfläche.
 * Relevante MV = aus der übergebenen Menge aktiver MV jene mit Umlage Kostenart
 * Wartung Rauchwarnmelder HH (Jahr-Schnitt liegt bei der Einstiegsfunktion der Abrechnungserstellung).
 * Zulässige Schlüssel: {@link Kostenschluessel#ANZAHL_RAUCHWARNMELDER},
 * {@link Kostenschluessel#WOHNFLAECHE}.
 * Anzahl Rauchwarnmelder: individuelle Bezugsgröße = Anzahl der Mieteinheit,
 * Gesamtbezugsgröße = Konstante {@value #KONSTANTE_RWMHH}.
 * Wohnfläche: individuelle Bezugsgröße = Wohnfläche der Mieteinheit (qm),
 * Gesamtbezugsgröße = Konstante {@value #KONSTANTE_WOHNFLAECHE}.
 *
 * <p>Korrektur: {@code korrekturfaktor = Belegbetrag / vorläufige Gesamtsumme}.
 * Die vorläufigen Kostenanteile bleiben unverändert; separat gilt
 * {@code finaler Anteil = vorläufiger Anteil × Korrekturfaktor}, auf
 * {@link #FINAL_ANTEIL_SKALA} Nachkommastellen abgeschnitten ({@link RoundingMode#DOWN},
 * nicht kaufmännisch gerundet). Zwischenschritte ohne Rundung auf Cent.
 */
@ApplicationScoped
public class WartungRauchwarnmelderHhBerechnung {
    public static final String KOSTENART_NAME = "Wartung Rauchwarnmelder HH";

    /** Kürzel der Konstante Rauchwarnmelder Hinterhaus (Gesamtbezugsgröße bei Anzahl). */
    static final String KONSTANTE_RWMHH = "RWMHH";

    /** Kürzel der Konstante Wohnfläche (Gesamtbezugsgröße bei Umlage Wohnfläche). */
    static final String KONSTANTE_WOHNFLAECHE = FlaechenGesamtbezugsgröße.KONSTANTE_WOHNFLAECHE;

    /** Rechengenauigkeit der vorläufigen Anteile und des Korrekturfaktors. */
    static final int ANTEIL_SKALA = 10;

    /** Finale Kostenanteile: 2 Nachkommastellen abschneiden (truncate). */
    static final int FINAL_ANTEIL_SKALA = 2;

    /**
     * @param aktiveImJahr aktive Mietverträge im Abrechnungsjahrzeitraum (bereits gefiltert und
     *     sortiert von der Einstiegsfunktion der Abrechnungserstellung)
     */
    public void berechnen(int jahr, Protokoll protokoll, List<Mietvertrag> aktiveImJahr) {
        berechnen(jahr, protokoll, aktiveImJahr, new Abrechnungsdaten(jahr));
    }

    public void berechnen(
            int jahr, Protokoll protokoll, List<Mietvertrag> aktiveImJahr, Abrechnungsdaten daten) {
        protokoll.zeile("Kalenderjahr %d — Berechnung Wartung Rauchwarnmelder HH", jahr);
        Abrechnungsjahrzeitraum zeitraum = Abrechnungsjahrzeitraum.aus(jahr);
        Abrechnungsjahrdauer jahresdauer = zeitraum.dauer();
        protokoll.zeile(
                "Kalenderjahr %d — Zeitraum: %s bis %s, Jahresdauer: %d Tage",
                jahr, zeitraum.von(), zeitraum.bis(), jahresdauer.tage());
        BigDecimal betrag = belegbetrag(jahr, protokoll);
        protokoll.zeile(
                "Kalenderjahr %d — Wartung Rauchwarnmelder HH Belegbetrag: %s EUR",
                jahr, betrag.toPlainString());

        List<RelevanterVertrag> relevante = relevanteMietvertraege(aktiveImJahr, zeitraum);
        if (relevante.isEmpty()) {
            String meldung =
                    "Keine relevanten Mietverträge für Wartung Rauchwarnmelder HH im Kalenderjahr "
                            + jahr;
            protokoll.zeile("Kalenderjahr %d — %s", jahr, meldung);
            throw new IllegalStateException(meldung);
        }
        protokoll.zeile(
                "Kalenderjahr %d — %d relevante Mietverträge für Wartung Rauchwarnmelder HH",
                jahr, relevante.size());

        List<BigDecimal> vorlaeufigeAnteile = new ArrayList<>(relevante.size());
        List<BigDecimal> gesamtgroessen = new ArrayList<>(relevante.size());
        BigDecimal vorlaeufigeGesamtsumme = BigDecimal.ZERO;
        for (RelevanterVertrag eintrag : relevante) {
            BigDecimal gesamtgroesse = gesamtbezugsgröße(eintrag.schluessel());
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

            vorlaeufigeAnteile.add(vorlaeufigerAnteil);
            gesamtgroessen.add(gesamtgroesse);
            vorlaeufigeGesamtsumme = vorlaeufigeGesamtsumme.add(vorlaeufigerAnteil);
        }

        protokoll.zeile(
                "Kalenderjahr %d — vorläufige Gesamtsumme Wartung Rauchwarnmelder HH: %s EUR",
                jahr, vorlaeufigeGesamtsumme.toPlainString());

        BigDecimal korrekturfaktor = korrekturfaktor(betrag, vorlaeufigeGesamtsumme, jahr, protokoll);
        protokoll.zeile(
                "Kalenderjahr %d — Korrekturfaktor Wartung Rauchwarnmelder HH: %s"
                        + " (Belegbetrag %s / vorläufige Gesamtsumme %s)",
                jahr,
                korrekturfaktor.toPlainString(),
                betrag.toPlainString(),
                vorlaeufigeGesamtsumme.toPlainString());

        BigDecimal finaleGesamtsumme = BigDecimal.ZERO;
        for (int i = 0; i < relevante.size(); i++) {
            RelevanterVertrag eintrag = relevante.get(i);
            BigDecimal vorlaeufigerAnteil = vorlaeufigeAnteile.get(i);
            BigDecimal finalerAnteil = vorlaeufigerAnteil
                    .multiply(korrekturfaktor)
                    .setScale(FINAL_ANTEIL_SKALA, RoundingMode.DOWN);
            protokoll.zeile(
                    "MV %s — vorläufiger Kostenanteil: %s, Korrekturfaktor: %s,"
                            + " finaler Kostenanteil: %s",
                    eintrag.vertrag().id,
                    vorlaeufigerAnteil.toPlainString(),
                    korrekturfaktor.toPlainString(),
                    finalerAnteil.toPlainString());
            daten.erfasse(
                    KOSTENART_NAME,
                    eintrag.vertrag().id,
                    mieterName(eintrag.vertrag().mieter),
                    Abrechnungsdaten.mieteinheitLabel(eintrag.vertrag()),
                    eintrag.schluessel().schluesselwert(),
                    eintrag.individuelleBezugsgröße(),
                    eintrag.abrechnungsdauer().tage(),
                    gesamtgroessen.get(i),
                    jahresdauer.tage(),
                    betrag,
                    vorlaeufigerAnteil,
                    vorlaeufigeGesamtsumme,
                    korrekturfaktor,
                    finalerAnteil);
            finaleGesamtsumme = finaleGesamtsumme.add(finalerAnteil);
        }

        protokoll.zeile(
                "Kalenderjahr %d — finale Gesamtsumme Wartung Rauchwarnmelder HH: %s EUR",
                jahr, finaleGesamtsumme.toPlainString());
    }

    /**
     * {@code Belegbetrag / vorläufige Gesamtsumme}. Bei Belegbetrag und Gesamtsumme 0 → 1
     * (keine Korrektur nötig). Gesamtsumme 0 bei positivem Belegbetrag → Fehler.
     */
    static BigDecimal korrekturfaktor(
            BigDecimal belegbetrag,
            BigDecimal vorlaeufigeGesamtsumme,
            int jahr,
            Protokoll protokoll) {
        if (vorlaeufigeGesamtsumme.compareTo(BigDecimal.ZERO) == 0) {
            if (belegbetrag.compareTo(BigDecimal.ZERO) == 0) {
                return BigDecimal.ONE.setScale(ANTEIL_SKALA);
            }
            String meldung = "vorläufige Gesamtsumme Wartung Rauchwarnmelder HH 0 bei Belegbetrag "
                    + belegbetrag.toPlainString()
                    + " (Division durch null)";
            protokoll.zeile("Kalenderjahr %d — %s", jahr, meldung);
            throw new IllegalStateException(meldung);
        }
        return belegbetrag.divide(vorlaeufigeGesamtsumme, ANTEIL_SKALA, RoundingMode.HALF_UP);
    }

    /** Anzahl Tage des Kalenderjahres als {@link Abrechnungsjahrdauer} aus dem Zeitraum. */
    Abrechnungsjahrdauer jahresdauer(int jahr) {
        return Abrechnungsjahrzeitraum.aus(jahr).dauer();
    }

    /**
     * Ermittelt den Belegbetrag für Jahr und Kostenart Wartung Rauchwarnmelder HH.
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
     * Filtert aus den aktiven Mietverträgen jene mit Umlage Kostenart Wartung Rauchwarnmelder HH.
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
     * Gesamtbezugsgröße: Anzahl Rauchwarnmelder → {@value #KONSTANTE_RWMHH},
     * Wohnfläche → {@value #KONSTANTE_WOHNFLAECHE}.
     */
    static BigDecimal gesamtbezugsgröße(Kostenschluessel schluessel) {
        if (schluessel == Kostenschluessel.ANZAHL_RAUCHWARNMELDER) {
            Konstante konstante = Konstante.findById(KONSTANTE_RWMHH);
            if (konstante == null || konstante.wert == null) {
                throw new IllegalStateException(
                        "Konstante " + KONSTANTE_RWMHH + " (Rauchwarnmelder Hinterhaus) fehlt");
            }
            return konstante.wert;
        }
        if (schluessel == Kostenschluessel.WOHNFLAECHE) {
            return FlaechenGesamtbezugsgröße.fuer(Kostenschluessel.WOHNFLAECHE);
        }
        throw new IllegalArgumentException(
                "Kein zulässiger Schlüssel für Gesamtbezugsgröße Wartung Rauchwarnmelder HH: "
                        + (schluessel == null ? "null" : schluessel.schluesselwert()));
    }

    /** Wohnfläche-Gesamtbezugsgröße = Konstante {@value #KONSTANTE_WOHNFLAECHE}. */
    static BigDecimal wohnflaecheGesamtbezugsgröße() {
        return FlaechenGesamtbezugsgröße.fuer(Kostenschluessel.WOHNFLAECHE);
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
     * Ein für die Wartung-Rauchwarnmelder-HH-Umlage relevanter Mietvertrag mit ermittelten
     * Bezugsgrößen.
     */
    record RelevanterVertrag(
            Mietvertrag vertrag,
            Kostenschluessel schluessel,
            BigDecimal individuelleBezugsgröße,
            Abrechnungsdauer abrechnungsdauer) {

        static RelevanterVertrag aus(MietvertragKostenartZuordnung zeile, Abrechnungsjahrzeitraum zeitraum) {
            Kostenschluessel schluessel = zeile.kostenschluessel;
            if (schluessel != Kostenschluessel.ANZAHL_RAUCHWARNMELDER
                    && schluessel != Kostenschluessel.WOHNFLAECHE) {
                throw new IllegalStateException(
                        "Unzulässiger Umlagenschlüssel für Wartung Rauchwarnmelder HH bei Mietvertrag "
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
            int anzahl = vertrag.mieteinheit.rauchwarnmelder;
            if (anzahl < 0) {
                throw new IllegalStateException(
                        "Anzahl Rauchwarnmelder ungültig bei Mietvertrag " + vertrag.id);
            }
            return BigDecimal.valueOf(anzahl);
        }
    }
}
