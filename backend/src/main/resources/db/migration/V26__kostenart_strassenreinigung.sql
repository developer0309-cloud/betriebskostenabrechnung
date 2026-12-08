-- Katalog: Kostenart Strassenreinigung.
-- Umlage: für alle Mietverträge Kostenart Strassenreinigung → Kostenschlüssel Wohnfläche.

INSERT INTO kostenart (name, beschreibung) VALUES
    ('Strassenreinigung', 'Strassenreinigung');

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Strassenreinigung', 'Wohnfläche'
FROM mietvertrag mv;
