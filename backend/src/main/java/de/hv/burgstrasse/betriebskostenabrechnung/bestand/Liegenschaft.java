package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "liegenschaft")
public class Liegenschaft extends PanacheEntityBase {
    @Id
    public Long id;

    @Column(nullable = false)
    public String bezeichnung;
}
