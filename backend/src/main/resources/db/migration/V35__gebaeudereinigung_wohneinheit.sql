-- Umlage Gebäudereinigung: Kostenschlüssel wieder auf Wohneinheit
-- (Prüfung erlaubt Wohneinheit oder Wohnfläche).

UPDATE mietvertrag_kostenart_zuordnung
SET kostenschluessel = 'Wohneinheit'
WHERE kostenart = 'Gebäudereinigung'
  AND kostenschluessel <> 'Wohneinheit';
