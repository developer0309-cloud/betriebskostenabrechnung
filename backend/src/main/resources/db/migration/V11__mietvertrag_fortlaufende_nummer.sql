-- Mietvertrags-Identifikation: Erstelldatum-Suffix → globale fortlaufende Nummer.
-- Form: <Gebäudekürzel>-<Mieteinheit-ID>-<Nummer>

CREATE TABLE tmp_mietvertrag_id_map (
    alt_id VARCHAR(160) PRIMARY KEY,
    neu_id VARCHAR(160) NOT NULL
);

INSERT INTO tmp_mietvertrag_id_map (alt_id, neu_id)
SELECT
    mv.id,
    g.kuerzel || '-' || me.bezeichnung || '-' || CAST(
        ROW_NUMBER() OVER (ORDER BY mv.erstellt_am ASC, mv.id ASC) AS VARCHAR
    )
FROM mietvertrag mv
INNER JOIN mieteinheit me ON me.id = mv.mieteinheit_id
INNER JOIN gebaeude g ON g.id = me.gebaeude_id;

ALTER TABLE jahresvorauszahlung DROP CONSTRAINT fk_vorauszahlung_vertrag;

UPDATE jahresvorauszahlung j
SET mietvertrag_id = (
    SELECT m.neu_id FROM tmp_mietvertrag_id_map m WHERE m.alt_id = j.mietvertrag_id
);

UPDATE mietvertrag mv
SET id = (
    SELECT m.neu_id FROM tmp_mietvertrag_id_map m WHERE m.alt_id = mv.id
);

ALTER TABLE jahresvorauszahlung ADD CONSTRAINT fk_vorauszahlung_vertrag
    FOREIGN KEY (mietvertrag_id) REFERENCES mietvertrag (id) ON DELETE CASCADE;

DROP TABLE tmp_mietvertrag_id_map;
