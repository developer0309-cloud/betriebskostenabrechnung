package de.hv.burgstrasse.betriebskostenabrechnung.bestand;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "kostenart")
public class Kostenart extends PanacheEntityBase {
    /** Eindeutiger Name, z. B. Allgemeinstrom. */
    @Id
    @Column(length = 64)
    public String name;

    @Column(length = 500, nullable = false)
    public String beschreibung;

    /** Name der Kostenart für direkte Belege, sobald sie im Katalog steht. */
    public static final String DIREKTE_KOSTEN_NAME = "Direkte Kosten";
}
