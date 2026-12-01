package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "abrechnungsjahr")
public class Abrechnungsjahr extends PanacheEntityBase {
    /** Identität und Kalenderjahr, z. B. 2025. */
    @Id
    public Integer jahr;

    public LocalDate von() {
        return LocalDate.of(jahr, 1, 1);
    }

    public LocalDate bis() {
        return LocalDate.of(jahr, 12, 31);
    }
}
