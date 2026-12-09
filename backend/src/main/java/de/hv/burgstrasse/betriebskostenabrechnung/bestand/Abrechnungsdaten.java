package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
     * Merkt je aktivem Mietvertrag die Betriebskostenvorauszahlung des Mieters für das
     * Abrechnungsjahr (Domäne: je Mieter und Jahr höchstens ein Betrag). Fehlt sie, bleibt
     * {@code null}.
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
        }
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
        private final String mietvertragId;
        private final String mieter;
        private final String mieteinheit;
        private BigDecimal vorauszahlung;
        private final List<KostenartUmlage> kostenarten = new ArrayList<>();

        public Vertrag(String mietvertragId, String mieter, String mieteinheit) {
            this(mietvertragId, mieter, mieteinheit, null);
        }

        public Vertrag(String mietvertragId, String mieter, String mieteinheit, BigDecimal vorauszahlung) {
            this.mietvertragId = mietvertragId;
            this.mieter = mieter;
            this.mieteinheit = mieteinheit;
            this.vorauszahlung = vorauszahlung;
        }

        @JsonCreator
        public Vertrag(
                @JsonProperty("mietvertragId") String mietvertragId,
                @JsonProperty("mieter") String mieter,
                @JsonProperty("mieteinheit") String mieteinheit,
                @JsonProperty("vorauszahlung") BigDecimal vorauszahlung,
                @JsonProperty("kostenarten") List<KostenartUmlage> kostenarten) {
            this(mietvertragId, mieter, mieteinheit, vorauszahlung);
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

        public String getMietvertragId() {
            return mietvertragId;
        }

        public String getMieter() {
            return mieter;
        }

        public String getMieteinheit() {
            return mieteinheit;
        }

        public BigDecimal getVorauszahlung() {
            return vorauszahlung;
        }

        public List<KostenartUmlage> getKostenarten() {
            return List.copyOf(kostenarten);
        }
    }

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
