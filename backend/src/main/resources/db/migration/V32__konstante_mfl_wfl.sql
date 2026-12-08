-- Konstante MFl: Mietfläche = Summe der Wohnflächen aller Mieteinheiten (inkl. Lager).
-- Konstante WFl: Wohnfläche = Summe der Wohnflächen aller Mieteinheiten ohne Lager.

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'MFl', 'Mietfläche', COALESCE(SUM(wohnflaeche), 0)
FROM mieteinheit;

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'WFl', 'Wohnfläche', COALESCE(SUM(wohnflaeche), 0)
FROM mieteinheit
WHERE bezeichnung <> 'Lager';
