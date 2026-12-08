-- Katalog: Kostenart Müllabfuhr.
-- Umlage: für alle Mietverträge Kostenart Müllabfuhr → Kostenschlüssel Wohnfläche.

INSERT INTO kostenart (name, beschreibung) VALUES
    ('Müllabfuhr', 'Müllabfuhr/ Müllbeseitigung');

INSERT INTO mietvertrag_kostenart_zuordnung (mietvertrag_id, kostenart, kostenschluessel)
SELECT mv.id, 'Müllabfuhr', 'Wohnfläche'
FROM mietvertrag mv;
