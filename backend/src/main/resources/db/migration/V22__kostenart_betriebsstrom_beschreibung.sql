-- Beschreibungen BetriebsstromHzHH / BetriebsstromHzVH (falls V21 mit altem Text schon lief).

UPDATE kostenart
SET beschreibung = 'Betriebsstrom Heizung HH. Ergibt sich aus 3% der Brennstoffkosten für das Hinterhaus'
WHERE name = 'BetriebsstromHzHH';

UPDATE kostenart
SET beschreibung = 'Betriebsstrom Heizung VH. Ergibt sich aus 3% der Brennstoffkosten für das Vorderhaus'
WHERE name = 'BetriebsstromHzVH';
