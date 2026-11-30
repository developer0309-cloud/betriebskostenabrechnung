-- Abrechnungsjahr als Katalog (Kalenderjahr 1.1.–31.12.).
-- Angeboten: 2025 und 2026. Vorauszahlung verweist darauf statt freiem jahr.

CREATE TABLE abrechnungsjahr (
    jahr INTEGER PRIMARY KEY
);

INSERT INTO abrechnungsjahr (jahr) VALUES (2025), (2026);

ALTER TABLE betriebskostenvorauszahlung ADD COLUMN abrechnungsjahr INTEGER;

UPDATE betriebskostenvorauszahlung
SET abrechnungsjahr = jahr
WHERE jahr IN (SELECT jahr FROM abrechnungsjahr);

-- Jahre außerhalb des Katalogs entfallen (kein Angebot).
DELETE FROM betriebskostenvorauszahlung WHERE abrechnungsjahr IS NULL;

ALTER TABLE betriebskostenvorauszahlung ALTER COLUMN abrechnungsjahr SET NOT NULL;

ALTER TABLE betriebskostenvorauszahlung DROP CONSTRAINT uq_bk_vorauszahlung_mieter_jahr;
ALTER TABLE betriebskostenvorauszahlung DROP COLUMN jahr;

ALTER TABLE betriebskostenvorauszahlung
    ADD CONSTRAINT fk_bk_vorauszahlung_abrechnungsjahr
        FOREIGN KEY (abrechnungsjahr) REFERENCES abrechnungsjahr (jahr);

ALTER TABLE betriebskostenvorauszahlung
    ADD CONSTRAINT uq_bk_vorauszahlung_mieter_jahr
        UNIQUE (mieter_id, abrechnungsjahr);
