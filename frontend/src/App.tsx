import { FormEvent, useEffect, useState } from "react";
import { Button } from "primereact/button";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputText } from "primereact/inputtext";
import { MenuItem } from "primereact/menuitem";
import { Menubar } from "primereact/menubar";
import { Message } from "primereact/message";
import { MultiSelect } from "primereact/multiselect";
import { PanelMenu } from "primereact/panelmenu";
import { Password } from "primereact/password";
import { Sidebar } from "primereact/sidebar";
import { ApiFehler, api, tokenLesen, tokenSetzen } from "./api";
import paket from "../package.json";

type Seite = "personen" | "mieter" | "vertraege" | "vorauszahlungen" | "einheiten" | "belege" | "kostenschluessel" | "abrechnungsjahre" | "konstanten" | "kostenarten" | "pruefen" | "abrechnungErgebnis";

/** Fachstatus der Abrechnungserstellung; Dateien sind Base64 (Protokoll UTF-8, PDF-Bytes). */
type AbrechnungErstellenStatus = "OK" | "Error";
type AbrechnungZeitraum = { von: string; bis: string };
type AbrechnungKostenartUmlage = {
  kostenart: string;
  umlageschluessel: string;
  individuelleBezugsgröße: number;
  abrechnungsdauer: number;
  gesamtbezugsgröße: number;
  abrechnungsjahrdauer: number;
  belegbetrag: number;
  vorlaeufigerKostenanteil: number;
  vorlaeufigeGesamtsumme: number;
  korrekturfaktor: number;
  finalerKostenanteil: number;
};
type AbrechnungVertrag = {
  mietvertragId: string;
  mieter?: string | null;
  mieteinheit?: string | null;
  mieteinheitId?: number | null;
  mieteinheitBezeichnung?: string | null;
  mieterKuerzel?: string | null;
  vorauszahlung?: number | null;
  kostenarten: AbrechnungKostenartUmlage[];
};
type Abrechnungsdaten = {
  abrechnungsjahr: number;
  zeitraum: AbrechnungZeitraum;
  jahresdauer: number;
  umlagenNachKostenart: Record<string, number>;
  umgelegtNachKostenart: Record<string, number>;
  vertraege: AbrechnungVertrag[];
};
type AbrechnungErstellenErgebnis = {
  status: AbrechnungErstellenStatus;
  protokolldatei: string;
  abrechnungsdatei: string | null;
  abrechnungsdaten?: Abrechnungsdaten;
};

type NavEintrag = { seite: Seite; kurz: string; voll: string };
type Seitenwahl = { seite: Seite; jahr?: number; ergebnis?: AbrechnungErstellenErgebnis };

const NAV_BESTAND: NavEintrag[] = [
  { seite: "einheiten", kurz: "Einheiten", voll: "Mieteinheiten" },
  { seite: "personen", kurz: "Personen", voll: "Natürliche Personen" },
  { seite: "mieter", kurz: "Mieter", voll: "Mieter" },
  { seite: "vertraege", kurz: "Verträge", voll: "Mietverträge" }
];
const NAV_KOSTEN: NavEintrag[] = [
  { seite: "belege", kurz: "Belege", voll: "Kostenbelege" },
  { seite: "vorauszahlungen", kurz: "Vorauszahlungen", voll: "Betriebskostenvorauszahlungen" }
];
const NAV_KATALOG: NavEintrag[] = [
  { seite: "abrechnungsjahre", kurz: "Jahre", voll: "Abrechnungsjahre" },
  { seite: "kostenschluessel", kurz: "Schlüssel", voll: "Kostenschlüssel" },
  { seite: "kostenarten", kurz: "Kostenarten", voll: "Kostenarten" },
  { seite: "konstanten", kurz: "Konstanten", voll: "Konstanten" }
];

type Anrede = "Herr" | "Frau";
type Person = { id: number; vorname: string; nachname: string; anrede?: Anrede | null };
type Mieter = { id: number; personIds: number[]; personen: { vorname: string; nachname: string }[] };
type Einheit = {
  id: number;
  kuerzel: string;
  gebaeude: string;
  bezeichnung: string;
  wohnflaeche: number;
  rauchwarnmelder: number;
};
type Vertrag = {
  id: string;
  mieteinheitId: number;
  kuerzel: string;
  bezeichnung: string;
  mieterId: number;
  mieterName: string | null;
  vertragsbeginn: string;
  vertragsende: string;
};
type Vorauszahlung = {
  id: number;
  mieterId: number;
  mieterName: string | null;
  abrechnungsjahr: number;
  betrag: number;
};
type KostenartZuordnung = {
  id: number;
  mietvertragId: string;
  kostenart: string;
  kostenartBeschreibung: string;
  kostenschluessel: string;
  kostenschluesselBeschreibung: string;
};
type KostenartZuordnungUebersicht = KostenartZuordnung & {
  kuerzel: string;
  bezeichnung: string;
  vertragsbeginn: string;
  mieterName: string | null;
  gruppe?: string;
};
type Abrechnungsjahr = { jahr: number; von: string; bis: string };
type Kostenschluessel = { schluesselwert: string; beschreibung: string };
type Kostenart = { name: string; beschreibung: string };
type Konstante = { kuerzel: string; beschreibung: string; wert: number };
type Pruefpunkt = {
  code: string;
  bezeichnung: string;
  bestanden: boolean;
  hinweis?: string | null;
};
type RelevanterMietvertrag = {
  mieter: string | null;
  mieteinheit: string;
  von: string;
  bis: string;
};
type PruefungErgebnis = {
  jahr: number;
  punkte: Pruefpunkt[];
  abrechnungMoeglich: boolean;
  mietvertraege: RelevanterMietvertrag[];
};
type Beleg = {
  id: number;
  abrechnungsjahr: number;
  betrag: number;
  beschreibung: string | null;
  kostenart: string | null;
  kennzeichen: "direkt" | "indirekt";
  abrechnungsrelevant: boolean;
  mieterId: number | null;
  mieterName: string | null;
};
type BelegUebersichtZeile =
  | ({ zeile: "beleg"; id: number } & Beleg)
  | { zeile: "summe"; id: string; abrechnungsjahr: number; betrag: number };

export function App() {
  const [angemeldet, setAngemeldet] = useState(tokenLesen() != null);
  const [seite, setSeite] = useState<Seite>("einheiten");
  const [pruefJahr, setPruefJahr] = useState<number | null>(null);
  const [abrechnungErgebnis, setAbrechnungErgebnis] = useState<AbrechnungErstellenErgebnis | null>(null);
  const [fehler, setFehler] = useState<string | null>(null);

  const seiteWaehlen = ({ seite: naechste, jahr, ergebnis }: Seitenwahl) => {
    setSeite(naechste);
    if (naechste === "pruefen" || naechste === "abrechnungErgebnis") {
      setPruefJahr(jahr ?? null);
    } else {
      setPruefJahr(null);
    }
    setAbrechnungErgebnis(naechste === "abrechnungErgebnis" ? ergebnis ?? null : null);
  };

  if (!angemeldet) {
    return (
      <>
        <Login onErfolg={() => { setFehler(null); setAngemeldet(true); }} />
        <Fassung />
      </>
    );
  }

  return (
    <main style={{ maxWidth: "var(--app-page-max-width)", margin: "0 auto", padding: "var(--app-page-padding)" }}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: "var(--app-section-gap)", marginBottom: "var(--app-section-gap)" }}>
        <div>
          <h1 style={{ fontSize: "var(--app-title-size)", margin: 0 }}>Betriebskostenabrechnung</h1>
          <Brotkrumen pfad={menuePfad(seite, pruefJahr)} />
        </div>
        <Button label="Abmelden" outlined onClick={() => { tokenSetzen(null); setAngemeldet(false); }} />
      </header>
      <Navigation seite={seite} pruefJahr={pruefJahr} onSeite={seiteWaehlen} />
      {fehler && <Message severity="error" text={fehler} style={{ marginBottom: "var(--app-section-gap)", width: "100%" }} />}
      {seite === "personen" && <Personen onFehler={setFehler} />}
      {seite === "mieter" && <MieterSeite onFehler={setFehler} />}
      {seite === "vertraege" && <Vertraege onFehler={setFehler} />}
      {seite === "vorauszahlungen" && <Vorauszahlungen onFehler={setFehler} />}
      {seite === "einheiten" && <Einheiten onFehler={setFehler} />}
      {seite === "abrechnungsjahre" && <AbrechnungsjahreSeite onFehler={setFehler} />}
      {seite === "kostenschluessel" && <KostenschluesselSeite onFehler={setFehler} />}
      {seite === "kostenarten" && <KostenartenSeite onFehler={setFehler} />}
      {seite === "konstanten" && <KonstantenSeite onFehler={setFehler} />}
      {seite === "belege" && <Belege onFehler={setFehler} />}
      {seite === "pruefen" && (
        <PruefenSeite
          jahr={pruefJahr}
          onFehler={setFehler}
          onErstellt={(jahr, ergebnis) => seiteWaehlen({ seite: "abrechnungErgebnis", jahr, ergebnis })}
        />
      )}
      {seite === "abrechnungErgebnis" && (
        pruefJahr != null && abrechnungErgebnis != null
          ? <AbrechnungErgebnisSeite jahr={pruefJahr} ergebnis={abrechnungErgebnis} />
          : <p style={{ color: "var(--text-color-secondary)" }}>Keine Ergebnisdaten. Bitte die Abrechnung erneut erstellen.</p>
      )}
      <Fassung />
    </main>
  );
}

function useSchmalViewport() {
  const [schmal, setSchmal] = useState(() => typeof window !== "undefined" && window.matchMedia("(max-width: 768px)").matches);
  useEffect(() => {
    const media = window.matchMedia("(max-width: 768px)");
    const aktualisieren = () => setSchmal(media.matches);
    aktualisieren();
    media.addEventListener("change", aktualisieren);
    return () => media.removeEventListener("change", aktualisieren);
  }, []);
  return schmal;
}

function navBefehl(eintrag: NavEintrag, onSeite: (wahl: Seitenwahl) => void, aktiv: Seite, extra?: () => void): MenuItem {
  const aktivKlasse = aktiv === eintrag.seite ? " nav-aktiv" : "";
  return {
    label: eintrag.kurz,
    className: `nav-punkt${aktivKlasse}`,
    template: (_item, options) => (
      <a
        href="#"
        className={options.className}
        title={eintrag.voll}
        onClick={(event) => {
          event.preventDefault();
          options.onClick(event);
        }}
      >
        <span className="p-menuitem-text">{eintrag.kurz}</span>
      </a>
    ),
    command: () => {
      onSeite({ seite: eintrag.seite });
      extra?.();
    }
  };
}

function navGruppeSortiert(eintraege: NavEintrag[]): NavEintrag[] {
  return [...eintraege].sort((links, rechts) =>
    links.kurz.localeCompare(rechts.kurz, "de", { sensitivity: "base" })
  );
}

function menuePfad(seite: Seite, pruefJahr: number | null): string[] {
  if (seite === "pruefen") {
    return pruefJahr != null
      ? ["Abrechnung", String(pruefJahr), "Prüfen"]
      : ["Abrechnung", "Prüfen"];
  }
  if (seite === "abrechnungErgebnis") {
    return pruefJahr != null
      ? ["Abrechnung", String(pruefJahr), "Ergebnis"]
      : ["Abrechnung", "Ergebnis"];
  }
  const bestand = NAV_BESTAND.find((eintrag) => eintrag.seite === seite);
  if (bestand) {
    return ["Bestand", bestand.kurz];
  }
  const kosten = NAV_KOSTEN.find((eintrag) => eintrag.seite === seite);
  if (kosten) {
    return ["Kosten", kosten.kurz];
  }
  const katalog = NAV_KATALOG.find((eintrag) => eintrag.seite === seite);
  if (katalog) {
    return ["Katalog", katalog.kurz];
  }
  return [];
}

function Brotkrumen({ pfad }: { pfad: string[] }) {
  if (pfad.length === 0) {
    return null;
  }
  return (
    <nav aria-label="Brotkrumen" style={{ marginTop: "0.35rem", fontSize: "0.9375rem", color: "var(--text-color-secondary)" }}>
      {pfad.map((teil, index) => (
        <span key={`${teil}-${index}`}>
          {index > 0 && <span aria-hidden="true"> › </span>}
          <span>{teil}</span>
        </span>
      ))}
    </nav>
  );
}

function Navigation({
  seite,
  pruefJahr,
  onSeite
}: {
  seite: Seite;
  pruefJahr: number | null;
  onSeite: (wahl: Seitenwahl) => void;
}) {
  const schmal = useSchmalViewport();
  const [menueOffen, setMenueOffen] = useState(false);
  const [jahre, setJahre] = useState<Abrechnungsjahr[]>([]);
  const schliessen = () => setMenueOffen(false);

  useEffect(() => {
    api<Abrechnungsjahr[]>("/api/abrechnungsjahre")
      .then((zeilen) => setJahre([...zeilen].sort((a, b) => b.jahr - a.jahr)))
      .catch(() => setJahre([]));
  }, []);

  const abrechnungItems: MenuItem[] = jahre.map((eintrag) => {
    const pruefenAktiv = seite === "pruefen" && pruefJahr === eintrag.jahr;
    return {
      label: String(eintrag.jahr),
      items: [
        {
          label: "Prüfen",
          className: `nav-punkt${pruefenAktiv ? " nav-aktiv" : ""}`,
          command: () => {
            onSeite({ seite: "pruefen", jahr: eintrag.jahr });
            schliessen();
          }
        }
      ]
    };
  });

  const menueModell: MenuItem[] = [
    {
      label: "Bestand",
      items: navGruppeSortiert(NAV_BESTAND).map((eintrag) => navBefehl(eintrag, onSeite, seite, schliessen))
    },
    {
      label: "Kosten",
      items: navGruppeSortiert(NAV_KOSTEN).map((eintrag) => navBefehl(eintrag, onSeite, seite, schliessen))
    },
    {
      label: "Katalog",
      items: navGruppeSortiert(NAV_KATALOG).map((eintrag) => navBefehl(eintrag, onSeite, seite, schliessen))
    },
    {
      label: "Abrechnung",
      items: abrechnungItems.length > 0
        ? abrechnungItems
        : [{ label: "Keine Abrechnungsjahre", disabled: true }]
    }
  ];

  return (
    <nav style={{ marginBottom: "var(--app-nav-margin)" }}>
      <style>{`
        .nav-aktiv > .p-menuitem-content,
        .nav-aktiv > .p-menuitem-link,
        .p-menubar .nav-aktiv > .p-menuitem-content .p-menuitem-text,
        .p-panelmenu .nav-aktiv > .p-menuitem-content .p-menuitem-text {
          font-weight: 700;
        }
        .p-menubar { flex-wrap: wrap; }
        .p-menubar .p-menuitem-content.p-focus > .p-menuitem-link,
        .p-menubar .p-menuitem-content.p-highlight > .p-menuitem-link,
        .p-menubar .p-menuitem.p-focus > .p-menuitem-content > .p-menuitem-link,
        .p-menubar .p-menuitem.p-highlight > .p-menuitem-content > .p-menuitem-link,
        .p-menubar .p-menuitem-content.p-focus > .p-menuitem-link .p-menuitem-text,
        .p-menubar .p-menuitem-content.p-highlight > .p-menuitem-link .p-menuitem-text,
        .p-menubar .p-menuitem.p-focus > .p-menuitem-content > .p-menuitem-link .p-menuitem-text,
        .p-menubar .p-menuitem.p-highlight > .p-menuitem-content > .p-menuitem-link .p-menuitem-text {
          color: #ffffff;
        }
      `}</style>
      {schmal ? (
        <>
          <Button
            icon="pi pi-bars"
            aria-label="Menü öffnen"
            outlined
            onClick={() => setMenueOffen(true)}
          />
          <Sidebar visible={menueOffen} onHide={schliessen} position="left" style={{ width: "16rem" }} header="Menü">
            <PanelMenu model={menueModell} style={{ width: "100%" }} />
          </Sidebar>
        </>
      ) : (
        <Menubar model={menueModell} />
      )}
    </nav>
  );
}

function Fassung() {
  return <footer style={{ marginTop: "var(--app-footer-margin)", textAlign: "center", fontSize: "0.875rem" }}>Version {paket.version}</footer>;
}

function Login({ onErfolg }: { onErfolg: () => void }) {
  const [benutzername, setBenutzername] = useState("");
  const [passwort, setPasswort] = useState("");
  const [fehler, setFehler] = useState<string | null>(null);

  async function senden(event: FormEvent) {
    event.preventDefault();
    setFehler(null);
    try {
      const antwort = await api<{ token: string }>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ benutzername, passwort })
      });
      tokenSetzen(antwort.token);
      onErfolg();
    } catch (error) {
      tokenSetzen(null);
      setFehler(error instanceof ApiFehler ? error.message : "Anmeldung fehlgeschlagen.");
    }
  }

  return (
    <form className="login-form" onSubmit={senden} style={{ maxWidth: 360, margin: "var(--app-login-top) auto", display: "grid", gap: "var(--app-form-gap)", padding: "var(--app-page-padding)" }}>
      <h1 style={{ fontSize: "var(--app-title-size)", margin: 0 }}>Anmeldung</h1>
      {fehler && <Message severity="error" text={fehler} />}
      <label>
        Benutzername
        <InputText value={benutzername} onChange={(e) => setBenutzername(e.target.value)} style={{ width: "100%" }} />
      </label>
      <label>
        Passwort
        <Password value={passwort} onChange={(e) => setPasswort(e.target.value)} feedback={false} toggleMask style={{ width: "100%" }} inputStyle={{ width: "100%" }} />
      </label>
      <Button type="submit" label="Anmelden" />
    </form>
  );
}

const ANREDE_OPTIONEN: { label: string; value: Anrede }[] = [
  { label: "Herr", value: "Herr" },
  { label: "Frau", value: "Frau" }
];

function Personen({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Person[]>([]);
  const [vorname, setVorname] = useState("");
  const [nachname, setNachname] = useState("");
  const [anrede, setAnrede] = useState<Anrede | null>(null);
  const [bearbeitung, setBearbeitung] = useState<Person | null>(null);

  async function laden() {
    try {
      setListe(await api<Person[]>("/api/personen"));
      onFehler(null);
    } catch (error) {
      onFehler(text(error));
    }
  }

  useEffect(() => { void laden(); }, []);

  async function anlegen(event: FormEvent) {
    event.preventDefault();
    try {
      await api("/api/personen", {
        method: "POST",
        body: JSON.stringify({ vorname, nachname, anrede })
      });
      setVorname("");
      setNachname("");
      setAnrede(null);
      await laden();
    } catch (error) {
      onFehler(text(error));
    }
  }

  async function speichern(event: FormEvent) {
    event.preventDefault();
    if (!bearbeitung) {
      return;
    }
    try {
      await api(`/api/personen/${bearbeitung.id}`, {
        method: "PUT",
        body: JSON.stringify({
          vorname: bearbeitung.vorname,
          nachname: bearbeitung.nachname,
          anrede: bearbeitung.anrede ?? null
        })
      });
      setBearbeitung(null);
      await laden();
    } catch (error) {
      onFehler(text(error));
    }
  }

  return (
    <section>
      <form onSubmit={anlegen} style={{ display: "flex", gap: 8, marginBottom: 12, flexWrap: "wrap" }}>
        <Dropdown
          value={anrede}
          options={ANREDE_OPTIONEN}
          optionLabel="label"
          optionValue="value"
          onChange={(e) => setAnrede(e.value)}
          placeholder="Anrede"
          aria-label="Anrede"
          showClear
        />
        <InputText placeholder="Vorname" value={vorname} onChange={(e) => setVorname(e.target.value)} />
        <InputText placeholder="Nachname" value={nachname} onChange={(e) => setNachname(e.target.value)} />
        <Button type="submit" label="Anlegen" />
      </form>
      {bearbeitung && (
        <form onSubmit={speichern} style={{ display: "flex", gap: 8, marginBottom: 12, flexWrap: "wrap" }}>
          <Dropdown
            value={bearbeitung.anrede ?? null}
            options={ANREDE_OPTIONEN}
            optionLabel="label"
            optionValue="value"
            onChange={(e) => setBearbeitung({ ...bearbeitung, anrede: e.value })}
            placeholder="Anrede"
            aria-label="Anrede ändern"
            showClear
          />
          <InputText value={bearbeitung.vorname} onChange={(e) => setBearbeitung({ ...bearbeitung, vorname: e.target.value })} aria-label="Vorname ändern" />
          <InputText value={bearbeitung.nachname} onChange={(e) => setBearbeitung({ ...bearbeitung, nachname: e.target.value })} aria-label="Nachname ändern" />
          <Button type="submit" label="Speichern" />
        </form>
      )}
      <DataTable value={liste} emptyMessage="Keine Personen">
        <Column field="anrede" header="Anrede" body={(person: Person) => person.anrede ?? ""} />
        <Column field="vorname" header="Vorname" />
        <Column field="nachname" header="Nachname" />
        <Column header="" body={(person: Person) => (
          <span style={{ display: "flex", gap: 8 }}>
            <Button label="Ändern" outlined onClick={() => setBearbeitung(person)} />
            <Button label="Löschen" outlined severity="danger" onClick={async () => {
              try {
                await api(`/api/personen/${person.id}`, { method: "DELETE" });
                await laden();
              } catch (error) {
                onFehler(text(error));
              }
            }} />
          </span>
        )} />
      </DataTable>
    </section>
  );
}

function MieterSeite({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Mieter[]>([]);
  const [personen, setPersonen] = useState<Person[]>([]);
  const [auswahl, setAuswahl] = useState<number[]>([]);
  const [bearbeitung, setBearbeitung] = useState<{ id: number; personIds: number[] } | null>(null);

  async function laden() {
    try {
      setListe(await api<Mieter[]>("/api/mieter"));
      setPersonen(await api<Person[]>("/api/personen"));
      onFehler(null);
    } catch (error) {
      onFehler(text(error));
    }
  }

  useEffect(() => { void laden(); }, []);

  return (
    <section>
      <form onSubmit={async (event) => {
        event.preventDefault();
        try {
          await api("/api/mieter", { method: "POST", body: JSON.stringify({ personIds: auswahl }) });
          setAuswahl([]);
          await laden();
        } catch (error) {
          onFehler(text(error));
        }
      }} style={{ display: "flex", gap: 8, marginBottom: 12 }}>
        <PersonenWahl personen={personen} value={auswahl} onChange={setAuswahl} />
        <Button type="submit" label="Mieter anlegen" />
      </form>
      {bearbeitung && (
        <form onSubmit={async (event) => {
          event.preventDefault();
          try {
            await api(`/api/mieter/${bearbeitung.id}`, {
              method: "PUT",
              body: JSON.stringify({ personIds: bearbeitung.personIds })
            });
            setBearbeitung(null);
            await laden();
          } catch (error) {
            onFehler(text(error));
          }
        }} style={{ display: "flex", gap: 8, marginBottom: 12 }}>
          <PersonenWahl personen={personen} value={bearbeitung.personIds} onChange={(personIds) => setBearbeitung({ ...bearbeitung, personIds })} />
          <Button type="submit" label="Speichern" />
        </form>
      )}
      <DataTable value={liste} emptyMessage="Keine Mieter">
        <Column field="id" header="Nr." />
        <Column header="Personen" body={(mieter: Mieter) => mieter.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ")} />
        <Column header="" body={(mieter: Mieter) => (
          <span style={{ display: "flex", gap: 8 }}>
            <Button label="Ändern" outlined onClick={() => setBearbeitung({ id: mieter.id, personIds: mieter.personIds })} />
            <Button label="Löschen" outlined severity="danger" onClick={async () => {
              try {
                await api(`/api/mieter/${mieter.id}`, { method: "DELETE" });
                await laden();
              } catch (error) {
                onFehler(text(error));
              }
            }} />
          </span>
        )} />
      </DataTable>
    </section>
  );
}

function PersonenWahl({ personen, value, onChange }: { personen: Person[]; value: number[]; onChange: (ids: number[]) => void }) {
  return (
    <MultiSelect
      value={value}
      options={personen}
      optionLabel="nachname"
      optionValue="id"
      itemTemplate={(person: Person) => `${person.vorname} ${person.nachname}`}
      onChange={(e) => onChange(e.value)}
      placeholder="Natürliche Personen"
      display="chip"
    />
  );
}

function Vertraege({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Vertrag[]>([]);
  const [einheiten, setEinheiten] = useState<Einheit[]>([]);
  const [mieter, setMieter] = useState<Mieter[]>([]);
  const [einheitId, setEinheitId] = useState<number | null>(null);
  const [mieterId, setMieterId] = useState<number | null>(null);
  const [beginn, setBeginn] = useState("");
  const [ende, setEnde] = useState("");
  const [bearbeitung, setBearbeitung] = useState<string | null>(null);
  const [umlageVertragId, setUmlageVertragId] = useState<string | null>(null);
  const [zuordnungen, setZuordnungen] = useState<KostenartZuordnung[]>([]);
  const [kostenarten, setKostenarten] = useState<Kostenart[]>([]);
  const [schluessel, setSchluessel] = useState<Kostenschluessel[]>([]);
  const [umlageKostenart, setUmlageKostenart] = useState<string | null>(null);
  const [umlageSchluessel, setUmlageSchluessel] = useState<string | null>(null);
  const [umlageFehler, setUmlageFehler] = useState<string | null>(null);
  const [uebersichtOffen, setUebersichtOffen] = useState(false);
  const [uebersichtZeilen, setUebersichtZeilen] = useState<KostenartZuordnungUebersicht[]>([]);
  const [uebersichtFehler, setUebersichtFehler] = useState<string | null>(null);

  async function laden() {
    try {
      const [vertraege, mieteinheiten, mieterListe] = await Promise.all([
        api<Vertrag[]>("/api/mietvertraege"),
        api<Einheit[]>("/api/mieteinheiten"),
        api<Mieter[]>("/api/mieter")
      ]);
      setListe(vertraege);
      setEinheiten(mieteinheiten);
      setMieter(mieterListe);
      onFehler(null);
    } catch (error) {
      onFehler(text(error));
    }
  }

  async function umlageLaden(vertragId: string) {
    try {
      const [zeilen, arten, schluesselListe] = await Promise.all([
        api<KostenartZuordnung[]>(`/api/mietvertraege/${encodeURIComponent(vertragId)}/kostenart-zuordnungen`),
        api<Kostenart[]>("/api/kostenarten"),
        api<Kostenschluessel[]>("/api/kostenschluessel")
      ]);
      setZuordnungen(zeilen);
      setKostenarten(arten);
      setSchluessel(schluesselListe);
      setUmlageFehler(null);
    } catch (error) {
      setUmlageFehler(text(error));
    }
  }

  async function uebersichtLaden() {
    try {
      const zeilen = await api<KostenartZuordnungUebersicht[]>("/api/mietvertraege/kostenart-zuordnungen");
      setUebersichtZeilen(zeilen.map((zeile) => ({
        ...zeile,
        gruppe: `${zeile.kuerzel} · ${zeile.bezeichnung}|${zeile.vertragsbeginn}|${zeile.mieterName ?? ""}`
      })));
      setUebersichtFehler(null);
    } catch (error) {
      setUebersichtFehler(text(error));
    }
  }

  useEffect(() => { void laden(); }, []);

  useEffect(() => {
    if (umlageVertragId == null) {
      setZuordnungen([]);
      setUmlageKostenart(null);
      setUmlageSchluessel(null);
      setUmlageFehler(null);
      return;
    }
    void umlageLaden(umlageVertragId);
  }, [umlageVertragId]);

  useEffect(() => {
    if (!uebersichtOffen) {
      setUebersichtZeilen([]);
      setUebersichtFehler(null);
      return;
    }
    void uebersichtLaden();
  }, [uebersichtOffen]);

  function leeren() {
    setBearbeitung(null);
    setEinheitId(null);
    setMieterId(null);
    setBeginn("");
    setEnde("");
  }

  function umlageSchliessen() {
    setUmlageVertragId(null);
    setUmlageKostenart(null);
    setUmlageSchluessel(null);
    setUmlageFehler(null);
  }

  function uebersichtSchliessen() {
    setUebersichtOffen(false);
    setUebersichtFehler(null);
  }

  const umlageVertrag = liste.find((vertrag) => vertrag.id === umlageVertragId) ?? null;
  const freieKostenarten = kostenarten.filter(
    (art) => !zuordnungen.some((zeile) => zeile.kostenart === art.name)
  );

  return (
    <section>
      <form onSubmit={async (event) => {
        event.preventDefault();
        const body = JSON.stringify({
          mieteinheitId: einheitId,
          mieterId,
          vertragsbeginn: beginn,
          vertragsende: ende
        });
        try {
          if (bearbeitung) {
            await api(`/api/mietvertraege/${encodeURIComponent(bearbeitung)}`, { method: "PUT", body });
          } else {
            await api("/api/mietvertraege", { method: "POST", body });
          }
          leeren();
          await laden();
        } catch (error) {
          onFehler(text(error));
        }
      }} style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 8, marginBottom: 12 }}>
        <Dropdown
          value={einheitId}
          options={einheiten}
          optionValue="id"
          optionLabel="bezeichnung"
          itemTemplate={(einheit: Einheit) => `${einheit.kuerzel} · ${einheit.bezeichnung}`}
          valueTemplate={(einheit: Einheit | null) => einheit ? `${einheit.kuerzel} · ${einheit.bezeichnung}` : "Mieteinheit"}
          onChange={(e) => setEinheitId(e.value)}
          placeholder="Mieteinheit"
          aria-label="Mieteinheit"
          disabled={bearbeitung != null}
        />
        <Dropdown
          value={mieterId}
          options={mieter}
          optionValue="id"
          optionLabel="id"
          itemTemplate={(eintrag: Mieter) => eintrag.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ")}
          valueTemplate={(eintrag: Mieter | null) => eintrag ? eintrag.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ") : "Mieter"}
          onChange={(e) => setMieterId(e.value)}
          placeholder="Mieter"
        />
        <label style={{ display: "grid", gap: 4 }}>
          Von
          <InputText type="date" value={beginn} onChange={(e) => setBeginn(e.target.value)} aria-label="Von" />
        </label>
        <label style={{ display: "grid", gap: 4 }}>
          Bis
          <InputText type="date" value={ende} onChange={(e) => setEnde(e.target.value)} aria-label="Bis" />
        </label>
        <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8, justifyContent: "center" }}>
          <Button type="submit" label={bearbeitung ? "Speichern" : "Vertrag anlegen"} />
          {bearbeitung != null && (
            <Button type="button" label="Abbrechen" outlined onClick={() => { onFehler(null); leeren(); }} />
          )}
        </div>
      </form>
      <div style={{ ...volleBreite, display: "flex", justifyContent: "flex-start", marginBottom: "var(--app-section-gap, 8px)" }}>
        <Button
          label="Übersicht Umlagen"
          outlined
          onClick={() => {
            onFehler(null);
            setUebersichtFehler(null);
            setUebersichtOffen(true);
          }}
        />
      </div>
      <DataTable value={liste} emptyMessage="Keine Mietverträge" style={volleBreite} tableStyle={{ width: "100%" }}>
        <Column field="id" header="Identifikation" />
        <Column header="Mieteinheit" body={(vertrag: Vertrag) => `${vertrag.kuerzel} · ${vertrag.bezeichnung}`} />
        <Column header="Mieter" body={(vertrag: Vertrag) => vertrag.mieterName || "—"} />
        <Column header="Von" body={(vertrag: Vertrag) => deutschesDatum(vertrag.vertragsbeginn)} />
        <Column header="Bis" body={(vertrag: Vertrag) => deutschesDatum(vertrag.vertragsende)} />
        <Column header="" body={(vertrag: Vertrag) => (
          <span style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          <Button label="Ändern" outlined onClick={() => {
            setBearbeitung(vertrag.id);
            setEinheitId(vertrag.mieteinheitId);
            setMieterId(vertrag.mieterId);
            setBeginn(vertrag.vertragsbeginn);
            setEnde(vertrag.vertragsende);
          }} />
          <Button
            label="Umlage"
            outlined
            onClick={() => {
              onFehler(null);
              setUmlageFehler(null);
              setUmlageKostenart(null);
              setUmlageSchluessel(null);
              setUmlageVertragId(vertrag.id);
            }}
          />
          <Button label="Löschen" outlined severity="danger" onClick={async () => {
            try {
              await api(`/api/mietvertraege/${encodeURIComponent(vertrag.id)}`, { method: "DELETE" });
              if (bearbeitung === vertrag.id) {
                leeren();
              }
              if (umlageVertragId === vertrag.id) {
                umlageSchliessen();
              }
              await laden();
            } catch (error) {
              onFehler(text(error));
            }
          }} />
          </span>
        )} />
      </DataTable>
      <Dialog
        header="Umlagen-Übersicht"
        visible={uebersichtOffen}
        onHide={uebersichtSchliessen}
        style={{ width: "min(1100px, 96vw)" }}
        breakpoints={{ "960px": "96vw", "640px": "98vw" }}
        contentStyle={{ overflowX: "hidden", maxWidth: "100%" }}
        modal
        dismissableMask
      >
        <div style={{ width: "100%", maxWidth: "100%", overflowX: "hidden", boxSizing: "border-box" }}>
          <p style={{ margin: "0 0 12px", color: "var(--text-color-secondary)" }}>
            Kostenart und Kostenschlüssel aller Verträge, gruppiert nach Mieteinheit, Von und Mieter.
          </p>
          {uebersichtFehler && <Message severity="error" text={uebersichtFehler} style={{ marginBottom: 12, width: "100%" }} />}
          <DataTable
            value={uebersichtZeilen}
            emptyMessage="Keine Umlage-Zuordnungen"
            rowGroupMode="subheader"
            groupRowsBy="gruppe"
            style={{ width: "100%", maxWidth: "100%" }}
            tableStyle={{ width: "100%", tableLayout: "fixed" }}
            rowGroupHeaderTemplate={(zeile: KostenartZuordnungUebersicht) => (
              <span style={{ fontWeight: 600 }}>
                {`${zeile.kuerzel} · ${zeile.bezeichnung}`}
                {" · Von "}
                {deutschesDatum(zeile.vertragsbeginn)}
                {" · "}
                {zeile.mieterName || "—"}
              </span>
            )}
          >
            <Column field="kostenart" header="Kostenart" style={{ width: "45%", overflowWrap: "anywhere" }} />
            <Column field="kostenschluessel" header="Kostenschlüssel" style={{ width: "55%", overflowWrap: "anywhere" }} />
          </DataTable>
        </div>
      </Dialog>
      <Dialog
        header={umlageVertrag ? `Umlage für ${umlageVertrag.id}` : "Umlage"}
        visible={umlageVertrag != null}
        onHide={umlageSchliessen}
        style={{ width: "min(1100px, 96vw)" }}
        breakpoints={{ "960px": "96vw", "640px": "98vw" }}
        contentStyle={{ overflowX: "hidden", maxWidth: "100%" }}
        modal
        dismissableMask
      >
        {umlageVertrag && (
          <div style={{ width: "100%", maxWidth: "100%", overflowX: "hidden", boxSizing: "border-box" }}>
            <p style={{ margin: "0 0 12px", color: "var(--text-color-secondary)" }}>
              Welche Kostenart nach welchem Kostenschlüssel umgelegt wird. Jede Kostenart nur einmal.
            </p>
            {umlageFehler && <Message severity="error" text={umlageFehler} style={{ marginBottom: 12, width: "100%" }} />}
            <form onSubmit={async (event) => {
              event.preventDefault();
              setUmlageFehler(null);
              try {
                await api(`/api/mietvertraege/${encodeURIComponent(umlageVertrag.id)}/kostenart-zuordnungen`, {
                  method: "POST",
                  body: JSON.stringify({
                    kostenart: umlageKostenart,
                    kostenschluessel: umlageSchluessel
                  })
                });
                setUmlageKostenart(null);
                setUmlageSchluessel(null);
                await umlageLaden(umlageVertrag.id);
              } catch (error) {
                setUmlageFehler(text(error));
              }
            }} style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 8, marginBottom: 12, width: "100%", maxWidth: "100%" }}>
              <Dropdown
                value={umlageKostenart}
                options={freieKostenarten}
                optionValue="name"
                optionLabel="name"
                panelClassName="umlage-dropdown-panel"
                itemTemplate={(art: Kostenart) => (
                  <span className="umlage-dropdown-option">
                    {art.name} · {art.beschreibung}
                  </span>
                )}
                valueTemplate={(art: Kostenart | null) => art ? art.name : (freieKostenarten.length === 0 ? "Keine freien Kostenarten" : "Kostenart")}
                onChange={(e) => setUmlageKostenart(e.value)}
                placeholder={freieKostenarten.length === 0 ? "Keine freien Kostenarten" : "Kostenart"}
                aria-label="Kostenart für Umlage"
                disabled={freieKostenarten.length === 0}
                appendTo="self"
                style={{ width: "100%" }}
              />
              <Dropdown
                value={umlageSchluessel}
                options={schluessel}
                optionValue="schluesselwert"
                optionLabel="schluesselwert"
                panelClassName="umlage-dropdown-panel"
                itemTemplate={(eintrag: Kostenschluessel) => (
                  <span className="umlage-dropdown-option">
                    {eintrag.schluesselwert} · {eintrag.beschreibung}
                  </span>
                )}
                valueTemplate={(eintrag: Kostenschluessel | null) => eintrag ? eintrag.schluesselwert : "Kostenschlüssel"}
                onChange={(e) => setUmlageSchluessel(e.value)}
                placeholder="Kostenschlüssel"
                aria-label="Kostenschlüssel für Umlage"
                appendTo="self"
                style={{ width: "100%" }}
              />
              <Button
                type="submit"
                label="Zuordnung anlegen"
                style={{ gridColumn: "1 / -1", justifySelf: "center" }}
                disabled={freieKostenarten.length === 0}
              />
            </form>
            <DataTable
              value={zuordnungen}
              emptyMessage="Keine Umlage-Zuordnungen"
              style={{ width: "100%", maxWidth: "100%" }}
              tableStyle={{ width: "100%", tableLayout: "fixed" }}
            >
              <Column field="kostenart" header="Kostenart" style={{ width: "26%", overflowWrap: "anywhere" }} />
              <Column field="kostenschluessel" header="Kostenschlüssel" style={{ width: "20%", overflowWrap: "anywhere" }} />
              <Column
                header="Beschreibung"
                body={(zeile: KostenartZuordnung) => zeile.kostenschluesselBeschreibung}
                style={{ width: "38%", overflowWrap: "anywhere", whiteSpace: "normal" }}
              />
              <Column header="" style={{ width: "16%" }} body={(zeile: KostenartZuordnung) => (
                <Button label="Löschen" outlined severity="danger" onClick={async () => {
                  setUmlageFehler(null);
                  try {
                    await api(
                      `/api/mietvertraege/${encodeURIComponent(umlageVertrag.id)}/kostenart-zuordnungen/${zeile.id}`,
                      { method: "DELETE" }
                    );
                    await umlageLaden(umlageVertrag.id);
                  } catch (error) {
                    setUmlageFehler(text(error));
                  }
                }} />
              )} />
            </DataTable>
          </div>
        )}
      </Dialog>
    </section>
  );
}

function Vorauszahlungen({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Vorauszahlung[]>([]);
  const [mieter, setMieter] = useState<Mieter[]>([]);
  const [jahre, setJahre] = useState<Abrechnungsjahr[]>([]);
  const [mieterId, setMieterId] = useState<number | null>(null);
  const [abrechnungsjahr, setAbrechnungsjahr] = useState<number | null>(null);
  const [betrag, setBetrag] = useState<number | null>(null);
  const [bearbeitung, setBearbeitung] = useState<number | null>(null);

  async function laden() {
    try {
      const [zeilen, mieterListe, jahreListe] = await Promise.all([
        api<Vorauszahlung[]>("/api/betriebskostenvorauszahlungen"),
        api<Mieter[]>("/api/mieter"),
        api<Abrechnungsjahr[]>("/api/abrechnungsjahre")
      ]);
      setListe(zeilen);
      setMieter(mieterListe);
      setJahre(jahreListe);
      onFehler(null);
    } catch (error) {
      onFehler(text(error));
    }
  }

  useEffect(() => { void laden(); }, []);

  function leeren() {
    setBearbeitung(null);
    setMieterId(null);
    setAbrechnungsjahr(null);
    setBetrag(null);
  }

  return (
    <section>
      <form onSubmit={async (event) => {
        event.preventDefault();
        onFehler(null);
        const body = JSON.stringify({ mieterId, abrechnungsjahr, betrag });
        try {
          if (bearbeitung != null) {
            await api(`/api/betriebskostenvorauszahlungen/${bearbeitung}`, { method: "PUT", body });
          } else {
            await api("/api/betriebskostenvorauszahlungen", { method: "POST", body });
          }
          leeren();
          await laden();
        } catch (error) {
          onFehler(text(error));
        }
      }} style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 8, marginBottom: 12 }}>
        {bearbeitung != null && <span style={{ gridColumn: "1 / -1" }}>Vorauszahlung {bearbeitung} ändern</span>}
        <Dropdown
          value={mieterId}
          options={mieter}
          optionValue="id"
          optionLabel="id"
          itemTemplate={(eintrag: Mieter) => eintrag.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ")}
          valueTemplate={(eintrag: Mieter | null) => eintrag ? eintrag.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ") : "Mieter"}
          onChange={(e) => setMieterId(e.value)}
          placeholder="Mieter"
          aria-label="Mieter"
        />
        <Dropdown
          value={abrechnungsjahr}
          options={jahre}
          optionValue="jahr"
          optionLabel="jahr"
          onChange={(e) => setAbrechnungsjahr(e.value)}
          placeholder="Abrechnungsjahr"
          aria-label="Abrechnungsjahr"
        />
        <InputNumber
          value={betrag}
          onValueChange={(e) => setBetrag(e.value ?? null)}
          mode="currency"
          currency="EUR"
          locale="de-DE"
          min={0}
          minFractionDigits={2}
          maxFractionDigits={2}
          placeholder="Betrag"
          aria-label="Betrag"
        />
        <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8, justifyContent: "center" }}>
          <Button type="submit" label={bearbeitung != null ? "Speichern" : "Vorauszahlung anlegen"} />
          {bearbeitung != null && (
            <Button type="button" label="Abbrechen" outlined onClick={() => { onFehler(null); leeren(); }} />
          )}
        </div>
      </form>
      <DataTable value={liste} emptyMessage="Keine Betriebskostenvorauszahlungen" style={volleBreite} tableStyle={{ width: "100%" }}>
        <Column field="abrechnungsjahr" header="Abrechnungsjahr" />
        <Column header="Betrag" body={(zeile: Vorauszahlung) => `${zeile.betrag.toLocaleString("de-DE", { minimumFractionDigits: 2 })} €`} />
        <Column header="Mieter" body={(zeile: Vorauszahlung) => zeile.mieterName || "—"} />
        <Column header="" body={(zeile: Vorauszahlung) => (
          <span style={{ display: "flex", gap: 8 }}>
            <Button label="Ändern" outlined onClick={() => {
              onFehler(null);
              setBearbeitung(zeile.id);
              setMieterId(zeile.mieterId);
              setAbrechnungsjahr(zeile.abrechnungsjahr);
              setBetrag(zeile.betrag);
            }} />
            <Button label="Löschen" outlined severity="danger" onClick={async () => {
              onFehler(null);
              try {
                await api(`/api/betriebskostenvorauszahlungen/${zeile.id}`, { method: "DELETE" });
                if (bearbeitung === zeile.id) {
                  leeren();
                }
                await laden();
              } catch (error) {
                onFehler(text(error));
              }
            }} />
          </span>
        )} />
      </DataTable>
    </section>
  );
}

function AbrechnungsjahreSeite({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Abrechnungsjahr[]>([]);
  useEffect(() => {
    api<Abrechnungsjahr[]>("/api/abrechnungsjahre")
      .then((zeilen) => {
        setListe(zeilen);
        onFehler(null);
      })
      .catch((error) => onFehler(text(error)));
  }, []);
  return (
    <DataTable value={liste} emptyMessage="Keine Abrechnungsjahre" style={volleBreite} tableStyle={{ width: "100%" }}>
      <Column field="jahr" header="Jahr" />
      <Column header="Von" body={(zeile: Abrechnungsjahr) => deutschesDatum(zeile.von)} />
      <Column header="Bis" body={(zeile: Abrechnungsjahr) => deutschesDatum(zeile.bis)} />
    </DataTable>
  );
}

function PruefenSeite({
  jahr,
  onFehler,
  onErstellt
}: {
  jahr: number | null;
  onFehler: (meldung: string | null) => void;
  onErstellt: (jahr: number, ergebnis: AbrechnungErstellenErgebnis) => void;
}) {
  const [ergebnis, setErgebnis] = useState<PruefungErgebnis | null>(null);
  const [laden, setLaden] = useState(false);
  const [erstellen, setErstellen] = useState(false);

  useEffect(() => {
    if (jahr == null) {
      setErgebnis(null);
      return;
    }
    setLaden(true);
    api<PruefungErgebnis>(`/api/abrechnung/${jahr}/pruefung`)
      .then((daten) => {
        setErgebnis(daten);
        onFehler(null);
      })
      .catch((error) => {
        setErgebnis(null);
        onFehler(text(error));
      })
      .finally(() => setLaden(false));
  }, [jahr]);

  return (
    <section>
      {jahr == null ? (
        <p style={{ color: "var(--text-color-secondary)" }}>Kein Abrechnungsjahr ausgewählt.</p>
      ) : laden ? (
        <p style={{ color: "var(--text-color-secondary)" }}>Prüfung läuft …</p>
      ) : ergebnis == null ? null : (
        <>
          <Message
            severity={ergebnis.abrechnungMoeglich ? "success" : "warn"}
            text={`Abrechnung kann erstellt werden: ${ergebnis.abrechnungMoeglich ? "ja" : "nein"}`}
            style={{ marginBottom: "var(--app-section-gap)", width: "100%" }}
          />
          <DataTable
            value={ergebnis.punkte}
            emptyMessage="Keine Prüfpunkte"
            style={volleBreite}
            tableStyle={{ width: "100%" }}
          >
            <Column
              header="Status"
              style={{ width: "8rem" }}
              body={(punkt: Pruefpunkt) => (punkt.bestanden ? "bestanden" : "nicht bestanden")}
            />
            <Column field="bezeichnung" header="Prüfpunkt" />
            <Column
              header="Hinweis"
              body={(punkt: Pruefpunkt) => punkt.hinweis ?? ""}
            />
          </DataTable>
          <h3 style={{ fontSize: "1.1rem", marginTop: "var(--app-section-gap)" }}>
            Relevante Mietverträge
          </h3>
          <DataTable
            value={ergebnis.mietvertraege}
            emptyMessage="Keine Mietverträge für dieses Jahr"
            style={volleBreite}
            tableStyle={{ width: "100%" }}
          >
            <Column field="mieter" header="Mieter" body={(zeile: RelevanterMietvertrag) => zeile.mieter ?? "—"} />
            <Column field="mieteinheit" header="Mieteinheit" />
            <Column header="Von" body={(zeile: RelevanterMietvertrag) => deutschesDatum(zeile.von)} />
            <Column header="Bis" body={(zeile: RelevanterMietvertrag) => deutschesDatum(zeile.bis)} />
          </DataTable>
          <div style={{ marginTop: "var(--app-section-gap)", display: "flex", justifyContent: "center" }}>
            <Button
              label="Abrechnung erstellen"
              disabled={!ergebnis.abrechnungMoeglich || erstellen}
              loading={erstellen}
              onClick={async () => {
                onFehler(null);
                setErstellen(true);
                try {
                  const antwort = await api<AbrechnungErstellenErgebnis>(
                    `/api/abrechnung/${ergebnis.jahr}/erstellen`,
                    { method: "POST" }
                  );
                  onErstellt(ergebnis.jahr, antwort);
                } catch (error) {
                  onFehler(text(error));
                } finally {
                  setErstellen(false);
                }
              }}
            />
          </div>
        </>
      )}
    </section>
  );
}

function AbrechnungErgebnisSeite({
  jahr,
  ergebnis
}: {
  jahr: number;
  ergebnis: AbrechnungErstellenErgebnis;
}) {
  const erfolgreich = ergebnis.status === "OK";
  const abrechnungsdateiInhalt = abrechnungsdateiInhaltAus(ergebnis.abrechnungsdatei);
  const downloadMoeglich = erfolgreich && abrechnungsdateiInhalt != null;
  const protokolllinien = protokolllinienAusBase64(ergebnis.protokolldatei);
  const abrechnungsdatenJson =
    ergebnis.abrechnungsdaten == null
      ? ""
      : JSON.stringify(ergebnis.abrechnungsdaten, null, 2);

  return (
    <section>
      <Message
        severity={erfolgreich ? "success" : "error"}
        text={`Status: ${ergebnis.status}`}
        style={{ marginBottom: "var(--app-section-gap)", width: "100%" }}
      />
      <div style={{ marginBottom: "var(--app-section-gap)" }}>
        <Button
          label="Abrechnung herunterladen"
          icon="pi pi-download"
          disabled={!downloadMoeglich}
          onClick={() => {
            if (abrechnungsdateiInhalt != null) {
              dateiHerunterladen(abrechnungsdateiInhalt, `Abrechnung-${jahr}.pdf`, "application/pdf");
            }
          }}
        />
      </div>
      <h3 style={{ fontSize: "1.1rem", marginTop: 0, marginBottom: "0.5rem" }}>Protokoll</h3>
      <pre
        style={{
          ...volleBreite,
          overflow: "auto",
          maxHeight: "24rem",
          fontFamily: "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace",
          fontSize: "0.875rem",
          lineHeight: 1.45,
          padding: "0.75rem 1rem",
          background: "var(--surface-ground)",
          border: "1px solid var(--surface-border)",
          borderRadius: "var(--border-radius)",
          marginTop: 0,
          marginBottom: "var(--app-section-gap)",
          whiteSpace: "pre"
        }}
      >
        {protokolllinien.map((zeile, index) => (
          <div key={index}>
            <span
              style={{
                color: "var(--text-color-secondary)",
                userSelect: "none",
                display: "inline-block",
                minWidth: "3ch",
                textAlign: "right",
                marginRight: "1ch"
              }}
            >
              {index + 1}
            </span>
            {zeile}
          </div>
        ))}
      </pre>
      <h3 style={{ fontSize: "1.1rem", marginTop: 0, marginBottom: "0.5rem" }}>Abrechnungsdaten</h3>
      <textarea
        readOnly
        value={abrechnungsdatenJson}
        aria-label="Abrechnungsdaten als JSON"
        style={{
          ...volleBreite,
          display: "block",
          boxSizing: "border-box",
          minHeight: "16rem",
          maxHeight: "24rem",
          resize: "vertical",
          overflow: "auto",
          fontFamily: "ui-monospace, SFMono-Regular, Menlo, Consolas, monospace",
          fontSize: "0.875rem",
          lineHeight: 1.45,
          padding: "0.75rem 1rem",
          background: "var(--surface-ground)",
          border: "1px solid var(--surface-border)",
          borderRadius: "var(--border-radius)",
          marginTop: 0,
          marginBottom: 0,
          color: "inherit"
        }}
      />
    </section>
  );
}

function Einheiten({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Einheit[]>([]);
  useEffect(() => {
    api<Einheit[]>("/api/mieteinheiten").then(setListe).catch((error) => onFehler(text(error)));
  }, []);
  return (
    <DataTable value={liste} emptyMessage="Keine Mieteinheiten">
      <Column header="Haus" body={(einheit: Einheit) => `${einheit.kuerzel} · ${einheit.gebaeude}`} />
      <Column field="bezeichnung" header="ID" />
      <Column field="wohnflaeche" header="Wohnfläche" />
      <Column field="rauchwarnmelder" header="Rauchwarnmelder" />
    </DataTable>
  );
}

function KostenschluesselSeite({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Kostenschluessel[]>([]);
  useEffect(() => {
    api<Kostenschluessel[]>("/api/kostenschluessel")
      .then((zeilen) => {
        setListe(zeilen);
        onFehler(null);
      })
      .catch((error) => onFehler(text(error)));
  }, []);
  return (
    <DataTable value={liste} emptyMessage="Keine Kostenschlüssel" style={volleBreite} tableStyle={{ width: "100%" }}>
      <Column field="schluesselwert" header="Schlüsselwert" />
      <Column field="beschreibung" header="Beschreibung" />
    </DataTable>
  );
}

function KostenartenSeite({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Kostenart[]>([]);
  useEffect(() => {
    api<Kostenart[]>("/api/kostenarten")
      .then((zeilen) => {
        setListe(zeilen);
        onFehler(null);
      })
      .catch((error) => onFehler(text(error)));
  }, []);
  return (
    <DataTable value={liste} emptyMessage="Keine Kostenarten" style={volleBreite} tableStyle={{ width: "100%" }}>
      <Column field="name" header="Name" />
      <Column field="beschreibung" header="Beschreibung" />
    </DataTable>
  );
}

function KonstantenSeite({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Konstante[]>([]);
  useEffect(() => {
    api<Konstante[]>("/api/konstanten")
      .then((zeilen) => {
        setListe(zeilen);
        onFehler(null);
      })
      .catch((error) => onFehler(text(error)));
  }, []);
  return (
    <DataTable value={liste} emptyMessage="Keine Konstanten" style={volleBreite} tableStyle={{ width: "100%" }}>
      <Column field="kuerzel" header="Kürzel" />
      <Column field="beschreibung" header="Beschreibung" />
      <Column field="wert" header="Wert" />
    </DataTable>
  );
}

function Belege({ onFehler }: { onFehler: (meldung: string | null) => void }) {
  const [liste, setListe] = useState<Beleg[]>([]);
  const [kostenarten, setKostenarten] = useState<Kostenart[]>([]);
  const [mieter, setMieter] = useState<Mieter[]>([]);
  const [jahre, setJahre] = useState<Abrechnungsjahr[]>([]);
  const [abrechnungsjahr, setAbrechnungsjahr] = useState<number | null>(null);
  const [betrag, setBetrag] = useState<number | null>(null);
  const [beschreibung, setBeschreibung] = useState("");
  const [kostenart, setKostenart] = useState<string | null>(null);
  const [kennzeichen, setKennzeichen] = useState<"direkt" | "indirekt" | null>(null);
  const [abrechnungsrelevant, setAbrechnungsrelevant] = useState(true);
  const [mieterId, setMieterId] = useState<number | null>(null);
  const [bearbeitung, setBearbeitung] = useState<number | null>(null);
  const [uebersichtOffen, setUebersichtOffen] = useState(false);
  const [uebersichtZeilen, setUebersichtZeilen] = useState<BelegUebersichtZeile[]>([]);
  const [uebersichtFehler, setUebersichtFehler] = useState<string | null>(null);
  const indirekteKostenarten = kostenarten.filter((art) => art.name !== "Direkte Kosten");

  async function laden() {
    try {
      setListe(await api<Beleg[]>("/api/belege"));
      setKostenarten((await api<Kostenart[]>("/api/kostenarten")).sort((links, rechts) => links.name.localeCompare(rechts.name, "de")));
      setMieter(await api<Mieter[]>("/api/mieter"));
      setJahre(await api<Abrechnungsjahr[]>("/api/abrechnungsjahre"));
      onFehler(null);
    } catch (error) {
      onFehler(text(error));
    }
  }

  async function uebersichtLaden() {
    try {
      const belege = await api<Beleg[]>("/api/belege");
      setUebersichtZeilen(belegeUebersichtMitJahressummen(belege));
      setUebersichtFehler(null);
    } catch (error) {
      setUebersichtFehler(text(error));
    }
  }

  useEffect(() => { void laden(); }, []);

  useEffect(() => {
    if (!uebersichtOffen) {
      setUebersichtZeilen([]);
      setUebersichtFehler(null);
      return;
    }
    void uebersichtLaden();
  }, [uebersichtOffen]);

  function leeren() {
    setBearbeitung(null);
    setAbrechnungsjahr(null);
    setBetrag(null);
    setBeschreibung("");
    setKostenart(null);
    setKennzeichen(null);
    setAbrechnungsrelevant(true);
    setMieterId(null);
  }

  function uebersichtSchliessen() {
    setUebersichtOffen(false);
    setUebersichtFehler(null);
  }

  return (
    <section>
      <form onSubmit={async (event) => {
        event.preventDefault();
        const direkt = kennzeichen === "direkt";
        const body = JSON.stringify({
          abrechnungsjahr,
          betrag,
          beschreibung,
          kostenart,
          kennzeichen,
          abrechnungsrelevant,
          mieterId: direkt ? mieterId : null
        });
        try {
          if (bearbeitung != null) {
            await api(`/api/belege/${bearbeitung}`, { method: "PUT", body });
          } else {
            await api("/api/belege", { method: "POST", body });
          }
          leeren();
          await laden();
        } catch (error) {
          onFehler(text(error));
        }
      }} style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: 8, marginBottom: 12 }}>
        {bearbeitung != null && <span style={{ gridColumn: "1 / -1" }}>Beleg {bearbeitung}</span>}
        <Dropdown
          value={abrechnungsjahr}
          options={jahre}
          optionValue="jahr"
          optionLabel="jahr"
          onChange={(e) => setAbrechnungsjahr(e.value)}
          placeholder="Abrechnungsjahr"
          aria-label="Abrechnungsjahr"
        />
        <InputNumber
          value={betrag}
          onValueChange={(e) => setBetrag(e.value ?? null)}
          mode="decimal"
          minFractionDigits={2}
          locale="de-DE"
          min={kennzeichen === "direkt" ? undefined : 0}
          placeholder="Betrag"
          aria-label="Betrag"
        />
        <InputText value={beschreibung} onChange={(e) => setBeschreibung(e.target.value)} placeholder="Beschreibung" aria-label="Beschreibung" />
        <Dropdown
          value={kennzeichen}
          options={[
            { label: "Indirekte Kosten", value: "indirekt" },
            { label: "Direkte Kosten", value: "direkt" }
          ]}
          optionLabel="label"
          optionValue="value"
          onChange={(e) => {
            setKennzeichen(e.value);
            if (e.value === "direkt") {
              setKostenart(null);
            } else {
              setMieterId(null);
              setKostenart((bisher) => bisher === "Direkte Kosten" ? null : bisher);
            }
          }}
          placeholder="Direkt oder indirekt"
          aria-label="Kennzeichen"
        />
        <Dropdown
          value={kostenart}
          options={kennzeichen === "direkt" ? kostenarten : indirekteKostenarten}
          optionValue="name"
          optionLabel="name"
          itemTemplate={(art: Kostenart) => `${art.name} · ${art.beschreibung}`}
          valueTemplate={(art: Kostenart | null) => art
            ? art.name
            : (kennzeichen === "direkt" ? "Kostenart (optional)" : (kostenarten.length === 0 ? "Keine Kostenarten" : "Kostenart"))}
          onChange={(e) => setKostenart(e.value ?? null)}
          placeholder={kennzeichen === "direkt" ? "Kostenart (optional)" : (kostenarten.length === 0 ? "Keine Kostenarten" : "Kostenart")}
          aria-label="Kostenart"
          showClear={kennzeichen === "direkt"}
          disabled={kennzeichen == null
            || (kennzeichen === "indirekt" && indirekteKostenarten.length === 0)
            || (kennzeichen === "direkt" && kostenarten.length === 0)}
        />
        <Dropdown
          value={abrechnungsrelevant}
          options={[
            { label: "Ja", value: true },
            { label: "Nein", value: false }
          ]}
          optionLabel="label"
          optionValue="value"
          onChange={(e) => setAbrechnungsrelevant(e.value === true)}
          placeholder="Abrechnungsrelevant"
          aria-label="Abrechnungsrelevant"
        />
        {kennzeichen === "direkt" && (
          <Dropdown
            value={mieterId}
            options={mieter}
            optionValue="id"
            optionLabel="id"
            itemTemplate={(eintrag: Mieter) => eintrag.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ")}
            valueTemplate={(eintrag: Mieter | null) => eintrag ? eintrag.personen.map((p) => `${p.vorname} ${p.nachname}`).join(", ") : "Mieter"}
            onChange={(e) => setMieterId(e.value)}
            placeholder="Mieter"
            aria-label="Mieter"
          />
        )}
        <div style={{ gridColumn: "1 / -1", display: "flex", gap: 8, justifyContent: "center" }}>
          <Button type="submit" label={bearbeitung != null ? "Speichern" : "Beleg anlegen"} />
          {bearbeitung != null && (
            <Button type="button" label="Abbrechen" outlined onClick={() => { onFehler(null); leeren(); }} />
          )}
        </div>
      </form>
      <div style={{ ...volleBreite, display: "flex", justifyContent: "flex-start", marginBottom: "var(--app-section-gap, 8px)" }}>
        <Button
          label="Übersicht Belege"
          outlined
          onClick={() => {
            onFehler(null);
            setUebersichtFehler(null);
            setUebersichtOffen(true);
          }}
        />
      </div>
      <DataTable value={liste} emptyMessage="Keine Belege" style={volleBreite} tableStyle={{ width: "100%" }}>
        <Column field="id" header="Beleg" />
        <Column field="abrechnungsjahr" header="Abrechnungsjahr" />
        <Column header="Betrag" body={(beleg: Beleg) => euro(beleg.betrag)} />
        <Column field="beschreibung" header="Beschreibung" />
        <Column header="Kennzeichen" body={(beleg: Beleg) => beleg.kennzeichen === "direkt" ? "Direkt" : "Indirekt"} />
        <Column header="Kostenart" body={(beleg: Beleg) => beleg.kostenart ?? "—"} />
        <Column header="Abrechnungsrelevant" body={(beleg: Beleg) => beleg.abrechnungsrelevant ? "Ja" : "Nein"} />
        <Column header="Mieter" field="mieterName" />
        <Column header="" body={(beleg: Beleg) => (
          <span style={{ display: "flex", gap: 8 }}>
            <Button label="Ändern" outlined onClick={() => {
              setBearbeitung(beleg.id);
              setAbrechnungsjahr(beleg.abrechnungsjahr);
              setBetrag(beleg.betrag);
              setBeschreibung(beleg.beschreibung ?? "");
              setKostenart(beleg.kostenart);
              setKennzeichen(beleg.kennzeichen);
              setAbrechnungsrelevant(beleg.abrechnungsrelevant);
              setMieterId(beleg.mieterId);
            }} />
            <Button label="Löschen" outlined severity="danger" onClick={async () => {
              try {
                await api(`/api/belege/${beleg.id}`, { method: "DELETE" });
                if (bearbeitung === beleg.id) {
                  leeren();
                }
                await laden();
              } catch (error) {
                onFehler(text(error));
              }
            }} />
          </span>
        )} />
      </DataTable>
      <Dialog
        header="Belege-Übersicht"
        visible={uebersichtOffen}
        onHide={uebersichtSchliessen}
        style={{ width: "min(1400px, 98vw)" }}
        breakpoints={{ "1200px": "98vw", "640px": "98vw" }}
        contentStyle={{ overflowX: "hidden", maxWidth: "100%" }}
        modal
        dismissableMask
      >
        <div style={{ width: "100%", maxWidth: "100%", overflowX: "hidden", boxSizing: "border-box" }}>
          <p style={{ margin: "0 0 12px", color: "var(--text-color-secondary)" }}>
            Belege sortiert nach Abrechnungsjahr, indirekt vor direkt, Kostenart bzw. Bemerkung, dann Mieter.
            Am Jahresende Summe der abrechnungsrelevanten Beträge.
          </p>
          {uebersichtFehler && <Message severity="error" text={uebersichtFehler} style={{ marginBottom: 12, width: "100%" }} />}
          <DataTable
            value={uebersichtZeilen}
            emptyMessage="Keine Belege"
            dataKey="id"
            style={{ width: "100%", maxWidth: "100%" }}
            tableStyle={{ width: "100%", tableLayout: "fixed" }}
          >
            <Column field="abrechnungsjahr" header="Jahr" style={{ width: "8%" }} />
            <Column
              field="kennzeichen"
              header="Kennzeichen"
              style={{ width: "10%" }}
              body={(zeile: BelegUebersichtZeile) => zeile.zeile === "summe"
                ? <span style={{ fontWeight: 600 }}>Summe</span>
                : (zeile.kennzeichen === "direkt" ? "Direkt" : "Indirekt")}
            />
            <Column
              field="kostenart"
              header="Kostenart"
              style={{ width: "22%", overflowWrap: "anywhere" }}
              body={(zeile: BelegUebersichtZeile) => zeile.zeile === "summe" ? "" : (zeile.kostenart ?? "—")}
            />
            <Column
              field="beschreibung"
              header="Bemerkung"
              style={{ width: "24%", overflowWrap: "anywhere" }}
              body={(zeile: BelegUebersichtZeile) => zeile.zeile === "summe" ? "" : (zeile.beschreibung || "—")}
            />
            <Column
              field="mieterName"
              header="Mieter"
              style={{ width: "16%", overflowWrap: "anywhere" }}
              body={(zeile: BelegUebersichtZeile) => zeile.zeile === "summe" ? "" : (zeile.mieterName || "—")}
            />
            <Column
              field="abrechnungsrelevant"
              header={<span>Abrechnungs-<br />relevant</span>}
              style={{ width: "8%" }}
              body={(zeile: BelegUebersichtZeile) => zeile.zeile === "summe" ? "" : (zeile.abrechnungsrelevant ? "Ja" : "Nein")}
            />
            <Column
              field="betrag"
              header="Betrag"
              style={{ width: "12%" }}
              align="right"
              alignHeader="right"
              body={(zeile: BelegUebersichtZeile) => (
                <span style={zeile.zeile === "summe" ? { fontWeight: 600 } : undefined}>{euro(zeile.betrag)}</span>
              )}
            />
          </DataTable>
        </div>
      </Dialog>
    </section>
  );
}

/** Jahr → indirekt vor direkt → Kostenart (indirekt) bzw. Bemerkung (direkt) → Mieter; danach Jahressumme (nur abrechnungsrelevant). */
function belegeUebersichtMitJahressummen(belege: Beleg[]): BelegUebersichtZeile[] {
  const sortiert = [...belege].sort((links, rechts) => {
    if (links.abrechnungsjahr !== rechts.abrechnungsjahr) {
      return links.abrechnungsjahr - rechts.abrechnungsjahr;
    }
    if (links.kennzeichen !== rechts.kennzeichen) {
      return links.kennzeichen === "indirekt" ? -1 : 1;
    }
    const artOderBemerkung = links.kennzeichen === "indirekt"
      ? (links.kostenart ?? "").localeCompare(rechts.kostenart ?? "", "de")
      : (links.beschreibung ?? "").localeCompare(rechts.beschreibung ?? "", "de");
    if (artOderBemerkung !== 0) {
      return artOderBemerkung;
    }
    const mieter = (links.mieterName ?? "").localeCompare(rechts.mieterName ?? "", "de");
    if (mieter !== 0) {
      return mieter;
    }
    return links.id - rechts.id;
  });

  const zeilen: BelegUebersichtZeile[] = [];
  let jahr: number | null = null;
  let jahressumme = 0;

  function summeAnhaengen(abgeschlossenesJahr: number, summe: number) {
    zeilen.push({
      zeile: "summe",
      id: `summe-${abgeschlossenesJahr}`,
      abrechnungsjahr: abgeschlossenesJahr,
      betrag: summe
    });
  }

  for (const beleg of sortiert) {
    if (jahr != null && beleg.abrechnungsjahr !== jahr) {
      summeAnhaengen(jahr, jahressumme);
      jahressumme = 0;
    }
    jahr = beleg.abrechnungsjahr;
    if (beleg.abrechnungsrelevant) {
      jahressumme += beleg.betrag;
    }
    zeilen.push({ zeile: "beleg", ...beleg });
  }
  if (jahr != null) {
    summeAnhaengen(jahr, jahressumme);
  }
  return zeilen;
}

/** Breakout über die max-width, aber mit demselben Seitenabstand wie die App-Shell. */
const volleBreite = {
  width: "calc(100vw - 2 * var(--app-page-padding))",
  marginLeft: "calc(50% - 50vw + var(--app-page-padding))",
  marginRight: "calc(50% - 50vw + var(--app-page-padding))"
};

function deutschesDatum(iso: string) {
  const [jahr, monat, tag] = iso.split("-");
  if (!jahr || !monat || !tag) {
    return iso;
  }
  return `${tag}.${monat}.${jahr}`;
}

function euro(betrag: number) {
  return `${betrag.toLocaleString("de-DE", { minimumFractionDigits: 2 })} €`;
}

function text(error: unknown) {
  return error instanceof ApiFehler ? error.message : "Die Anfrage ist fehlgeschlagen.";
}

/** Liefert bereinigtes Base64 oder null bei null/leer/Whitespace/leerem Payload. */
function abrechnungsdateiInhaltAus(abrechnungsdatei: string | null): string | null {
  if (abrechnungsdatei == null) {
    return null;
  }
  const bereinigt = abrechnungsdatei.trim();
  if (bereinigt.length === 0) {
    return null;
  }
  try {
    if (atob(bereinigt).length === 0) {
      return null;
    }
  } catch {
    return null;
  }
  return bereinigt;
}

function base64NachBytes(base64: string): Uint8Array {
  const binaer = atob(base64);
  const bytes = new Uint8Array(binaer.length);
  for (let index = 0; index < binaer.length; index++) {
    bytes[index] = binaer.charCodeAt(index);
  }
  return bytes;
}

function protokolllinienAusBase64(base64: string): string[] {
  try {
    const textInhalt = new TextDecoder("utf-8").decode(base64NachBytes(base64));
    return textInhalt.split(/\r?\n/);
  } catch {
    return ["(Protokoll konnte nicht gelesen werden)"];
  }
}

function dateiHerunterladen(base64: string, dateiname: string, mimeTyp: string) {
  const blob = new Blob([base64NachBytes(base64)], { type: mimeTyp });
  const url = URL.createObjectURL(blob);
  const anker = document.createElement("a");
  anker.href = url;
  anker.download = dateiname;
  anker.click();
  URL.revokeObjectURL(url);
}
