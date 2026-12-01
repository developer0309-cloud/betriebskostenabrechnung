-- Katalog Konstante: Kürzel, Beschreibung, Wert.
-- LFl = Liegenschaftsfläche = Summe der Wohnflächen aller Mieteinheiten.

CREATE TABLE konstante (
    kuerzel VARCHAR(32) PRIMARY KEY,
    beschreibung VARCHAR(255) NOT NULL,
    wert DECIMAL(12, 2) NOT NULL
);

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'LFl', 'Liegenschaftsfläche', COALESCE(SUM(wohnflaeche), 0)
FROM mieteinheit;
