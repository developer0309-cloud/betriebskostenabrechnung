-- Konstanten RWMHH / RWMVH: Summe Anzahl Rauchwarnmelder je Haus.

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'RWMHH', 'Rauchwarnmelder Hinterhaus', COALESCE(SUM(m.rauchwarnmelder), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'HH';

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'RWMVH', 'Rauchwarnmelder Vorderhaus', COALESCE(SUM(m.rauchwarnmelder), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'VH';
