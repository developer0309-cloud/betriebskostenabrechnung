-- Konstanten je Haus: MietFlHH, MietFlVH, WohnFlHH (HH ohne Lager).

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'MietFlHH', 'Mietfläche Hinterhaus', COALESCE(SUM(m.wohnflaeche), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'HH';

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'MietFlVH', 'Mietfläche Vorderhaus', COALESCE(SUM(m.wohnflaeche), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'VH';

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'WohnFlHH', 'Wohnfläche Hinterhaus', COALESCE(SUM(m.wohnflaeche), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'HH'
  AND m.bezeichnung <> 'Lager';
