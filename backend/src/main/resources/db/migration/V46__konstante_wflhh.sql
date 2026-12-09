-- Konstante WFlHH: Wohnfläche Hinterhaus = Summe Wohnflächen aller Mieteinheiten im Hinterhaus ohne Lager.

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'WFlHH', 'Wohnfläche Hinterhaus', COALESCE(SUM(m.wohnflaeche), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'HH'
  AND m.bezeichnung <> 'Lager';
