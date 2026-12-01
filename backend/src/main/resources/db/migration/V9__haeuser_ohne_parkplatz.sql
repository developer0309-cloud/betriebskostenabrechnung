-- Domänenmodell: Parkplatz entfällt; Gebäude hat Beschreibung statt Name;
-- Beleg kann optional einem Haus zugeordnet werden; Mieteinheiten auf Sollwerte.

DROP TABLE IF EXISTS parkplatz;

ALTER TABLE gebaeude RENAME COLUMN name TO beschreibung;

UPDATE gebaeude SET beschreibung = 'Vorderhaus' WHERE kuerzel = 'VH';
UPDATE gebaeude SET beschreibung = 'Hinterhaus' WHERE kuerzel = 'HH';

-- Mieteinheit-ID (Spalte bezeichnung) und Werte laut Domänenmodell absichern.
UPDATE mieteinheit SET bezeichnung = 'EG', wohnflaeche = 45.75, rauchwarnmelder = 2
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'VH') AND bezeichnung = 'EG';
UPDATE mieteinheit SET bezeichnung = '1. OG', wohnflaeche = 84.15, rauchwarnmelder = 3
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'VH') AND bezeichnung = '1. OG';
UPDATE mieteinheit SET bezeichnung = '2. OG', wohnflaeche = 84.15, rauchwarnmelder = 2
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'VH') AND bezeichnung = '2. OG';
UPDATE mieteinheit SET bezeichnung = '3. OG', wohnflaeche = 84.15, rauchwarnmelder = 3
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'VH') AND bezeichnung = '3. OG';
UPDATE mieteinheit SET bezeichnung = 'DG', wohnflaeche = 81.25, rauchwarnmelder = 3
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'VH') AND bezeichnung = 'DG';

UPDATE mieteinheit SET bezeichnung = 'Lager', wohnflaeche = 46.12, rauchwarnmelder = 0
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'HH') AND bezeichnung = 'Lager';
UPDATE mieteinheit SET bezeichnung = '1. OG', wohnflaeche = 44.39, rauchwarnmelder = 3
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'HH') AND bezeichnung = '1. OG';
UPDATE mieteinheit SET bezeichnung = '2. OG', wohnflaeche = 44.39, rauchwarnmelder = 3
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'HH') AND bezeichnung = '2. OG';
UPDATE mieteinheit SET bezeichnung = 'DG', wohnflaeche = 39.95, rauchwarnmelder = 2
    WHERE gebaeude_id = (SELECT id FROM gebaeude WHERE kuerzel = 'HH') AND bezeichnung = 'DG';

ALTER TABLE beleg ADD COLUMN gebaeude_id BIGINT NULL;
ALTER TABLE beleg ADD CONSTRAINT fk_beleg_gebaeude
    FOREIGN KEY (gebaeude_id) REFERENCES gebaeude (id);
