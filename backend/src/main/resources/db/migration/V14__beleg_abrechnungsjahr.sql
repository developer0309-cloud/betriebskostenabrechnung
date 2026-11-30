-- Beleg: Valutadatum entfällt; obligates Abrechnungsjahr aus dem Katalog.
-- Jahr wird aus dem bisherigen Valutadatum abgeleitet (YEAR).
-- Belege mit Jahr außerhalb 2025/2026 werden gelöscht.

ALTER TABLE beleg ADD COLUMN abrechnungsjahr INTEGER;

UPDATE beleg
SET abrechnungsjahr = YEAR(valutadatum)
WHERE YEAR(valutadatum) IN (SELECT jahr FROM abrechnungsjahr);

DELETE FROM beleg WHERE abrechnungsjahr IS NULL;

ALTER TABLE beleg ALTER COLUMN abrechnungsjahr SET NOT NULL;

ALTER TABLE beleg DROP COLUMN valutadatum;

ALTER TABLE beleg
    ADD CONSTRAINT fk_beleg_abrechnungsjahr
        FOREIGN KEY (abrechnungsjahr) REFERENCES abrechnungsjahr (jahr);
