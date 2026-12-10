# GlowCube – Client für Minecraft 26.4 (Fabric)

Clientseitiger Werkzeugkasten (X-Ray, ESP, ClickGUI, HUDs, Agenten, Karte …) für
**Minecraft 26.4** mit Fabric. Dazu das Server-Plugin **AdminField** für Paper 26.4.

## Stand

| Teil | Stand |
|---|---|
| GlowCube 1.1.0 | von 26.3 auf 26.4 portiert, alle 110 Module im Spiel getestet (0 Fehler), alle 27 Mixins greifen |
| Extras: Christmas Pack | Schalter im Bereich „Kein Hack“ → Kategorie „Extras“; lädt wie ein Ressourcenpaket, kein Neustart |
| Extras: Punchy | Schalter lädt Punchy von Modrinth (Prüfsumme wird kontrolliert), kleiner Ladescreen, danach Neustart |
| AdminField 2.11.0 | `plugin/AdminField-26.4.jar`, gegen Paper-API 26.4 geprüft, mit Matrix-Kanal für den Matrix-Hack |
| Matrix-Hack | Bereich „Hacks“ → Kategorie „Exploits“; nur mit echten Admin-Rechten (siehe unten) |

### Was beim Port auf 26.4 geändert wurde
* 14 API-Änderungen angepasst (u. a. neues Block-Sound-System, `KeyEvent`, HUD-API, `VerticalAnchor.Context`,
  `ChunkAccess.getBiome`, `Mth.clamp` → `Math.clamp`).
* **Wichtiger Fix:** In 26.4 hat `Screen.extractRenderState` keine Maus-/Tick-Parameter mehr. Ohne Anpassung
  bleiben ClickGUI, Blocklisten- und Textlisten-Fenster leer, ohne Compilerfehler.
* Veralteter Timer-Hook (`advanceTime`) entfernt, Mixins auf `JAVA_25` gestellt.
* Tastencodes: Minecraft nutzt seit 26.3 SDL-Scancodes. Ein paar Stellen nutzten noch alte GLFW-Codes
  (ESC/Enter/Rücktaste in Such- und Listenfenstern, Weltkarte-Taste U, Freelook-Taste, Pfeiltasten bei
  InventoryMove). Korrigiert, alte Belegungen in der Konfiguration werden beim Laden umgerechnet.

## Matrix-Hack

Friert die ganze Welt ein und öffnet eine Karte der Welt von oben. Der Mauszeiger ist das Werkzeug
(standardmäßig ein Schwert); bei jedem Klick erscheint das Schwert kurz im Spiel und schlägt genau an der Stelle zu.
Alle Online-Spieler sind auf der Karte und in der Liste rechts zu sehen, egal in welcher Dimension oder Höhle.

| Taste | Werkzeug |
|---|---|
| 1 | Schwert – trifft die Stelle bzw. den angeklickten Spieler; **Shift-Klick** tötet sofort |
| 2 | Block – setzt eine Schicht Blöcke (Block aus der Hand oder **B** für die Palette) |
| 3 | TNT – Explosion (Stärke = Wucht, max. 20) |
| 4 | Abtragen – entfernt den ganzen Berg im Radius |
| 5 | Anheben – hebt Blöcke in die Luft (Radius max. 10) |
| 6 | Blitz |
| 7 | Teleport – dich selbst an die Stelle |
| 8 | Holen – angeklickten Spieler zu dir holen |

Weitere Tasten: **F** Welt einfrieren/fortsetzen, **D** Dimension wechseln, **C** auf dich zentrieren,
**[ ]** Radius, **− +** Stärke, Mausrad Zoom, rechte Maustaste ziehen = verschieben, Klick auf einen Namen in
der Liste springt zu dem Spieler, **Esc** schließt die Matrix (die Welt läuft dann weiter).

**Rechte** – der Server prüft jede einzelne Aktion:
* Eigene Welt / LAN-Welt: Cheats an bzw. OP (Gamemaster-Rechte). Funktioniert auch für LAN-Gäste mit GlowCube, wenn
  sie dort OP sind.
* Server: Das Plugin **AdminField** (ab 2.11.0) muss installiert sein, und man braucht **OP und** die Berechtigung
  `adminfield.matrix` (Standard: alle OPs).
* Überall sonst meldet der Hack „braucht Admin“ und tut nichts.

Solange die Matrix offen ist, ist der Admin unverwundbar; beim Schließen wird alles zurückgestellt.

## Bauen

Voraussetzung: JDK 25.

```bash
./gradlew build
```

Die Jar liegt danach in `build/libs/`.

### Christmas Pack
Die Texturen des Christmas Packs (by Futureazoo) sind **nicht** in diesem öffentlichen Repo, weil sie nicht von uns
stammen. Zum Bauen den Inhalt von `ChristmasPack_26.3_v3.3.zip` (Ordner `assets/`, `pack.png`, `credits.txt`) nach
`src/main/resources/resourcepacks/christmas_pack/` kopieren. Die `pack.mcmeta` dort ist schon für 26.4 angepasst.
Ohne die Texturen baut der Client trotzdem, das Paket ist dann nur leer.

Im Paket wurden für 26.4 drei Modelle korrigiert:
* `models/item/template_shulker_box.json`: veralteten Verweis auf `builtin/entity` entfernt
* `models/block/lily_pad/floe.json` und `floe_2.json`: fehlende `particle`-Textur ergänzt

## Testen

Ein automatischer Selbsttest (Fabric Client-Gametest) startet Minecraft, erzeugt eine Testwelt, schaltet jedes Modul
an und aus, testet Christmas Pack, Punchy und den Matrix-Hack (alle Werkzeuge, Einfrieren, Verweigern ohne Rechte)
und macht Screenshots:

```bash
./gradlew runClientGameTest
```

Die Screenshots liegen in `build/run/clientGameTest/screenshots/`.

## Download

* Client 26.4: [glowcube-1.1.0+26.4.jar](https://github.com/tonisagmeister11-design/hacking-client/raw/main/download/glowcube-1.1.0%2B26.4.jar)
* Client 26.3: [glowcube-1.1.0+26.3.jar](https://github.com/tonisagmeister11-design/hacking-client/raw/main/download/glowcube-1.1.0%2B26.3.jar)
* Server-Plugin 26.4: [AdminField-26.4.jar](https://github.com/tonisagmeister11-design/hacking-client/raw/main/download/AdminField-26.4.jar)
* Server-Plugin 26.3: [AdminField-26.3.jar](https://github.com/tonisagmeister11-design/hacking-client/raw/main/download/AdminField-26.3.jar)

## Installation (Spieler)

1. Fabric Loader für Minecraft 26.4 (für Punchy mindestens 0.20.1)
2. Fabric API für 26.4
3. GlowCube-Jar in den `mods`-Ordner

Christmas Pack und Punchy muss man nicht extra installieren.

## Server-Plugin

`plugin/AdminField-26.4.jar` in den `plugins`-Ordner eines Paper-26.4-Servers legen. Der Quellcode des
Matrix-Kanals liegt in `plugin/src/`.
