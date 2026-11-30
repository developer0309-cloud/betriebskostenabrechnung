-- Beschreibung MietFlHH: „Mietfläche HH“ → „Mietfläche Hinterhaus“
-- (falls V16 mit dem alten Text schon gelaufen ist).

UPDATE konstante
SET beschreibung = 'Mietfläche Hinterhaus'
WHERE kuerzel = 'MietFlHH'
  AND beschreibung = 'Mietfläche HH';
