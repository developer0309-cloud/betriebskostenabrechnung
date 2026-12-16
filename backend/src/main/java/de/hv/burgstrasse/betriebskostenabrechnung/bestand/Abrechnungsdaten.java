package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transient gesammelte Abrechnungsergebnis-Daten (Umlagen/Anteile je Mietvertrag und Kostenart).
 * JSON-serialisierbar; nicht persistiert.
 */
public final class Abrechnungsdaten {
    private final int abrechnungsjahr;
    private final Zeitraum zeitraum;
    private final int jahresdauer;
    private final Map<String, BigDecimal> umlagenNachKostenart = new LinkedHashMap<>();
    private final Map<String, BigDecimal> umgelegtNachKostenart = new LinkedHashMap<>();
    private final List<Vertrag> vertraege = new ArrayList<>();

    @JsonIgnore
    private final Map<String, Vertrag> vertragIndex = new LinkedHashMap<>();

    public Abrechnungsdaten(int abrechnungsjahr) {
        Abrechnungsjahrzeitraum jahrZeitraum = Abrechnungsjahrzeitraum.aus(abrechnungsjahr);
        this.abrechnungsjahr = abrechnungsjahr;
        this.zeitraum = new Zeitraum(jahrZeitraum.von(), jahrZeitraum.bis());
        this.jahresdauer = jahrZeitraum.dauer().tage();
    }

    @JsonCreator
    public Abrechnungsdaten(
            @JsonProperty("abrechnungsjahr") int abrechnungsjahr,
            @JsonProperty("zeitraum") Zeitraum zeitraum,
            @JsonProperty("jahresdauer") int jahresdauer,
            @JsonProperty("umlagenNachKostenart") Map<String, BigDecimal> umlagenNachKostenart,
            @JsonProperty("umgelegtNachKostenart") Map<String, BigDecimal> umgelegtNachKostenart,
            @JsonProperty("vertraege") List<Vertrag> vertraege) {
        this.abrechnungsjahr = abrechnungsjahr;
        this.zeitraum = zeitraum;
        this.jahresdauer = jahresdauer;
        if (umlagenNachKostenart != null) {
            this.umlagenNachKostenart.putAll(umlagenNachKostenart);
        }
        if (umgelegtNachKostenart != null) {
            this.umgelegtNachKostenart.putAll(umgelegtNachKostenart);
        }
        if (vertraege != null) {
            for (Vertrag vertrag : vertraege) {
                this.vertraege.add(vertrag);
                this.vertragIndex.put(vertrag.getMietvertragId(), vertrag);
            }
        }
    }

    /**
     * Erfasst die Umlage einer Kostenart für einen Mietvertrag inkl. aller Zwischenwerte der
     * Berechnung.
     */
    public void erfasse(
            String kostenart,
            String mietvertragId,
            String mieter,
            String mieteinheit,
            String umlageschluessel,
            BigDecimal individuelleBezugsgröße,
            int abrechnungsdauer,
            BigDecimal gesamtbezugsgröße,
            int abrechnungsjahrdauer,
            BigDecimal belegbetrag,
            BigDecimal vorlaeufigerKostenanteil,
            BigDecimal vorlaeufigeGesamtsumme,
            BigDecimal korrekturfaktor,
            BigDecimal finalerKostenanteil) {
        umlagenNachKostenart.put(kostenart, belegbetrag);
        umgelegtNachKostenart.merge(kostenart, finalerKostenanteil, BigDecimal::add);

        Vertrag vertrag = vertragOderNeu(mietvertragId, mieter, mieteinheit);
        vertrag.addKostenart(new KostenartUmlage(
                kostenart,
                umlageschluessel,
                individuelleBezugsgröße,
                abrechnungsdauer,
                gesamtbezugsgröße,
                abrechnungsjahrdauer,
                belegbetrag,
                vorlaeufigerKostenanteil,
                vorlaeufigeGesamtsumme,
                korrekturfaktor,
                finalerKostenanteil));
    }

    /**
     * Setzt die erfasste Belegsumme einer Kostenart auf den umgelegten Betrag.
     * Fachlich: ein verbleibender Rest läuft über Direkte Kosten und zählt nicht als
     * Kostenarten-Rest (damit Betriebskosten/Umgelegt und die Prüf-Kacheln konsistent bleiben).
     */
    public void setzeBelegsummeAufUmgelegtenBetrag(String kostenart, BigDecimal umgelegterBetrag) {
        umlagenNachKostenart.put(
                kostenart, umgelegterBetrag == null ? BigDecimal.ZERO : umgelegterBetrag);
    }

    /**
     * Merkt je aktivem Mietvertrag die Betriebskostenvorauszahlung des Mieters für das
     * Abrechnungsjahr (Domäne: je Mieter und Jahr höchstens ein Betrag). Fehlt sie, bleibt
     * {@code null}. Ergänzt Von/Bis/Wohnfläche und sortiert wie Bestand → Verträge
     * ({@link Mietvertrag#NACH_UEBERSICHT}).
     */
    public void erfasseVorauszahlungen(List<Mietvertrag> aktive) {
        if (aktive == null || aktive.isEmpty()) {
            return;
        }
        Abrechnungsjahr jahr = Abrechnungsjahr.findById(abrechnungsjahr);
        for (Mietvertrag mietvertrag : aktive) {
            if (mietvertrag == null || mietvertrag.id == null) {
                continue;
            }
            Vertrag vertrag = vertragOderNeu(
                    mietvertrag.id, mieterLabel(mietvertrag.mieter), mieteinheitLabel(mietvertrag));
            vertrag.setVorauszahlung(vorauszahlungBetrag(mietvertrag.mieter, jahr));
            vertrag.setMieterKuerzel(mieterKuerzel(mietvertrag.mieter));
            vertrag.uebernehmeStammdaten(mietvertrag);
        }
        vertraege.sort(Vertrag.NACH_UEBERSICHT);
    }

    private Vertrag vertragOderNeu(String mietvertragId, String mieter, String mieteinheit) {
        Vertrag vertrag = vertragIndex.get(mietvertragId);
        if (vertrag == null) {
            vertrag = new Vertrag(mietvertragId, mieter, mieteinheit);
            vertragIndex.put(mietvertragId, vertrag);
            vertraege.add(vertrag);
        }
        return vertrag;
    }

    /** Verträge in Übersichtssortierung (VH vor HH, Mieteinheit, Beginn, ID). */
    @JsonIgnore
    public List<Vertrag> getVertraegeNachUebersicht() {
        return vertraege.stream().sorted(Vertrag.NACH_UEBERSICHT).toList();
    }

    /** Betriebskostenvorauszahlung des Mieters für das Abrechnungsjahr, sonst {@code null}. */
    static BigDecimal vorauszahlungBetrag(Mieter mieter, Abrechnungsjahr jahr) {
        if (mieter == null || jahr == null) {
            return null;
        }
        Betriebskostenvorauszahlung zeile = Betriebskostenvorauszahlung.find(
                        "mieter = ?1 and abrechnungsjahr = ?2", mieter, jahr)
                .firstResult();
        return zeile != null ? zeile.betrag : null;
    }

    /** Anzeige-Label einer Mieteinheit, z. B. {@code HH · 1. OG}. */
    public static String mieteinheitLabel(Mietvertrag vertrag) {
        if (vertrag == null || vertrag.mieteinheit == null) {
            return null;
        }
        Mieteinheit einheit = vertrag.mieteinheit;
        String kuerzel = einheit.gebaeude != null ? einheit.gebaeude.kuerzel : null;
        if (kuerzel == null || kuerzel.isBlank()) {
            return einheit.bezeichnung;
        }
        return kuerzel + " · " + einheit.bezeichnung;
    }

    static String mieterLabel(Mieter mieter) {
        if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
            return null;
        }
        String name = mieter.personen.stream()
                .map(person -> (person.vorname + " " + person.nachname).trim())
                .filter(teil -> !teil.isBlank())
                .reduce((links, rechts) -> links + ", " + rechts)
                .orElse("");
        return name.isBlank() ? null : name;
    }

    /**
     * Mieterkürzel: je Person erster Buchstabe Vorname + erster und letzter Buchstabe Nachname
     * (UPPERCASE); mehrere Personen komma-separiert.
     */
    static String mieterKuerzel(Mieter mieter) {
        if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
            return null;
        }
        String kuerzel = mieter.personen.stream()
                .map(person -> personKuerzel(person.vorname, person.nachname))
                .filter(teil -> !teil.isBlank())
                .reduce((links, rechts) -> links + ", " + rechts)
                .orElse("");
        return kuerzel.isBlank() ? null : kuerzel;
    }

    /** Ein Personen-Kürzel, z. B. Anna Beste → {@code ABE}. */
    static String personKuerzel(String vorname, String nachname) {
        String v = vorname == null ? "" : vorname.trim();
        String n = nachname == null ? "" : nachname.trim();
        StringBuilder builder = new StringBuilder(3);
        if (!v.isEmpty()) {
            builder.append(Character.toUpperCase(v.charAt(0)));
        }
        if (!n.isEmpty()) {
            builder.append(Character.toUpperCase(n.charAt(0)));
            builder.append(Character.toUpperCase(n.charAt(n.length() - 1)));
        }
        return builder.toString();
    }

    public int getAbrechnungsjahr() {
        return abrechnungsjahr;
    }

    public Zeitraum getZeitraum() {
        return zeitraum;
    }

    public int getJahresdauer() {
        return jahresdauer;
    }

    public Map<String, BigDecimal> getUmlagenNachKostenart() {
        return Map.copyOf(umlagenNachKostenart);
    }

    public Map<String, BigDecimal> getUmgelegtNachKostenart() {
        return Map.copyOf(umgelegtNachKostenart);
    }

    public List<Vertrag> getVertraege() {
        return List.copyOf(vertraege);
    }

    public record Zeitraum(LocalDate von, LocalDate bis) {}

    public static final class Vertrag {
        /**
         * Entsprechung zu {@link Mietvertrag#NACH_UEBERSICHT}: Gebäude-ID, Mieteinheit-ID,
         * Vertragsbeginn, Vertrags-ID.
         */
        public static final Comparator<Vertrag> NACH_UEBERSICHT = Comparator
                .comparing(Vertrag::getGebaeudeId, Comparator.nullsLast(Long::compareTo))
                .thenComparing(Vertrag::getMieteinheitId, Comparator.nullsLast(Long::compareTo))
                .thenComparing(Vertrag::getVon, Comparator.nullsLast(LocalDate::compareTo))
                .thenComparing(Vertrag::getMietvertragId, Comparator.nullsLast(String::compareTo));

        private final String mietvertragId;
        private final String mieter;
        private final String mieteinheit;
        private LocalDate von;
        private LocalDate bis;
        private BigDecimal wohnflaeche;
        private Long gebaeudeId;
        private Long mieteinheitId;
        /** Fachliche Einheiten-ID wie in der UI-Spalte „ID“ ({@link Mieteinheit#bezeichnung}). */
        private String mieteinheitBezeichnung;
        /** Gebäudebeschreibung, z. B. Vorderhaus / Hinterhaus ({@link Gebaeude#beschreibung}). */
        private String gebaeudeBeschreibung;
        private String mieterKuerzel;
        /**
         * Natürliche Personen des Mieters für Briefanrede (Anrede + Nachname); gesetzt aus
         * {@link Mietvertrag#mieter}.
         */
        private final List<Briefperson> briefpersonen = new ArrayList<>();
        private BigDecimal vorauszahlung;
        private final List<KostenartUmlage> kostenarten = new ArrayList<>();

        public Vertrag(String mietvertragId, String mieter, String mieteinheit) {
            this(mietvertragId, mieter, mieteinheit, null, null, null, null, null, null, null, null);
        }

        public Vertrag(String mietvertragId, String mieter, String mieteinheit, BigDecimal vorauszahlung) {
            this(mietvertragId, mieter, mieteinheit, null, null, null, null, null, null, null, vorauszahlung);
        }

        public Vertrag(
                String mietvertragId,
                String mieter,
                String mieteinheit,
                LocalDate von,
                LocalDate bis,
                BigDecimal wohnflaeche,
                Long gebaeudeId,
                Long mieteinheitId,
                BigDecimal vorauszahlung) {
            this(
                    mietvertragId,
                    mieter,
                    mieteinheit,
                    von,
                    bis,
                    wohnflaeche,
                    gebaeudeId,
                    mieteinheitId,
                    null,
                    null,
                    vorauszahlung);
        }

        public Vertrag(
                String mietvertragId,
                String mieter,
                String mieteinheit,
                LocalDate von,
                LocalDate bis,
                BigDecimal wohnflaeche,
                Long gebaeudeId,
                Long mieteinheitId,
                String mieteinheitBezeichnung,
                String mieterKuerzel,
                BigDecimal vorauszahlung) {
            this.mietvertragId = mietvertragId;
            this.mieter = mieter;
            this.mieteinheit = mieteinheit;
            this.von = von;
            this.bis = bis;
            this.wohnflaeche = wohnflaeche;
            this.gebaeudeId = gebaeudeId;
            this.mieteinheitId = mieteinheitId;
            this.mieteinheitBezeichnung = mieteinheitBezeichnung;
            this.mieterKuerzel = mieterKuerzel;
            this.vorauszahlung = vorauszahlung;
        }

        @JsonCreator
        public Vertrag(
                @JsonProperty("mietvertragId") String mietvertragId,
                @JsonProperty("mieter") String mieter,
                @JsonProperty("mieteinheit") String mieteinheit,
                @JsonProperty("von") LocalDate von,
                @JsonProperty("bis") LocalDate bis,
                @JsonProperty("wohnflaeche") BigDecimal wohnflaeche,
                @JsonProperty("gebaeudeId") Long gebaeudeId,
                @JsonProperty("mieteinheitId") Long mieteinheitId,
                @JsonProperty("mieteinheitBezeichnung") String mieteinheitBezeichnung,
                @JsonProperty("mieterKuerzel") String mieterKuerzel,
                @JsonProperty("vorauszahlung") BigDecimal vorauszahlung,
                @JsonProperty("kostenarten") List<KostenartUmlage> kostenarten) {
            this(
                    mietvertragId,
                    mieter,
                    mieteinheit,
                    von,
                    bis,
                    wohnflaeche,
                    gebaeudeId,
                    mieteinheitId,
                    mieteinheitBezeichnung,
                    mieterKuerzel,
                    vorauszahlung);
            if (kostenarten != null) {
                this.kostenarten.addAll(kostenarten);
            }
        }

        void addKostenart(KostenartUmlage umlage) {
            kostenarten.add(umlage);
        }

        void setVorauszahlung(BigDecimal vorauszahlung) {
            this.vorauszahlung = vorauszahlung;
        }

        void setMieterKuerzel(String mieterKuerzel) {
            this.mieterKuerzel = mieterKuerzel;
        }

        void uebernehmeStammdaten(Mietvertrag mietvertrag) {
            if (mietvertrag == null) {
                return;
            }
            this.von = mietvertrag.vertragsbeginn;
            this.bis = mietvertrag.vertragsende;
            if (mietvertrag.mieteinheit != null) {
                this.wohnflaeche = mietvertrag.mieteinheit.wohnflaeche;
                this.mieteinheitId = mietvertrag.mieteinheit.id;
                this.mieteinheitBezeichnung = mietvertrag.mieteinheit.bezeichnung;
                if (mietvertrag.mieteinheit.gebaeude != null) {
                    this.gebaeudeId = mietvertrag.mieteinheit.gebaeude.id;
                    this.gebaeudeBeschreibung = mietvertrag.mieteinheit.gebaeude.beschreibung;
                }
            }
            if (this.mieterKuerzel == null || this.mieterKuerzel.isBlank()) {
                this.mieterKuerzel = mieterKuerzel(mietvertrag.mieter);
            }
            this.briefpersonen.clear();
            this.briefpersonen.addAll(briefpersonenAus(mietvertrag.mieter));
        }

        /** Personen für die Briefanrede aus dem Mieter (ohne Sortierung). */
        static List<Briefperson> briefpersonenAus(Mieter mieter) {
            if (mieter == null || mieter.personen == null || mieter.personen.isEmpty()) {
                return List.of();
            }
            List<Briefperson> liste = new ArrayList<>();
            for (NatuerlichePerson person : mieter.personen) {
                if (person == null) {
                    continue;
                }
                String nachname = person.nachname == null ? "" : person.nachname.trim();
                if (nachname.isBlank()) {
                    continue;
                }
                liste.add(new Briefperson(person.anrede, nachname));
            }
            return liste;
        }

        /**
         * Spaltenüberschrift Kostenverteilung: fachliche Einheiten-ID ({@code bezeichnung} wie
         * UI-Spalte „ID“) + Mieterkürzel, z. B. {@code 1. OG ABE}.
         */
        @JsonIgnore
        public String kostenverteilungSpaltenkopf() {
            String id = mieteinheitBezeichnung == null || mieteinheitBezeichnung.isBlank()
                    ? "-"
                    : mieteinheitBezeichnung;
            String kuerzel = mieterKuerzel == null || mieterKuerzel.isBlank() ? "-" : mieterKuerzel;
            return id + " " + kuerzel;
        }

        /** Summe aller finalen Kostenanteile dieses Mietverhältnisses. */
        public BigDecimal summeFinalerKostenanteile() {
            return kostenarten.stream()
                    .map(KostenartUmlage::finalerKostenanteil)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        /** {@code Kostenanteil − Vorauszahlung} (fehlende Vorauszahlung = 0). */
        public BigDecimal saldo() {
            BigDecimal vz = vorauszahlung == null ? BigDecimal.ZERO : vorauszahlung;
            return summeFinalerKostenanteile().subtract(vz);
        }

        /**
         * Saldo &gt; 0 → Nachzahlung, Saldo &lt; 0 → Gutschrift, Saldo = 0 → leer.
         */
        public String ergebnis() {
            int cmp = saldo().compareTo(BigDecimal.ZERO);
            if (cmp > 0) {
                return "Nachzahlung";
            }
            if (cmp < 0) {
                return "Gutschrift";
            }
            return "";
        }

        public String getMietvertragId() {
            return mietvertragId;
        }

        public String getMieter() {
            return mieter;
        }

        public String getMieteinheit() {
            return mieteinheit;
        }

        public LocalDate getVon() {
            return von;
        }

        public LocalDate getBis() {
            return bis;
        }

        public BigDecimal getWohnflaeche() {
            return wohnflaeche;
        }

        public Long getGebaeudeId() {
            return gebaeudeId;
        }

        public Long getMieteinheitId() {
            return mieteinheitId;
        }

        public String getMieteinheitBezeichnung() {
            return mieteinheitBezeichnung;
        }

        public String getGebaeudeBeschreibung() {
            return gebaeudeBeschreibung;
        }

        public String getMieterKuerzel() {
            return mieterKuerzel;
        }

        /** Personen für die Anschreiben-Anrede (Kopie). */
        @JsonIgnore
        public List<Briefperson> getBriefpersonen() {
            return List.copyOf(briefpersonen);
        }

        public BigDecimal getVorauszahlung() {
            return vorauszahlung;
        }

        public List<KostenartUmlage> getKostenarten() {
            return List.copyOf(kostenarten);
        }
    }

    /**
     * Natürliche Person für die Briefanrede: optionale {@link Anrede} und Nachname.
     */
    public record Briefperson(Anrede anrede, String nachname) {}

    public record KostenartUmlage(
            String kostenart,
            String umlageschluessel,
            BigDecimal individuelleBezugsgröße,
            int abrechnungsdauer,
            BigDecimal gesamtbezugsgröße,
            int abrechnungsjahrdauer,
            BigDecimal belegbetrag,
            BigDecimal vorlaeufigerKostenanteil,
            BigDecimal vorlaeufigeGesamtsumme,
            BigDecimal korrekturfaktor,
            BigDecimal finalerKostenanteil) {}
}
