-- Katalog: Kostenart Versicherungen.
-- Umlage: für alle Mietverträge Kostenart Versicherungen → Kostenschlüssel Wohnfläche.

INSERT INTO kostenart (name, beschreibung) VALUES
    ('Versicherungen', 'Gebäudeversicherung/ Glasversicherung');

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Versicherungen', 'Wohnfläche'
FROM mietvertrag mv;
