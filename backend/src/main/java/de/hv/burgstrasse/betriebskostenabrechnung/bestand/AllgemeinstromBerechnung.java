package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.util.List;

/**
 * Subroutine für die Kostenart Allgemeinstrom (Katalogname {@link #KOSTENART_NAME}).
 *
 * <p>Belegbetrag: Belege mit Abrechnungsjahr = Kalenderjahr und Kostenart Allgemeinstrom.
 * Ein Beleg → dessen Betrag; mehrere Belege → Summe der Beträge; kein Beleg → 0.
 *
 * <p>Jahresdauer: {@link Abrechnungsjahrdauer} aus dem {@link Abrechnungsjahrzeitraum}
 * (365 bzw. 366 im Schaltjahr).
 */
@ApplicationScoped
public class AllgemeinstromBerechnung {
    public static final String KOSTENART_NAME = "Allgemeinstrom";

    public void berechnen(int jahr, Protokoll protokoll) {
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
}
