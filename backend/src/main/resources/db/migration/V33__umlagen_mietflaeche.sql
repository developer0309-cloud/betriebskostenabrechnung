-- Umlagen Grundsteuer, Müllabfuhr, Niederschlagswasser, Strassenreinigung und
-- Versicherungen: Kostenschlüssel auf Mietfläche umstellen (sofern vorhanden).

UPDATE mietvertrag_kostenart_zuordnung
SET kostenschluessel = 'Mietfläche'
WHERE kostenart IN (
        'Grundsteuer',
        'Müllabfuhr',
        'Niederschlagswasser',
        'Strassenreinigung',
        'Versicherungen'
    )
  AND kostenschluessel <> 'Mietfläche';
