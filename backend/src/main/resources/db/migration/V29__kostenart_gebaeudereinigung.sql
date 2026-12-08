-- Katalog: Kostenart Gebäudereinigung.
-- Umlage: für alle Mietverträge Kostenart Gebäudereinigung → Kostenschlüssel Wohnfläche.

INSERT INTO kostenart (name, beschreibung) VALUES
    ('Gebäudereinigung', 'Gebäudereinigung');

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Gebäudereinigung', 'Wohnfläche'
FROM mietvertrag mv;
