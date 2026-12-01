-- Bestehende Belege: Kostenarten, die auf „ HH“ bzw. „ VH“ enden,
-- dem jeweiligen Haus zuordnen.

UPDATE beleg
SET gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'HH')
WHERE kostenart LIKE '% HH'
  AND (gebaeude_id IS NULL OR gebaeude_id <> (SELECT id FROM gebaeude WHERE kuerzel = 'HH'));

UPDATE beleg
SET gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'VH')
WHERE kostenart LIKE '% VH'
  AND (gebaeude_id IS NULL OR gebaeude_id <> (SELECT id FROM gebaeude WHERE kuerzel = 'VH'));
