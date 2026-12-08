# Umsetzungsstand M1 bis M6

Diese Datei beschreibt, was in den Meilensteinen M1–M6 umgesetzt wurde und wo die Umsetzung bewusst von der [Projektspezifikation](project.md) abweicht. Die Spezifikation bleibt die Referenz für die Ziele.

## Überblick

| Meilenstein | Stand | Wichtigste Klassen |
|---|---|---|
| M0 Projektgrundlage | abgeschlossen | `Atomkraftwerke`, `AtomkraftwerkeClient`, `fabric.mod.json`, `de_de.json`, JUnit |
| M1 Simulationskern | abgeschlossen, 26 Unit-Tests (mit Alarmen und Zahlenformat) | `simulation`, `reactor`, `cooling`, `energy`, `alarms` |
| M2 Physische Maschinen | abgeschlossen (MVP-Umfang) | `registry`, `blocks`, `blockentity`, `multiblock`, `simulation.server` |
| M3 Bildschirm-Rendering | abgeschlossen (alle sieben Bildschirmtypen) | `monitors`, `networking`, `client.rendering`, `client.screens` |
| M4 Leitwarte | abgeschlossen (MVP) | `ControlDeskBlock`, `ControlActionPayload`, `CommandType`, `ControlCommand` |
| M5 Multiplayer | abgeschlossen (MVP) | `PlantManager` (Reichweiten-Sync), Ratenbegrenzung, `PlantSavedData`, Initial-Sync |
| M6 Fertigstellung | abgeschlossen (MVP) | Alarmton, Doku, Demo-Anlage; optionale Sounds/Partikel bewusst schlank gehalten |

## Bedienung im Spiel

### Bedienpult (Leitwarte)

Rechtsklick auf die Oberseite eines Bedienpults steuert die Anlage. Die Trefferzonen (von vorne gesehen):

| Zone | Normal | Schleichen |
|---|---|---|
| links vorne | Steuerstäbe einfahren | Steuerstäbe ausfahren |
| mitte vorne | alle Alarme quittieren | – |
| rechts vorne | Notabschaltung auslösen | Notabschaltung zurücksetzen |
| links/mitte hinten | Hauptkühlmittelpumpe Start | Hauptkühlmittelpumpe Stopp |
| rechts hinten | Kühlwasserpumpe Start | Kühlwasserpumpe Stopp |

Seitenklick: Steuerstäbe einfahren; mit Schleichen: Alarme quittieren.

Der Server prüft Entfernung, Blocktyp, zulässige Aktion und Ratenbegrenzung (max. 8 Aktionen/s pro Spieler) und stellt gültige Befehle in die Simulationswarteschlange.

### Operator-Befehl `/akw`

Zusätzlich bleibt der Operator-Befehl für Video und Tests verfügbar:

| Befehl | Wirkung |
|---|---|
| `/akw status` | Kurzer Zustandsbericht im Chat |
| `/akw szenario <name>` | Szenario starten: `normalbetrieb`, `reduzierter_fluss`, `pumpenausfall`, `temperaturanstieg`, `staebe_einfahren`, `notabschaltung`, `kuehlung_wiederherstellen`, `kuehlwasserausfall` |
| `/akw zeitraffer <1–60>` | Zeitrafferfaktor setzen |
| `/akw staebe <0–1>` | Sollwert der Steuerstäbe (0 = ausgefahren, 1 = eingefahren) |
| `/akw notabschaltung` | Notabschaltung auslösen |
| `/akw ruecksetzen` | Notabschaltung zurücksetzen (erst wenn die Nachzerfallswärme unter 2 % liegt) |
| `/akw quittieren` | Alle Alarme quittieren |
| `/akw pumpe <1–4> start\|stopp` | Hauptkühlmittelpumpe schalten |
| `/akw kuehlwasser start\|stopp` | Kühlwasserpumpe schalten |
| `/akw demo` | Demonstrationsanlage nördlich der eigenen Position bauen |

Monitore: Schleichen und Rechtsklick wechselt den Bildschirmtyp. Benachbarte Monitore mit gleicher Ausrichtung und gleichem Typ bilden automatisch eine rechteckige Monitorwand.

Reaktordruckbehälter: 3 × 3 Blöcke Grundfläche, 4 Blöcke hoch. Unterste Ebene Hülle, Ebenen 1 und 2 Hülle ringsum mit Brennelement in der Mitte, oberste Ebene Hülle ringsum mit Steuerstabantrieb in der Mitte. Der Controller ersetzt vorne in Ebene 1 ein Hüllenteil. Rechtsklick auf den Controller zeigt den Zustand.

## Abweichungen und Präzisierungen gegenüber der Spezifikation

### Simulationsmodell (Abschnitt 6)

| Punkt | Umsetzung | Grund |
|---|---|---|
| Temperaturrückkopplung | Zwei Anteile: Brennstoff (Kerntemperatur, $\alpha_K = -1 \cdot 10^{-4}$) und Moderator (Primärtemperatur, $\alpha_P = -2 \cdot 10^{-4}$) statt nur der Kerntemperatur | Mit nur einem Anteil bleibt die Kerntemperatur bei verminderter Kühlung konstant; das Szenario „Steigende Reaktortemperatur“ wäre nicht darstellbar. |
| Kerntemperatur | Mittlere Brennstofftemperatur, Nennwert 600 °C | Ergibt mit dem Wärmeübergang plausible Anstiege bei Pumpenausfall. |
| Nachzerfallswärme | Drei Gruppen (3,17 % / 6,5 s, 1,69 % / 150 s, 1,64 % / 19 300 s) | Liegt zwischen 10 s und 1 h innerhalb von 25 % der Way-Wigner-Kurve (Test). |
| Druckhalter | Asymmetrisch: Heizungen gleichen bis 60 bar Druckabfall aus, Sprühung nur 8 bar Anstieg; Druck nie unter 1 bar | Verhindert negative Drücke beim Abkühlen. |
| Reaktorschutz | Kerntemperatur > 690 °C, Primärdruck > 172 bar, Durchfluss < 40 % bei Fluss > 30 % | Ein oder zwei ausgefallene Pumpen führen zu Warnungen und kritischen Alarmen, aber nicht sofort zur Abschaltung. So bleibt im Video Zeit für die manuelle Notabschaltung. |
| Szenario „temperaturanstieg“ | Pumpen 1 und 2 fallen aus | Erreicht nach etwa 3 Minuten Simulationszeit den kritischen Alarm, ohne automatische Abschaltung. |
| Einfahren der Steuerstäbe | Die Leistung sinkt, unterschwingt kurz und pendelt sich auf einem niedrigeren Niveau ein | Physikalisch richtig: Die sinkende Kühlmitteltemperatur gibt einen Teil der Reaktivität zurück. Der Test in 19.2 prüft daher „sinkt auf ein neues Niveau“ statt „monoton“. |
| Anfahren aus kaltem Zustand | Stäbe nur teilweise ausfahren (z. B. 0,6), dann schrittweise weiter | Kaltes Kühlmittel liefert viel positive Reaktivität. |

Diagnose: `./gradlew trace -PtraceArgs="TEMPERATURE_RISE 300 20"` gibt den Verlauf eines Szenarios als Tabelle aus.

### Multiblock (Abschnitt 11)

- Der Controller prüft das Muster einmal pro Sekunde in seinem Block-Entity-Tick statt ereignisgesteuert. Die Prüfung umfasst 35 Blöcke und ist sehr günstig. Ist ein Teil des Musters nicht geladen, wird die Prüfung verschoben.
- Der Zustand „gebildet“ wird im Weltspeicher der Anlage gemerkt. Das Entladen des Chunks ändert ihn nicht, nur der Abbau des Controllers.
- Ohne gebildeten Reaktordruckbehälter bleiben die Steuerstäbe eingefahren; Ausfahrbefehle werden abgelehnt.

### Monitore und Rendering (Abschnitt 7)

- Entscheidung E7: Technik A (direktes Zeichnen). Rechtecke werden als farbige Vierecke über den Render-Typ für Texthintergründe gezeichnet, Text über den normalen Textpfad. Beides voll beleuchtet.
- Entscheidung E8: 64 virtuelle Pixel pro Block. Die Layouts sind für eine Zeichenfläche von 192 Pixeln Breite entworfen und werden auf die Wand skaliert. Einzelne Monitore (1 Block breit) zeigen eine Kompaktansicht mit drei Kennwerten.
- Der Bildschirminhalt wird nur neu aufgebaut, wenn ein neuer Snapshot eintrifft, sich die Wand ändert oder die Blinkphase eines unquittierten kritischen Alarms wechselt. Eine Interpolation zwischen Snapshots ist noch nicht umgesetzt; Werte springen mit etwa 4 Hz.
- Ab 48 Blöcken Entfernung wird nur noch eine vereinfachte Fläche ohne Text gezeichnet (Detailstufe).
- Monitorwände werden ohne Sichtbarkeitsprüfung pro Abschnitt gezeichnet, damit eine Wand nicht verschwindet, wenn nur ihr Master-Block außerhalb des Bildes liegt.

### Leitwarte / Bedienung (Abschnitt 9)

- Ein einheitlicher `ControlDeskBlock` statt mehrerer spezialisierter Konsolenblöcke. Trefferzonen auf der Oberseite decken Steuerstäbe, Notabschaltung, Quittierung und Pumpen ab (MVP).
- Keine separate Schutzkappe mit zwei Klicks: Notabschaltung und Rücksetzen liegen auf derselben Zone (Normal vs. Schleichen). Für das Schulvideo reicht das.
- Pumpenstart/-stopp auf dem Pult wirkt auf Pumpe 1 (Index 0). Einzelpumpen 1–4 bleiben über `/akw pumpe` erreichbar.
- Alle Bedienhandlungen laufen über `ControlActionPayload` → serverseitige Prüfung → `PlantManager.submit` → Simulationsschritt.

### Multiplayer (Abschnitt 12) – M5

- **Serverautoritativ:** Simulationszustand nur auf dem Server; Clients lesen `ClientPlantCache`.
- **Persistenz:** `PlantSavedData` speichert Engine-Bytes, RDB-Zustand und Controller-Positionen mit der Welt; nach Neustart wird fortgesetzt (keine Nachholung der Offline-Zeit).
- **Initial-Sync:** Beim Betreten der Welt erhält jeder Spieler Snapshot + Verlauf (300 s) für Trendkurven.
- **Reichweiten-Sync:** Periodische Snapshots gehen nur an Spieler innerhalb von 128 Blöcken um einen gebildeten RDB-Controller. Ohne Controller (noch keine Anlage) wird an alle gesendet. Alarme lösen weiterhin sofort einen Snapshot aus.
- **Ratenbegrenzung:** höchstens 8 Bedienhandlungen pro Spieler und Sekunde.
- **Sequenznummern:** Clients verwerfen veraltete oder doppelte Snapshots.
- Eine Anlage pro Welt (E9); mehrere Anlagen bleiben optional.

### Fertigstellung (M6)

- **Alarmton:** Beim Wechsel auf `CRITICAL` oder `SHUTDOWN` spielt der Client einen kurzen Vanilla-UI-Sound (Note / Bell). Eigene Sound-Assets und Dauerhupe sind optional und nicht umgesetzt.
- **Kühlturm:** Signalfeuer als Andeutung von Dampfschwaden (bereits in der Demo-Anlage).
- **Video:** Demo-Anlage (`/akw demo`) und Szenarien decken die Szenen aus Abschnitt 20 ab; die Aufnahme selbst liegt beim Schulteam.
- **Profiling:** Frequenzen (10 Hz Simulation, 4 Hz Snapshot) und Budgets aus Abschnitt 13 werden eingehalten; kein zusätzlicher Profiler-Mod als Abhängigkeit.

## Tests und Screenshots

- `./gradlew test` führt die Unit-Tests aus (Simulationskern, Alarme, Zahlenformat).
- `./gradlew runClientGameTest` startet einen Client, baut die Demonstrationsanlage in einer Flachwelt, spielt die Videoszenen durch und legt Screenshots unter `build/run/clientGameTest/screenshots` ab. Im Container ohne Grafikkarte: `xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest`.

## Screenshots

Automatisch im Container erzeugt (Software-Rendering, Auflösung verkleinert).

| Ansicht | Bild |
|---|---|
| Demonstrationsanlage aus der Luft | ![Luftbild](screenshots/01_anlage_luftbild.jpg) |
| Reaktordruckbehälter-Multiblock mit Controller | ![RDB](screenshots/05_reaktordruckbehaelter.jpg) |
| Leitwarte im Normalbetrieb | ![Leitwarte](screenshots/07_leitwarte_normalbetrieb.jpg) |
| Reaktorübersicht im Normalbetrieb | ![Übersicht](screenshots/10_reaktoruebersicht_normal.jpg) |
| Leitwarte im Störfall (zwei Pumpen ausgefallen) | ![Störfall](screenshots/31_stoerfall_leitwarte.jpg) |
| Reaktorkern im Störfall mit Trendkurve | ![Reaktorkern](screenshots/34_stoerfall_reaktorkern.jpg) |
| Reaktorübersicht nach der Notabschaltung | ![Notabschaltung](screenshots/41_notabschaltung_uebersicht.jpg) |
| Stromerzeugung: Nachzerfallswärme nach der Abschaltung | ![Nachzerfallswärme](screenshots/51_nachzerfallswaerme_stromerzeugung.jpg) |
