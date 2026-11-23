UPDATE beleg
SET beschreibung = SUBSTRING(
        CASE
            WHEN beschreibung IS NULL OR TRIM(beschreibung) = '' THEN 'Bisher Sonderkosten Nachablesung'
            ELSE beschreibung || ' (bisher Sonderkosten Nachablesung)'
        END
        FROM 1 FOR 500),
    kostenart = 'Miete Kaltwasserzähler'
WHERE kostenart = 'Sonderkosten Nachablesung';

UPDATE beleg
SET beschreibung = SUBSTRING(
        CASE
            WHEN beschreibung IS NULL OR TRIM(beschreibung) = '' THEN 'Bisher Sonderkosten Prüfung Eigenablesung'
            ELSE beschreibung || ' (bisher Sonderkosten Prüfung Eigenablesung)'
        END
        FROM 1 FOR 500),
    kostenart = 'Miete Kaltwasserzähler'
WHERE kostenart = 'Sonderkosten Prüfung Eigenablesung';

ALTER TABLE beleg DROP CONSTRAINT ck_beleg_kostenart;
ALTER TABLE beleg ADD CONSTRAINT ck_beleg_kostenart CHECK (kostenart IN (
    'Abwasserkosten HH',
    'Abwasserkosten VH',
    'Allgemeinstrom',
    'Direkte Kosten',
    'Gebäudereinigung',
    'Grundsteuer',
    'Heizung Grundkosten',
    'Heizung Verbrauchskosten',
    'Miete Kaltwasserzähler',
    'Müllabfuhr',
    'Niederschlagswasser',
    'Rauchwarnmelder Wartung',
    'Straßenreinigung',
    'Thura Kaltwasserabrechnung',
    'Versicherungen',
    'Warmwasser Grundkosten',
    'Warmwasser Verbrauchskosten',
    'Wasserkosten HH',
    'Wasserkosten VH'
));
