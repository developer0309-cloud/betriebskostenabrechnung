package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "mietvertrag_kostenart_zuordnung",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_mv_ka_zuordnung_vertrag_kostenart",
                columnNames = {"mietvertrag_id", "kostenart"}))
public class MietvertragKostenartZuordnung extends PanacheEntityBase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "mietvertrag_id", nullable = false)
    public Mietvertrag mietvertrag;

    @ManyToOne(optional = false)
    @JoinColumn(name = "kostenart", nullable = false)
    public Kostenart kostenart;

    @Convert(converter = KostenschluesselConverter.class)
    @Column(name = "kostenschluessel", nullable = false, length = 64)
    public Kostenschluessel kostenschluessel;
}
