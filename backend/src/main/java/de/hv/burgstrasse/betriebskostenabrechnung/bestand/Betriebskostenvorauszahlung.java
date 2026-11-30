package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(
        name = "betriebskostenvorauszahlung",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_bk_vorauszahlung_mieter_jahr",
                columnNames = {"mieter_id", "abrechnungsjahr"}))
public class Betriebskostenvorauszahlung extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mieter_id", nullable = false)
    public Mieter mieter;

    @ManyToOne(optional = false)
    @JoinColumn(name = "abrechnungsjahr", nullable = false)
    public Abrechnungsjahr abrechnungsjahr;

    @Column(precision = 12, scale = 2, nullable = false)
    public BigDecimal betrag;
}
