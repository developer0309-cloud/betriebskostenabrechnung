-- Konstante WFlVH: Wohnfläche Vorderhaus = Summe Wohnflächen aller Mieteinheiten im Vorderhaus.

INSERT INTO konstante (kuerzel, beschreibung, wert)
SELECT 'WFlVH', 'Wohnfläche Vorderhaus', COALESCE(SUM(m.wohnflaeche), 0)
FROM mieteinheit m
JOIN gebaeude g ON g.id = m.gebaeude_id
WHERE g.kuerzel = 'VH';
