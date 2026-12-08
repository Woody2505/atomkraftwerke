# Atomkraftwerke

**Eine Fabric-Mod für Minecraft Java Edition, die die Funktionsweise eines Druckwasserreaktors interaktiv und didaktisch vereinfacht simuliert.**

![Status](https://img.shields.io/badge/Status-MVP%20fertig-brightgreen)
![Minecraft](https://img.shields.io/badge/Minecraft-26.1.2-green)
![Loader](https://img.shields.io/badge/Loader-Fabric-blue)
![Java](https://img.shields.io/badge/Java-25-orange)
![Lizenz](https://img.shields.io/badge/Lizenz-MIT-blue)

> [!NOTE]
> **MVP abgeschlossen (M0–M6).** Simulationskern, Anlage, Monitore, Leitwarte, Multiplayer-Grundlage und didaktische Demo sind umgesetzt. Details und Bedienung: [docs/umsetzung.md](docs/umsetzung.md).

---

## Einführung

**Atomkraftwerke** ist eine eigenständige Minecraft-Mod, die ein Kernkraftwerk mit **Druckwasserreaktor (DWR, englisch Pressurized Water Reactor, PWR)** als begehbare, bedienbare Anlage in die Minecraft-Welt bringt. Spieler können eine moderne Leitwarte betreten, auf physischen Bildschirmen den Zustand von Reaktor, Kühlkreisläufen und Generator verfolgen und über Bedienkonsolen in den Betrieb eingreifen, etwa durch das Einfahren der Steuerstäbe oder eine Notabschaltung.

Die Mod entsteht im Rahmen eines **Chemie-Schulprojekts der 9. Klasse** und begleitet ein Minecraft-Video von etwa 2–6 Minuten Länge. Ziel ist es, die Energieumwandlung von der Kernspaltung bis zur elektrischen Energie anschaulich und fachlich korrekt zu erklären.

> [!IMPORTANT]
> Die Simulation ist ein **didaktisches Modell**. Sie ist **kein** ingenieurwissenschaftlich validierter Reaktorsimulator und enthält **keine** realen Bedienungsanleitungen. Alle Zahlenwerte in der Mod sind vereinfacht oder illustrativ.

## Technologie-Stack

| Bereich | Technologie | Stand |
|---|---|---|
| Spiel | Minecraft Java Edition | **26.1.2** |
| Mod-Loader | Fabric Loader | **0.20.1** |
| Schnittstelle | Fabric API | **0.155.3+26.1.2** |
| Sprache | Java | **25** (offizielle Mojang-Mappings) |
| Build | Gradle (mit Fabric Loom) | Gradle **9.8.0**, Loom **1.19.6** |
| 3D-Modelle | Blockbench / einfache JSON-Modelle | enthalten |
| Entwicklung | Claude Code mit Claude Opus 5.5 | – |

Die Mod hat **keine verpflichtenden Abhängigkeiten** zu anderen Gameplay- oder Technik-Mods. Texturen und Modelle sind in der Mod enthalten.

## Funktionen

| Bereich | Beschreibung |
|---|---|
| Reaktorsimulation | Kernspaltung, Steuerstäbe, Neutronenfluss, Leistung, Temperatur, Nachzerfallswärme |
| Drei Wasserkreisläufe | Primär-, Sekundär- und Kühlkreislauf, thermisch gekoppelt |
| Energieumwandlung | Kernenergie → Wärme → mechanisch → elektrisch |
| Physische Bildschirme | 7 Monitor-Typen, World-Space-Rendering, Monitorwände |
| Leitwarte | Bedienpulte: Steuerstäbe, Pumpen, Notabschaltung, Alarmquittierung |
| Alarme | `NORMAL` … `SHUTDOWN`, Anzeige auf Monitoren, Hinweis-Sound bei kritisch |
| Störfallszenarien | Pumpenausfall, Temperaturanstieg, Notabschaltung, Nachkühlung |
| Multiblock | Reaktordruckbehälter mit Strukturerkennung |
| Multiplayer | Serverautoritativ, Speicherung, Reichweiten-Sync, Ratenbegrenzung |

### Bildschirmtypen

1. Reaktorübersicht  
2. Reaktorkernüberwachung  
3. Primärkreislauf  
4. Sekundärkreislauf  
5. Turbine und Generator  
6. Alarm- und Warnungsübersicht  
7. Stromerzeugung  

## Roadmap

| Meilenstein | Inhalt | Status |
|---|---|---|
| **M0** – Projektgrundlage | Fabric-Projekt, Registrierungen | erledigt |
| **M1** – Simulationskern | Physik, Alarme, Szenarien | erledigt |
| **M2** – Physische Maschinen | Blöcke, Multiblock | erledigt |
| **M3** – Bildschirm-Rendering | Monitore, Layouts | erledigt |
| **M4** – Leitwarte | Bedienpulte, Interaktion | erledigt |
| **M5** – Multiplayer | Sync, Persistenz, Ratenlimit | erledigt |
| **M6** – Fertigstellung | Doku, Demo, Alarmton, Video-Basis | erledigt |

## Schnellstart (Entwickler)

```bash
git clone https://github.com/Woody2505/atomkraftwerke.git
cd atomkraftwerke
./gradlew build
./gradlew runClient
```

Im Spiel: `/akw demo` baut die Demonstrationsanlage. Bedienung über die Pulte in der Leitwarte oder `/akw …` (siehe [docs/umsetzung.md](docs/umsetzung.md)).

## Entwicklungsstatus

| Punkt | Stand |
|---|---|
| Projektdokumentation | aktuell (M0–M6) |
| Fabric-Projekt | baut, Unit-Tests, Client-Gametest |
| Quellcode | Simulation, Blöcke, Monitore, Leitwarte, Multiplayer |
| Assets | Texturen und Modelle; Alarmton über Vanilla-Sounds |
| Veröffentlichung | noch kein öffentliches Release (JAR lokal per `./gradlew build`) |
| Minecraft-/Fabric-Version | **26.1.2** |

## Lizenz

Dieses Projekt steht unter der [MIT-Lizenz](LICENSE).

## Schulischer und didaktischer Zweck

Diese Mod dient **ausschließlich der schulischen Erklärung** der Funktionsweise eines Kernkraftwerks. Sie vereinfacht reale Vorgänge stark und ersetzt weder Fachliteratur noch reale Reaktorsimulatoren. Sie vermittelt **keine** Anleitungen zum Betrieb realer Anlagen.

## Dokumentation

- [docs/umsetzung.md](docs/umsetzung.md) – was umgesetzt ist und wie man bedient  
- [docs/project.md](docs/project.md) – vollständige technische Spezifikation  
