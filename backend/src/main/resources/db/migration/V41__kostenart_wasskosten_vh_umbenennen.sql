-- Umbenennung: Wasskosten VH → Wasserkosten VH (PK-sicher inkl. FK-Referenzen).

INSERT INTO kostenart (name, beschreibung)
SELECT 'Wasserkosten VH', beschreibung
FROM kostenart
WHERE name = 'Wasskosten VH';

UPDATE beleg
SET kostenart = 'Wasserkosten VH'
WHERE kostenart = 'Wasskosten VH';

UPDATE mietvertrag_kostenart_zuordnung
SET kostenart = 'Wasserkosten VH'
WHERE kostenart = 'Wasskosten VH';

DELETE FROM kostenart
WHERE name = 'Wasskosten VH';
