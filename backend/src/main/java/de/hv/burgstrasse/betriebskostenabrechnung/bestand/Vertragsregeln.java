package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

public final class Vertragsregeln {
    private Vertragsregeln() {
    }

    public static String identifikation(String gebaeudekuerzel, String mieteinheit, long nummer) {
        if (nummer < 1) {
            throw new IllegalArgumentException("Die fortlaufende Nummer muss mindestens 1 sein.");
        }
        return gebaeudekuerzel + "-" + mieteinheit + "-" + nummer;
    }

    public static Optional<Long> nummerAus(String identifikation) {
        if (identifikation == null || identifikation.matches(".*-\\d{4}-\\d{2}-\\d{2}$")) {
            return Optional.empty();
        }
        int trenner = identifikation.lastIndexOf('-');
        if (trenner < 0 || trenner == identifikation.length() - 1) {
            return Optional.empty();
        }
        String suffix = identifikation.substring(trenner + 1);
        try {
            long nummer = Long.parseLong(suffix);
            return nummer < 1 ? Optional.empty() : Optional.of(nummer);
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    public static long naechsteNummer(Collection<String> bestehendeIdentifikationen) {
        long maximum = 0;
        for (String identifikation : bestehendeIdentifikationen) {
            Optional<Long> nummer = nummerAus(identifikation);
            if (nummer.isPresent() && nummer.get() > maximum) {
                maximum = nummer.get();
            }
        }
        return maximum + 1;
    }

    public static boolean ueberschneidet(LocalDate beginn, LocalDate ende, LocalDate andererBeginn, LocalDate anderesEnde) {
        return !beginn.isAfter(anderesEnde) && !andererBeginn.isAfter(ende);
    }

    public static boolean jahrSchneidetVertragszeit(int jahr, LocalDate beginn, LocalDate ende) {
        if (jahr < 1 || jahr > 9999) {
            return false;
        }
        return ueberschneidet(LocalDate.of(jahr, 1, 1), LocalDate.of(jahr, 12, 31), beginn, ende);
    }
}
