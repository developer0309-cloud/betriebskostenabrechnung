-- Beschreibung Kostenart Wasserkosten VH aktualisieren.

UPDATE kostenart
SET beschreibung = 'Frischwasser/ Ergibt sich aus Gesamtverbrauch abzgl. der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus'
WHERE name = 'Wasserkosten VH'
  AND beschreibung <> 'Frischwasser/ Ergibt sich aus Gesamtverbrauch abzgl. der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus';
