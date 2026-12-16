-- Optionale Anrede an natürlicher Person: Herr oder Frau (sonst leer).
ALTER TABLE natuerliche_person ADD COLUMN anrede VARCHAR(10) NULL;

ALTER TABLE natuerliche_person
    ADD CONSTRAINT chk_natuerliche_person_anrede
    CHECK (anrede IS NULL OR anrede IN ('Herr', 'Frau'));
