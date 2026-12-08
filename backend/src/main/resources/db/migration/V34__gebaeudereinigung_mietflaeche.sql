-- Umlage Gebäudereinigung: Kostenschlüssel auf Mietfläche umstellen.

UPDATE mietvertrag_kostenart_zuordnung
SET kostenschluessel = 'Mietfläche'
WHERE kostenart = 'Gebäudereinigung'
  AND kostenschluessel <> 'Mietfläche';
