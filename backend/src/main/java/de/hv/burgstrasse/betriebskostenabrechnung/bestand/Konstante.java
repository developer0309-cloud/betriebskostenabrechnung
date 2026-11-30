package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "konstante")
public class Konstante extends PanacheEntityBase {
    /** Eindeutiges Kürzel, z. B. LFl. */
    @Id
    @Column(length = 32)
    public String kuerzel;

    @Column(length = 255, nullable = false)
    public String beschreibung;

    @Column(precision = 12, scale = 2, nullable = false)
    public BigDecimal wert;
}
