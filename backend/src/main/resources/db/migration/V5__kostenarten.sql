UPDATE beleg SET kostenart = 'Rauchwarnmelder Wartung' WHERE kostenart = 'Wartung Rauchwarnmelder';
UPDATE beleg SET kostenart = 'Gebäudereinigung' WHERE kostenart = 'Hausreinigung';
UPDATE beleg SET kostenart = 'Straßenreinigung' WHERE kostenart = 'Strassenreinigung';
UPDATE beleg SET kostenart = 'Müllabfuhr' WHERE kostenart = 'Müllentsorgung';

UPDATE beleg
SET beschreibung = SUBSTRING(
        CASE
            WHEN beschreibung IS NULL OR TRIM(beschreibung) = '' THEN 'Bisher Gebäudeversicherung'
            ELSE beschreibung || ' (bisher Gebäudeversicherung)'
        END
        FROM 1 FOR 500),
    kostenart = 'Versicherungen'
WHERE kostenart = 'Gebäudeversicherung';

UPDATE beleg
SET beschreibung = SUBSTRING(
        CASE
            WHEN beschreibung IS NULL OR TRIM(beschreibung) = '' THEN 'Bisher Glasversicherung'
            ELSE beschreibung || ' (bisher Glasversicherung)'
        END
        FROM 1 FOR 500),
    kostenart = 'Versicherungen'
WHERE kostenart = 'Glasversicherung';

UPDATE beleg
SET beschreibung = SUBSTRING(
        CASE
            WHEN beschreibung IS NULL OR TRIM(beschreibung) = '' THEN 'Bisher Entwässerung'
            ELSE beschreibung || ' (bisher Entwässerung)'
        END
        FROM 1 FOR 500),
    kostenart = 'Niederschlagswasser'
WHERE kostenart = 'Entwässerung';

ALTER TABLE beleg DROP CONSTRAINT ck_beleg_kostenart;
ALTER TABLE beleg ADD CONSTRAINT ck_beleg_kostenart CHECK (kostenart IN (
    'Grundsteuer',
    'Allgemeinstrom',
    'Wasserkosten VH',
    'Wasserkosten HH',
    'Abwasserkosten VH',
    'Abwasserkosten HH',
    'Niederschlagswasser',
    'Müllabfuhr',
    'Straßenreinigung',
    'Versicherungen',
    'Rauchwarnmelder Wartung',
    'Gebäudereinigung',
    'Direkte Kosten'
));
