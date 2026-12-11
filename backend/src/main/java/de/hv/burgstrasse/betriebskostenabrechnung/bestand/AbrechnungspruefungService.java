package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Prüft die Datengrundlage vor der Abrechnungserstellung für ein Kalenderjahr.
 */
@ApplicationScoped
public class AbrechnungspruefungService {
    static final String CODE_ABRECHNUNGSJAHR = "ABRECHNUNGSJAHR";
    static final String CODE_VERTRAEGE_LUECKENLOS = "VERTRAEGE_LUECKENLOS";
    static final String CODE_PERSONEN = "PERSONEN";
    static final String CODE_BELEGE = "BELEGE";
    static final String CODE_VERTRAEGE_OHNE_UEBERLAPPUNG = "VERTRAEGE_OHNE_UEBERLAPPUNG";
    static final String CODE_EINHEITEN_STAMMDATEN = "EINHEITEN_STAMMDATEN";
    static final String CODE_BELEGE_GUELTIG = "BELEGE_GUELTIG";
    static final String CODE_ALLGEMEINSTROM_SCHLUESSEL = "ALLGEMEINSTROM_SCHLUESSEL";
    static final String CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL = "NIEDERSCHLAGSWASSER_SCHLUESSEL";
    static final String CODE_MUELLABFUHR_SCHLUESSEL = "MUELLABFUHR_SCHLUESSEL";
    static final String CODE_STRASSENREINIGUNG_SCHLUESSEL = "STRASSENREINIGUNG_SCHLUESSEL";
    static final String CODE_GRUNDSTEUER_SCHLUESSEL = "GRUNDSTEUER_SCHLUESSEL";
    static final String CODE_VERSICHERUNGEN_SCHLUESSEL = "VERSICHERUNGEN_SCHLUESSEL";
    static final String CODE_GEBAEUDEREINIGUNG_SCHLUESSEL = "GEBAEUDEREINIGUNG_SCHLUESSEL";
    static final String CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL =
            "WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL";
    static final String CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL =
            "WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL";
    static final String CODE_WASSERKOSTEN_HH_SCHLUESSEL = "WASSERKOSTEN_HH_SCHLUESSEL";
    static final String CODE_ABWASSERKOSTEN_HH_SCHLUESSEL = "ABWASSERKOSTEN_HH_SCHLUESSEL";
    static final String CODE_WASSERKOSTEN_VH_SCHLUESSEL = "WASSERKOSTEN_VH_SCHLUESSEL";
    static final String CODE_ABWASSERKOSTEN_VH_SCHLUESSEL = "ABWASSERKOSTEN_VH_SCHLUESSEL";
    static final String KOSTENART_NIEDERSCHLAGSWASSER = "Niederschlagswasser";
    static final String KOSTENART_MUELLABFUHR = "Müllabfuhr";
    static final String KOSTENART_STRASSENREINIGUNG = "Strassenreinigung";
    static final String KOSTENART_GRUNDSTEUER = "Grundsteuer";
    static final String KOSTENART_VERSICHERUNGEN = "Versicherungen";
    static final String KOSTENART_GEBAEUDEREINIGUNG = "Gebäudereinigung";
    static final String KOSTENART_WARTUNG_RAUCHWARNMELDER_HH = "Wartung Rauchwarnmelder HH";
    static final String KOSTENART_WARTUNG_RAUCHWARNMELDER_VH = "Wartung Rauchwarnmelder VH";
    static final String KOSTENART_WASSERKOSTEN_HH = "Wasserkosten HH";
    static final String KOSTENART_ABWASSERKOSTEN_HH = "Abwasserkosten HH";
    static final String KOSTENART_WASSERKOSTEN_VH = "Wasserkosten VH";
    static final String KOSTENART_ABWASSERKOSTEN_VH = "Abwasserkosten VH";

    public Ergebnis pruefen(int jahr) {
        List<Pruefpunkt> punkte = new ArrayList<>();

        Abrechnungsjahr abrechnungsjahr = Abrechnungsjahr.findById(jahr);
        boolean jahrOk = abrechnungsjahr != null;
        punkte.add(punkt(
                CODE_ABRECHNUNGSJAHR,
                "Abrechnungsjahr existiert im Katalog",
                jahrOk,
                jahrOk ? null : "Das Abrechnungsjahr " + jahr + " ist nicht angeboten."));

        List<Mietvertrag> vertraegeImJahr = Mietvertrag.<Mietvertrag>listAll().stream()
                .filter(vertrag -> Vertragsregeln.jahrSchneidetVertragszeit(
                        jahr, vertrag.vertragsbeginn, vertrag.vertragsende))
                .sorted(Mietvertrag.NACH_UEBERSICHT)
                .toList();

        List<String> luecken = lueckenJeMieteinheit(jahr, vertraegeImJahr);
        boolean lueckenlosOk = luecken.isEmpty();
        punkte.add(punkt(
                CODE_VERTRAEGE_LUECKENLOS,
                "Mietverträge je Mieteinheit lückenlos im Kalenderjahr",
                lueckenlosOk,
                lueckenlosOk ? null : "Lücken in: " + String.join("; ", luecken)));

        List<String> mieterOhnePersonen = mieterOhnePersonen(vertraegeImJahr);
        boolean personenOk = mieterOhnePersonen.isEmpty();
        punkte.add(punkt(
                CODE_PERSONEN,
                "Mieter der Mietverträge haben natürliche Personen",
                personenOk,
                personenOk
                        ? null
                        : "Mieter ohne Personen: " + String.join(", ", mieterOhnePersonen)));

        List<Beleg> belege = Beleg.<Beleg>list("abrechnungsjahr.jahr", jahr);
        List<Beleg> ohneKostenart = belege.stream()
                .filter(beleg -> beleg.kostenart == null && beleg.kennzeichen != Kostenkennzeichen.DIREKT)
                .toList();
        boolean belegeOk = !belege.isEmpty() && ohneKostenart.isEmpty();
        String belegeHinweis;
        if (belege.isEmpty()) {
            belegeHinweis = "Für " + jahr + " sind keine Belege erfasst.";
        } else if (!ohneKostenart.isEmpty()) {
            belegeHinweis = ohneKostenart.size() + " Beleg(e) ohne Kostenart.";
        } else {
            belegeHinweis = null;
        }
        punkte.add(punkt(
                CODE_BELEGE,
                "Belege im Jahr vorhanden und indirekte mit Kostenart",
                belegeOk,
                belegeHinweis));

        List<String> ueberlappungen = ueberlappendeVertraege(vertraegeImJahr);
        boolean ueberlappungOk = ueberlappungen.isEmpty();
        punkte.add(punkt(
                CODE_VERTRAEGE_OHNE_UEBERLAPPUNG,
                "Keine überlappenden Verträge derselben Einheit im Jahr",
                ueberlappungOk,
                ueberlappungOk ? null : "Überlappungen: " + String.join("; ", ueberlappungen)));

        List<String> stammdatenProbleme = stammdatenProbleme(vertraegeImJahr);
        boolean stammdatenOk = stammdatenProbleme.isEmpty();
        punkte.add(punkt(
                CODE_EINHEITEN_STAMMDATEN,
                "Häuser und Einheiten der betroffenen Verträge vollständig",
                stammdatenOk,
                stammdatenOk ? null : String.join(" ", stammdatenProbleme)));

        List<String> ungueltigeBelege = ungueltigeBelege(belege, jahr);
        boolean belegeGueltigOk = ungueltigeBelege.isEmpty();
        punkte.add(punkt(
                CODE_BELEGE_GUELTIG,
                "Keine offenen oder ungültigen Belege",
                belegeGueltigOk,
                belegeGueltigOk ? null : "Ungültig: " + String.join("; ", ungueltigeBelege)));

        List<String> unzulaessigeAllgemeinstrom = allgemeinstromMitFalschemSchluessel(vertraegeImJahr);
        boolean allgemeinstromSchluesselOk = unzulaessigeAllgemeinstrom.isEmpty();
        punkte.add(punkt(
                CODE_ALLGEMEINSTROM_SCHLUESSEL,
                "Allgemeinstrom-Umlagen nur Wohnfläche oder Personen",
                allgemeinstromSchluesselOk,
                allgemeinstromSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeAllgemeinstrom)));

        List<String> unzulaessigeNiederschlagswasser =
                niederschlagswasserMitFalschemSchluessel(vertraegeImJahr);
        boolean niederschlagswasserSchluesselOk = unzulaessigeNiederschlagswasser.isEmpty();
        punkte.add(punkt(
                CODE_NIEDERSCHLAGSWASSER_SCHLUESSEL,
                "Niederschlagswasser-Umlagen nur Mietfläche",
                niederschlagswasserSchluesselOk,
                niederschlagswasserSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeNiederschlagswasser)));

        List<String> unzulaessigeMuellabfuhr = muellabfuhrMitFalschemSchluessel(vertraegeImJahr);
        boolean muellabfuhrSchluesselOk = unzulaessigeMuellabfuhr.isEmpty();
        punkte.add(punkt(
                CODE_MUELLABFUHR_SCHLUESSEL,
                "Müllabfuhr-Umlagen nur Mietfläche",
                muellabfuhrSchluesselOk,
                muellabfuhrSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeMuellabfuhr)));

        List<String> unzulaessigeStrassenreinigung =
                strassenreinigungMitFalschemSchluessel(vertraegeImJahr);
        boolean strassenreinigungSchluesselOk = unzulaessigeStrassenreinigung.isEmpty();
        punkte.add(punkt(
                CODE_STRASSENREINIGUNG_SCHLUESSEL,
                "Strassenreinigung-Umlagen nur Mietfläche",
                strassenreinigungSchluesselOk,
                strassenreinigungSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeStrassenreinigung)));

        List<String> unzulaessigeGrundsteuer = grundsteuerMitFalschemSchluessel(vertraegeImJahr);
        boolean grundsteuerSchluesselOk = unzulaessigeGrundsteuer.isEmpty();
        punkte.add(punkt(
                CODE_GRUNDSTEUER_SCHLUESSEL,
                "Grundsteuer-Umlagen nur Mietfläche",
                grundsteuerSchluesselOk,
                grundsteuerSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeGrundsteuer)));

        List<String> unzulaessigeVersicherungen = versicherungenMitFalschemSchluessel(vertraegeImJahr);
        boolean versicherungenSchluesselOk = unzulaessigeVersicherungen.isEmpty();
        punkte.add(punkt(
                CODE_VERSICHERUNGEN_SCHLUESSEL,
                "Versicherungen-Umlagen nur Mietfläche",
                versicherungenSchluesselOk,
                versicherungenSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeVersicherungen)));

        List<String> unzulaessigeGebaeudereinigung =
                gebaeudereinigungMitFalschemSchluessel(vertraegeImJahr);
        boolean gebaeudereinigungSchluesselOk = unzulaessigeGebaeudereinigung.isEmpty();
        punkte.add(punkt(
                CODE_GEBAEUDEREINIGUNG_SCHLUESSEL,
                "Gebäudereinigung-Umlagen nur Wohneinheit oder Wohnfläche",
                gebaeudereinigungSchluesselOk,
                gebaeudereinigungSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeGebaeudereinigung)));

        List<String> unzulaessigeWartungRwmHh =
                wartungRauchwarnmelderHhMitFalschemSchluessel(vertraegeImJahr);
        boolean wartungRwmHhSchluesselOk = unzulaessigeWartungRwmHh.isEmpty();
        punkte.add(punkt(
                CODE_WARTUNG_RAUCHWARNMELDER_HH_SCHLUESSEL,
                "Wartung-Rauchwarnmelder-HH-Umlagen nur Anzahl Rauchwarnmelder oder Wohnfläche",
                wartungRwmHhSchluesselOk,
                wartungRwmHhSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeWartungRwmHh)));

        List<String> unzulaessigeWartungRwmVh =
                wartungRauchwarnmelderVhMitFalschemSchluessel(vertraegeImJahr);
        boolean wartungRwmVhSchluesselOk = unzulaessigeWartungRwmVh.isEmpty();
        punkte.add(punkt(
                CODE_WARTUNG_RAUCHWARNMELDER_VH_SCHLUESSEL,
                "Wartung-Rauchwarnmelder-VH-Umlagen nur Anzahl Rauchwarnmelder oder Wohnfläche",
                wartungRwmVhSchluesselOk,
                wartungRwmVhSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeWartungRwmVh)));

        List<String> unzulaessigeWasserkostenHh =
                wasserkostenHhMitFalschemSchluessel(vertraegeImJahr);
        boolean wasserkostenHhSchluesselOk = unzulaessigeWasserkostenHh.isEmpty();
        punkte.add(punkt(
                CODE_WASSERKOSTEN_HH_SCHLUESSEL,
                "Wasserkosten-HH-Umlagen nur Wohnfläche",
                wasserkostenHhSchluesselOk,
                wasserkostenHhSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeWasserkostenHh)));

        List<String> unzulaessigeAbwasserkostenHh =
                abwasserkostenHhMitFalschemSchluessel(vertraegeImJahr);
        boolean abwasserkostenHhSchluesselOk = unzulaessigeAbwasserkostenHh.isEmpty();
        punkte.add(punkt(
                CODE_ABWASSERKOSTEN_HH_SCHLUESSEL,
                "Abwasserkosten-HH-Umlagen nur Wohnfläche",
                abwasserkostenHhSchluesselOk,
                abwasserkostenHhSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeAbwasserkostenHh)));

        List<String> unzulaessigeWasserkostenVh =
                wasserkostenVhMitFalschemSchluessel(vertraegeImJahr);
        boolean wasserkostenVhSchluesselOk = unzulaessigeWasserkostenVh.isEmpty();
        punkte.add(punkt(
                CODE_WASSERKOSTEN_VH_SCHLUESSEL,
                "Wasserkosten-VH-Umlagen nur Wohnfläche",
                wasserkostenVhSchluesselOk,
                wasserkostenVhSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeWasserkostenVh)));

        List<String> unzulaessigeAbwasserkostenVh =
                abwasserkostenVhMitFalschemSchluessel(vertraegeImJahr);
        boolean abwasserkostenVhSchluesselOk = unzulaessigeAbwasserkostenVh.isEmpty();
        punkte.add(punkt(
                CODE_ABWASSERKOSTEN_VH_SCHLUESSEL,
                "Abwasserkosten-VH-Umlagen nur Wohnfläche",
                abwasserkostenVhSchluesselOk,
                abwasserkostenVhSchluesselOk
                        ? null
                        : "Unzulässige Schlüssel: " + String.join("; ", unzulaessigeAbwasserkostenVh)));

        List<RelevanterMietvertrag> relevante = vertraegeImJahr.stream()
                .map(RelevanterMietvertrag::von)
                .toList();

        boolean abrechnungMoeglich = punkte.stream().allMatch(Pruefpunkt::bestanden);
        return new Ergebnis(jahr, List.copyOf(punkte), abrechnungMoeglich, List.copyOf(relevante));
    }

    /**
     * Prüft je Mieteinheit, dass die auf das Jahr geschnittenen Vertragszeiträume
     * lückenlos aneinanderliegen (keine Lücke zwischen den Zeiträumen).
     */
    static List<String> lueckenJeMieteinheit(int jahr, List<Mietvertrag> vertraegeImJahr) {
        LocalDate jahrBeginn = LocalDate.of(jahr, 1, 1);
        LocalDate jahrEnde = LocalDate.of(jahr, 12, 31);
        Map<Long, List<Mietvertrag>> nachEinheit = vertraegeImJahr.stream()
                .collect(Collectors.groupingBy(
                        vertrag -> vertrag.mieteinheit.id,
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<String> luecken = new ArrayList<>();
        for (Map.Entry<Long, List<Mietvertrag>> eintrag : nachEinheit.entrySet()) {
            List<Zeitraum> zeitraeume = eintrag.getValue().stream()
                    .map(vertrag -> clip(vertrag.vertragsbeginn, vertrag.vertragsende, jahrBeginn, jahrEnde))
                    .sorted(Comparator.comparing(Zeitraum::beginn).thenComparing(Zeitraum::ende))
                    .toList();
            for (int i = 1; i < zeitraeume.size(); i++) {
                Zeitraum vorher = zeitraeume.get(i - 1);
                Zeitraum aktuell = zeitraeume.get(i);
                if (aktuell.beginn().isAfter(vorher.ende().plusDays(1))) {
                    Mieteinheit einheit = eintrag.getValue().get(0).mieteinheit;
                    luecken.add(einheit.gebaeude.kuerzel + "-" + einheit.bezeichnung
                            + " (" + vorher.ende().plusDays(1) + "–" + aktuell.beginn().minusDays(1) + ")");
                    break;
                }
            }
        }
        return luecken.stream().sorted().toList();
    }

    static List<String> ueberlappendeVertraege(List<Mietvertrag> vertraegeImJahr) {
        Map<Long, List<Mietvertrag>> nachEinheit = vertraegeImJahr.stream()
                .collect(Collectors.groupingBy(
                        vertrag -> vertrag.mieteinheit.id,
                        LinkedHashMap::new,
                        Collectors.toList()));
        List<String> konflikte = new ArrayList<>();
        for (List<Mietvertrag> gruppe : nachEinheit.values()) {
            List<Mietvertrag> sortiert = gruppe.stream()
                    .sorted(Comparator.comparing((Mietvertrag v) -> v.vertragsbeginn).thenComparing(v -> v.id))
                    .toList();
            for (int i = 0; i < sortiert.size(); i++) {
                for (int j = i + 1; j < sortiert.size(); j++) {
                    Mietvertrag links = sortiert.get(i);
                    Mietvertrag rechts = sortiert.get(j);
                    if (Vertragsregeln.ueberschneidet(
                            links.vertragsbeginn, links.vertragsende,
                            rechts.vertragsbeginn, rechts.vertragsende)) {
                        konflikte.add(links.id + " ↔ " + rechts.id);
                    }
                }
            }
        }
        return konflikte.stream().sorted().toList();
    }

    private static List<String> stammdatenProbleme(List<Mietvertrag> vertraegeImJahr) {
        List<String> probleme = new ArrayList<>();
        vertraegeImJahr.stream()
                .map(vertrag -> vertrag.mieteinheit)
                .distinct()
                .sorted(Comparator.comparing((Mieteinheit e) -> e.gebaeude.kuerzel).thenComparing(e -> e.bezeichnung))
                .forEach(einheit -> {
                    String kennung = einheit.gebaeude == null
                            ? "Einheit " + einheit.id
                            : einheit.gebaeude.kuerzel + "-" + einheit.bezeichnung;
                    if (einheit.gebaeude == null || einheit.gebaeude.kuerzel == null || einheit.gebaeude.kuerzel.isBlank()) {
                        probleme.add(kennung + ": Haus fehlt.");
                    }
                    if (einheit.wohnflaeche == null || einheit.wohnflaeche.compareTo(BigDecimal.ZERO) <= 0) {
                        probleme.add(kennung + ": Wohnfläche fehlt oder ungültig.");
                    }
                    if (einheit.rauchwarnmelder < 0) {
                        probleme.add(kennung + ": Rauchwarnmelder ungültig.");
                    }
                });
        return probleme;
    }

    /**
     * Valuta ist im Modell durch die Jahrzuordnung (Abrechnungsjahr) ersetzt.
     * Geprüft werden Betrag, Jahrzuordnung und Beleg-Invarianten.
     */
    private static List<String> ungueltigeBelege(List<Beleg> belege, int jahr) {
        List<String> probleme = new ArrayList<>();
        for (Beleg beleg : belege) {
            List<String> gruende = new ArrayList<>();
            if (beleg.betrag == null
                    || (beleg.betrag.signum() < 0 && beleg.kennzeichen != Kostenkennzeichen.DIREKT)) {
                gruende.add("Betrag fehlt oder negativ");
            } else {
                try {
                    beleg.betrag.setScale(2, RoundingMode.UNNECESSARY);
                } catch (ArithmeticException ex) {
                    gruende.add("Betrag nicht auf den Cent genau");
                }
            }
            if (beleg.abrechnungsjahr == null) {
                gruende.add("Jahrzuordnung fehlt");
            } else if (beleg.abrechnungsjahr.jahr != jahr) {
                gruende.add("Jahrzuordnung weicht ab");
            } else if (Abrechnungsjahr.findById(beleg.abrechnungsjahr.jahr) == null) {
                gruende.add("Jahrzuordnung nicht im Katalog");
            }
            if (beleg.kennzeichen == null) {
                gruende.add("Kennzeichen fehlt");
            } else if (beleg.kennzeichen == Kostenkennzeichen.DIREKT && beleg.mieter == null) {
                gruende.add("direkter Beleg ohne Mieter");
            } else if (beleg.kennzeichen == Kostenkennzeichen.INDIREKT && beleg.mieter != null) {
                gruende.add("indirekter Beleg mit Mieter");
            } else if (beleg.kennzeichen == Kostenkennzeichen.INDIREKT && beleg.kostenart == null) {
                gruende.add("indirekter Beleg ohne Kostenart");
            }
            if (!gruende.isEmpty()) {
                probleme.add("Beleg " + beleg.id + " (" + String.join(", ", gruende) + ")");
            }
        }
        return probleme;
    }

    private static Zeitraum clip(LocalDate beginn, LocalDate ende, LocalDate jahrBeginn, LocalDate jahrEnde) {
        LocalDate von = beginn.isBefore(jahrBeginn) ? jahrBeginn : beginn;
        LocalDate bis = ende.isAfter(jahrEnde) ? jahrEnde : ende;
        return new Zeitraum(von, bis);
    }

    private static List<String> mieterOhnePersonen(List<Mietvertrag> vertraege) {
        return vertraege.stream()
                .map(vertrag -> vertrag.mieter)
                .filter(mieter -> mieter.personen == null || mieter.personen.isEmpty())
                .map(mieter -> "Mieter " + mieter.id)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Für aktive Verträge mit Umlage Allgemeinstrom sind nur Wohnfläche und Personen erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Allgemeinstrom-Umlage gelten als ok.
     */
    static List<String> allgemeinstromMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        if (vertraegeImJahr.isEmpty()) {
            return List.of();
        }
        var vertragIds = vertraegeImJahr.stream().map(vertrag -> vertrag.id).collect(Collectors.toSet());
        return MietvertragKostenartZuordnung.<MietvertragKostenartZuordnung>listAll().stream()
                .filter(zeile -> vertragIds.contains(zeile.mietvertrag.id))
                .filter(zeile -> AllgemeinstromBerechnung.KOSTENART_NAME.equals(zeile.kostenart.name))
                .filter(zeile -> zeile.kostenschluessel != Kostenschluessel.WOHNFLAECHE
                        && zeile.kostenschluessel != Kostenschluessel.PERSONEN)
                .map(zeile -> zeile.mietvertrag.id + " → " + zeile.kostenschluessel.schluesselwert())
                .sorted()
                .toList();
    }

    /**
     * Für aktive Verträge mit Umlage Niederschlagswasser ist nur Mietfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Niederschlagswasser-Umlage gelten als ok.
     */
    static List<String> niederschlagswasserMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_NIEDERSCHLAGSWASSER, Kostenschluessel.MIETFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Müllabfuhr ist nur Mietfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Müllabfuhr-Umlage gelten als ok.
     */
    static List<String> muellabfuhrMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_MUELLABFUHR, Kostenschluessel.MIETFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Strassenreinigung ist nur Mietfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Strassenreinigung-Umlage gelten als ok.
     */
    static List<String> strassenreinigungMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_STRASSENREINIGUNG, Kostenschluessel.MIETFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Grundsteuer ist nur Mietfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Grundsteuer-Umlage gelten als ok.
     */
    static List<String> grundsteuerMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_GRUNDSTEUER, Kostenschluessel.MIETFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Versicherungen ist nur Mietfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Versicherungen-Umlage gelten als ok.
     */
    static List<String> versicherungenMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_VERSICHERUNGEN, Kostenschluessel.MIETFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Wartung Rauchwarnmelder HH sind nur Anzahl Rauchwarnmelder
     * und Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne diese Umlage gelten als ok.
     */
    static List<String> wartungRauchwarnmelderHhMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr,
                KOSTENART_WARTUNG_RAUCHWARNMELDER_HH,
                Kostenschluessel.ANZAHL_RAUCHWARNMELDER,
                Kostenschluessel.WOHNFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Wartung Rauchwarnmelder VH sind nur Anzahl Rauchwarnmelder
     * und Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne diese Umlage gelten als ok.
     */
    static List<String> wartungRauchwarnmelderVhMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr,
                KOSTENART_WARTUNG_RAUCHWARNMELDER_VH,
                Kostenschluessel.ANZAHL_RAUCHWARNMELDER,
                Kostenschluessel.WOHNFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Wasserkosten HH ist nur Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne diese Umlage gelten als ok.
     */
    static List<String> wasserkostenHhMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_WASSERKOSTEN_HH, Kostenschluessel.WOHNFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Abwasserkosten HH ist nur Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne diese Umlage gelten als ok.
     */
    static List<String> abwasserkostenHhMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_ABWASSERKOSTEN_HH, Kostenschluessel.WOHNFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Wasserkosten VH ist nur Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne diese Umlage gelten als ok.
     */
    static List<String> wasserkostenVhMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_WASSERKOSTEN_VH, Kostenschluessel.WOHNFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Abwasserkosten VH ist nur Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne diese Umlage gelten als ok.
     */
    static List<String> abwasserkostenVhMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        return umlageMitFalschemSchluessel(
                vertraegeImJahr, KOSTENART_ABWASSERKOSTEN_VH, Kostenschluessel.WOHNFLAECHE);
    }

    /**
     * Für aktive Verträge mit Umlage Gebäudereinigung sind nur Wohneinheit und Wohnfläche erlaubt.
     * Andere Umlagen bleiben unberührt; Verträge ohne Gebäudereinigung-Umlage gelten als ok.
     */
    static List<String> gebaeudereinigungMitFalschemSchluessel(List<Mietvertrag> vertraegeImJahr) {
        if (vertraegeImJahr.isEmpty()) {
            return List.of();
        }
        var vertragIds = vertraegeImJahr.stream().map(vertrag -> vertrag.id).collect(Collectors.toSet());
        return MietvertragKostenartZuordnung.<MietvertragKostenartZuordnung>listAll().stream()
                .filter(zeile -> vertragIds.contains(zeile.mietvertrag.id))
                .filter(zeile -> KOSTENART_GEBAEUDEREINIGUNG.equals(zeile.kostenart.name))
                .filter(zeile -> zeile.kostenschluessel != Kostenschluessel.WOHNEINHEIT
                        && zeile.kostenschluessel != Kostenschluessel.WOHNFLAECHE)
                .map(zeile -> zeile.mietvertrag.id + " → " + zeile.kostenschluessel.schluesselwert())
                .sorted()
                .toList();
    }

    /** Nur die angegebenen Kostenschlüssel sind für die genannte Kostenart erlaubt. */
    private static List<String> umlageMitFalschemSchluessel(
            List<Mietvertrag> vertraegeImJahr, String kostenartName, Kostenschluessel... erlaubt) {
        if (vertraegeImJahr.isEmpty()) {
            return List.of();
        }
        var erlaubtSet = Set.of(erlaubt);
        var vertragIds = vertraegeImJahr.stream().map(vertrag -> vertrag.id).collect(Collectors.toSet());
        return MietvertragKostenartZuordnung.<MietvertragKostenartZuordnung>listAll().stream()
                .filter(zeile -> vertragIds.contains(zeile.mietvertrag.id))
                .filter(zeile -> kostenartName.equals(zeile.kostenart.name))
                .filter(zeile -> !erlaubtSet.contains(zeile.kostenschluessel))
                .map(zeile -> zeile.mietvertrag.id + " → " + zeile.kostenschluessel.schluesselwert())
                .sorted()
                .toList();
    }

    private static String mieterName(Mieter mieter) {
        if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
            return null;
        }
        return mieter.personen.stream()
                .map(person -> person.vorname + " " + person.nachname)
                .collect(Collectors.joining(", "));
    }

    private static Pruefpunkt punkt(String code, String bezeichnung, boolean bestanden, String hinweis) {
        return new Pruefpunkt(code, bezeichnung, bestanden, hinweis);
    }

    private record Zeitraum(LocalDate beginn, LocalDate ende) {
    }

    public record Pruefpunkt(String code, String bezeichnung, boolean bestanden, String hinweis) {
    }

    public record RelevanterMietvertrag(String mieter, String mieteinheit, LocalDate von, LocalDate bis) {
        static RelevanterMietvertrag von(Mietvertrag vertrag) {
            return new RelevanterMietvertrag(
                    mieterName(vertrag.mieter),
                    vertrag.mieteinheit.gebaeude.kuerzel + "-" + vertrag.mieteinheit.bezeichnung,
                    vertrag.vertragsbeginn,
                    vertrag.vertragsende);
        }
    }

    public record Ergebnis(
            int jahr,
            List<Pruefpunkt> punkte,
            boolean abrechnungMoeglich,
            List<RelevanterMietvertrag> mietvertraege) {
    }
}
