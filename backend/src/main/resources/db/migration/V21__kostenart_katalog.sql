-- Kostenart als Katalog (Name, Beschreibung). Beleg verweist darauf.
-- Seed: Allgemeinstrom, BetriebsstromHzHH, BetriebsstromHzVH.

CREATE TABLE kostenart (
    name VARCHAR(64) PRIMARY KEY,
    beschreibung VARCHAR(500) NOT NULL
);

INSERT INTO kostenart (name, beschreibung) VALUES
    ('Allgemeinstrom', 'Allgemeinstrom abzgl. Betriebsstromkosten Heizung VH und abzgl. Betriebsstromkosten Heizung HH'),
    ('BetriebsstromHzHH', 'Betriebsstrom Heizung HH. Ergibt sich aus 3% der Brennstoffkosten für das Hinterhaus'),
    ('BetriebsstromHzVH', 'Betriebsstrom Heizung VH. Ergibt sich aus 3% der Brennstoffkosten für das Vorderhaus');

-- Belege sind leer (V20). CHECK auf kostenart droppen, dann Spalte auf FK umstellen.
ALTER TABLE beleg DROP CONSTRAINT ck_beleg_zuordnung;
ALTER TABLE beleg DROP COLUMN kostenart;
ALTER TABLE beleg ADD COLUMN kostenart VARCHAR(64);
UPDATE beleg SET kostenart = 'Allgemeinstrom' WHERE kostenart IS NULL;
ALTER TABLE beleg ALTER COLUMN kostenart SET NOT NULL;
ALTER TABLE beleg
    ADD CONSTRAINT fk_beleg_kostenart
        FOREIGN KEY (kostenart) REFERENCES kostenart (name);
ALTER TABLE beleg ADD CONSTRAINT ck_beleg_zuordnung CHECK (
    (kennzeichen = 'direkt' AND mieter_id IS NOT NULL)
    OR (kennzeichen = 'indirekt' AND mieter_id IS NULL)
);
