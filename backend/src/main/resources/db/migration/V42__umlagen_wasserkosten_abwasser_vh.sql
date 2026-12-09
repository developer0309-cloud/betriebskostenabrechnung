-- Umlagen für alle Mietverträge der Mieteinheiten im Vorderhaus (VH):
-- Wasserkosten VH → Wohnfläche, Abwasserkosten VH → Wohnfläche.
-- Idempotent: überspringt Verträge, die die Zuordnung bereits haben.

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Wasserkosten VH', 'Wohnfläche'
FROM mietvertrag mv
JOIN mieteinheit me ON me.id = mv.mieteinheit_id
JOIN gebaeude g ON g.id = me.gebaeude_id
WHERE g.kuerzel = 'VH'
  AND NOT EXISTS (
        SELECT 1
        FROM mietvertrag_kostenart_zuordnung z
        WHERE z.mietvertrag_id = mv.id
          AND z.kostenart = 'Wasserkosten VH'
    );

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Abwasserkosten VH', 'Wohnfläche'
FROM mietvertrag mv
JOIN mieteinheit me ON me.id = mv.mieteinheit_id
JOIN gebaeude g ON g.id = me.gebaeude_id
WHERE g.kuerzel = 'VH'
  AND NOT EXISTS (
        SELECT 1
        FROM mietvertrag_kostenart_zuordnung z
        WHERE z.mietvertrag_id = mv.id
          AND z.kostenart = 'Abwasserkosten VH'
    );
