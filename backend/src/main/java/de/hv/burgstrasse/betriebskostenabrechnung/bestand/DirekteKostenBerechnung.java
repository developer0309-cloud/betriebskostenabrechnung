package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Direkte Kosten des Abrechnungsjahres: abrechnungsrelevante {@link Kostenkennzeichen#DIREKT}-Belege
 * werden je Mieter summiert und dem ersten aktiven Mietvertrag dieses Mieters
 * ({@link Mietvertrag#NACH_UEBERSICHT}) zugeordnet. Keine Umlage; Schlüssel
 * {@link Kostenschluessel#DIREKT}.
 */
@ApplicationScoped
public class DirekteKostenBerechnung {
    public static final String KOSTENART_NAME = Kostenart.DIREKTE_KOSTEN_NAME;

    static final int FINAL_ANTEIL_SKALA = 2;

    public void berechnen(
            int jahr, Protokoll protokoll, List<Mietvertrag> aktiveImJahr, Abrechnungsdaten daten) {
        protokoll.zeile("Kalenderjahr %d — Berechnung Direkte Kosten", jahr);
        Abrechnungsjahrzeitraum zeitraum = Abrechnungsjahrzeitraum.aus(jahr);
        Abrechnungsjahrdauer jahresdauer = zeitraum.dauer();

        List<Beleg> belege = relevanteBelege(jahr);
        if (belege.isEmpty()) {
            protokoll.zeile(
                    "Kalenderjahr %d — keine abrechnungsrelevanten direkten Belege; Betrag 0",
                    jahr);
            return;
        }

        Map<Long, BigDecimal> summeJeMieter = new LinkedHashMap<>();
        for (Beleg beleg : belege) {
            if (beleg.mieter == null || beleg.mieter.id == null) {
                String meldung = "Direkter Beleg id=" + beleg.id + " ohne Mieter";
                protokoll.zeile("Kalenderjahr %d — %s", jahr, meldung);
                throw new IllegalStateException(meldung);
            }
            summeJeMieter.merge(beleg.mieter.id, beleg.betrag, BigDecimal::add);
        }

        BigDecimal gesamtsumme = summeJeMieter.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);
        protokoll.zeile(
                "Kalenderjahr %d — Direkte Kosten Belegbetrag: %s EUR (%d Belege, %d Mieter)",
                jahr, gesamtsumme.toPlainString(), belege.size(), summeJeMieter.size());

        Map<Long, Mietvertrag> vertragJeMieter = vertragJeMieter(aktiveImJahr);
        for (Map.Entry<Long, BigDecimal> eintrag : summeJeMieter.entrySet()) {
            Long mieterId = eintrag.getKey();
            BigDecimal mieterSumme = eintrag.getValue().setScale(FINAL_ANTEIL_SKALA, RoundingMode.HALF_UP);
            Mietvertrag vertrag = vertragJeMieter.get(mieterId);
            if (vertrag == null) {
                String meldung = "Kein aktiver Mietvertrag für Mieter id=" + mieterId
                        + " bei direkten Kosten im Kalenderjahr " + jahr;
                protokoll.zeile("Kalenderjahr %d — %s", jahr, meldung);
                throw new IllegalStateException(meldung);
            }
            Abrechnungsdauer dauer = Abrechnungsdauer.aus(vertrag, zeitraum);
            protokoll.zeile(
                    "MV %s — Mieter: %s, Umlagenschlüssel: %s, direkte Kosten: %s EUR",
                    vertrag.id,
                    Abrechnungsdaten.mieterLabel(vertrag.mieter),
                    Kostenschluessel.DIREKT.schluesselwert(),
                    mieterSumme.toPlainString());
            daten.erfasse(
                    KOSTENART_NAME,
                    vertrag.id,
                    Abrechnungsdaten.mieterLabel(vertrag.mieter),
                    Abrechnungsdaten.mieteinheitLabel(vertrag),
                    Kostenschluessel.DIREKT.schluesselwert(),
                    BigDecimal.ONE,
                    dauer.tage(),
                    BigDecimal.ONE,
                    jahresdauer.tage(),
                    gesamtsumme,
                    mieterSumme,
                    gesamtsumme,
                    BigDecimal.ONE.setScale(10),
                    mieterSumme);
        }
        protokoll.zeile("Kalenderjahr %d — Direkte Kosten erfasst", jahr);
    }

    static List<Beleg> relevanteBelege(int jahr) {
        return Beleg.<Beleg>list("abrechnungsjahr.jahr", jahr).stream()
                .filter(beleg -> beleg.kennzeichen == Kostenkennzeichen.DIREKT)
                .filter(beleg -> beleg.abrechnungsrelevant)
                .sorted((links, rechts) -> Long.compare(
                        links.id == null ? 0L : links.id,
                        rechts.id == null ? 0L : rechts.id))
                .toList();
    }

    /**
     * Pro Mieter der erste aktive Mietvertrag in Übersichtssortierung.
     * Weitere Verträge desselben Mieters erhalten keine direkten Kosten.
     */
    static Map<Long, Mietvertrag> vertragJeMieter(List<Mietvertrag> aktiveImJahr) {
        Map<Long, Mietvertrag> ergebnis = new LinkedHashMap<>();
        for (Mietvertrag vertrag : aktiveImJahr) {
            if (vertrag == null || vertrag.mieter == null || vertrag.mieter.id == null) {
                continue;
            }
            ergebnis.putIfAbsent(vertrag.mieter.id, vertrag);
        }
        return ergebnis;
    }
}
