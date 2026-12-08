-- Umlage Gebäudereinigung: Kostenschlüssel von Wohnfläche auf Wohneinheit umstellen.

UPDATE mietvertrag_kostenart_zuordnung
SET kostenschluessel = 'Wohneinheit'
WHERE kostenart = 'Gebäudereinigung'
  AND kostenschluessel = 'Wohnfläche';
