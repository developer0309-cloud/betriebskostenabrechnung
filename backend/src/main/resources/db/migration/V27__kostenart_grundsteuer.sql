-- Katalog: Kostenart Grundsteuer.
-- Umlage: für alle Mietverträge Kostenart Grundsteuer → Kostenschlüssel Wohnfläche.

INSERT INTO kostenart (name, beschreibung) VALUES
    ('Grundsteuer', 'Grundsteuer');

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Grundsteuer', 'Wohnfläche'
FROM mietvertrag mv;
