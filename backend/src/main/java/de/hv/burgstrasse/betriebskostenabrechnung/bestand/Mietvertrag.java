package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "mietvertrag")
public class Mietvertrag extends PanacheEntityBase {
    @Id
    @Column(length = 160)
    public String id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mieteinheit_id")
    public Mieteinheit mieteinheit;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mieter_id")
    public Mieter mieter;

    public LocalDate vertragsbeginn;
    public LocalDate vertragsende;

    @Column(name = "erstellt_am", nullable = false)
    public LocalDate erstelltAm;
}
