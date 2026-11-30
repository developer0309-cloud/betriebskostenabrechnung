-- Alle Kostenarten entfallen (Katalog leer). Belege brauchen eine Kostenart → Belege mitlöschen.
-- CHECK-Constraint entfernt: App prüft gegen den leeren Katalog.

DELETE FROM beleg;

ALTER TABLE beleg DROP CONSTRAINT ck_beleg_kostenart;
