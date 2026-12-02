package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Comparator;

@Entity
@Table(name = "mietvertrag")
public class Mietvertrag extends PanacheEntityBase {
    /**
     * Sortierung der Mietvertrags-Übersicht: VH vor HH (Gebäude-ID), dann Mieteinheit-ID,
     * Vertragsbeginn und Vertrags-ID.
     */
    public static final Comparator<Mietvertrag> NACH_UEBERSICHT = Comparator
            .comparing((Mietvertrag vertrag) -> vertrag.mieteinheit.gebaeude.id)
            .thenComparing(vertrag -> vertrag.mieteinheit.id)
            .thenComparing(vertrag -> vertrag.vertragsbeginn)
            .thenComparing(vertrag -> vertrag.id);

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
