-- Katalog Konstante: nur LFl behalten.
-- Entfernt MietFlHH, MietFlVH, RWMHH, RWMVH, WohnFlHH, WohnFlVH.
-- Entfernt ggf. verbliebene Umlagen mit Kostenschlüssel RWMHH / RWMVH.

DELETE FROM konstante
WHERE kuerzel IN (
    'MietFlHH',
    'MietFlVH',
    'RWMHH',
    'RWMVH',
    'WohnFlHH',
    'WohnFlVH'
);

DELETE FROM mietvertrag_kostenart_zuordnung
WHERE kostenschluessel IN ('RWMHH', 'RWMVH');
