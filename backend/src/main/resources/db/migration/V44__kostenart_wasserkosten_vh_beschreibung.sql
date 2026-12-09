-- Beschreibung Kostenart Wasserkosten VH aktualisieren.

UPDATE kostenart
SET beschreibung = 'Frischwasser VH/ Verbrauchsmenge ergibt sich aus dem Gesamtverbrauch abzgl. der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus. Bilde den Quotient aus Verbrauchsmenge und Gesamtmenge und multipliziere mit den Gesamtkosten'
WHERE name = 'Wasserkosten VH'
  AND beschreibung <> 'Frischwasser VH/ Verbrauchsmenge ergibt sich aus dem Gesamtverbrauch abzgl. der Summe einzelner Verbräuche (Verbrauch Warm- und Kaltwasser) im Hinterhaus. Bilde den Quotient aus Verbrauchsmenge und Gesamtmenge und multipliziere mit den Gesamtkosten';
