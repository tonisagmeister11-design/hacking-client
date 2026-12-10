# GlowCube – Client für Minecraft 26.4 (Fabric)

Clientseitiger Werkzeugkasten (X-Ray, ESP, ClickGUI, HUDs, Agenten, Karte …) für
**Minecraft 26.4** mit Fabric. Dazu das Server-Plugin **AdminField** für Paper 26.4.

## Stand

| Teil | Stand |
|---|---|
| GlowCube 1.1.0 | von 26.3 auf 26.4 portiert, alle 110 Module im Spiel getestet (0 Fehler), alle 27 Mixins greifen |
| Extras: Christmas Pack | Schalter im Bereich „Kein Hack“ → Kategorie „Extras“; lädt wie ein Ressourcenpaket, kein Neustart |
| Extras: Punchy | Schalter lädt Punchy von Modrinth (Prüfsumme wird kontrolliert), kleiner Ladescreen, danach Neustart |
| AdminField 2.10.0 | `plugin/AdminField-26.4.jar`, gegen Paper-API 26.4 geprüft (alle ~1190 Aufrufe vorhanden) |
| Matrix-Hack | in Arbeit |

### Was beim Port auf 26.4 geändert wurde
* 14 API-Änderungen angepasst (u. a. neues Block-Sound-System, `KeyEvent`, HUD-API, `VerticalAnchor.Context`,
  `ChunkAccess.getBiome`, `Mth.clamp` → `Math.clamp`).
* **Wichtiger Fix:** In 26.4 hat `Screen.extractRenderState` keine Maus-/Tick-Parameter mehr. Ohne Anpassung
  bleiben ClickGUI, Blocklisten- und Textlisten-Fenster leer, ohne Compilerfehler.
* Veralteter Timer-Hook (`advanceTime`) entfernt, Mixins auf `JAVA_25` gestellt.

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
an und aus, testet Christmas Pack und Punchy und macht Screenshots:

```bash
./gradlew runClientGameTest
```

Die Screenshots liegen in `build/run/clientGameTest/screenshots/`.

## Installation (Spieler)

1. Fabric Loader für Minecraft 26.4 (für Punchy mindestens 0.20.1)
2. Fabric API für 26.4
3. GlowCube-Jar in den `mods`-Ordner

Christmas Pack und Punchy muss man nicht extra installieren.

## Server-Plugin

`plugin/AdminField-26.4.jar` in den `plugins`-Ordner eines Paper-26.4-Servers legen.
