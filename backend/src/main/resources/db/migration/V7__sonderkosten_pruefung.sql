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
    'Sonderkosten Nachablesung',
    'Sonderkosten Prüfung Eigenablesung',
    'Straßenreinigung',
    'Thura Kaltwasserabrechnung',
    'Versicherungen',
    'Warmwasser Grundkosten',
    'Warmwasser Verbrauchskosten',
    'Wasserkosten HH',
    'Wasserkosten VH'
));
