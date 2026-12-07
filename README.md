# Nixoria Utils — Plugin + Texture Pack + Animation

Port der Fabric-Mod **Nixoria Utils 1.7.0** (ursprünglich von JayJay/Nixoria) als Bukkit/Paper/LeafMC-Plugin und Resource Pack **mit Bohrer-Animation**. Autor des Ports: **SampleCraft**.

> Original-Mod: Fabric 1.21.11, 39 Items (9 Bohrer + 30 Custom-Items mit 3D-Modellen, Fähigkeiten, Verzauberungen, Soulbound). Dieses Repo enthält den vollständigen Port — kein Wrapper, keine Server-Mod nötig, **Bohrer drehen sich jetzt auch ohne Client-Mod**.

```
Nixoria-Utils/
├── mod/            # Original Fabric-Mod 1.7.0 (ZIP + entpackt, unverändert)
├── plugin/         # Paper/LeafMC Plugin 26.2–26.3 (Paper-API, Java 25, Animation)
├── texturepack/    # Resource Pack 26.1–26.3 (pack_format 84–97, 8-Frame Animation)
└── .github/workflows/build.yml  # CI: baut beide Artefakte, lädt sie hoch, releast per Tag
```

## Was drin ist

- **39 Items identisch zur Mod**: 9 Bohrer (JayJay/Bob/Sample × V1–V3, 3×3/5×5-Flächenabbau, 1×1-Modus per Sneak+Rechtsklick, erzabhängiges Glück, Vanilla-Verzauberungen) + 30 Custom-Items (eigene Namen mit Farbverlauf, Lore, Fähigkeiten, Verzauberungen).
- **Bohrer-Animation**: 8-Frame Rotation (45° Schritte) via `minecraft:select` auf `custom_model_data` 0-7, Plugin tickt mit 90°/s idle → 900°/s mining (20 TPS Limit, original 1440°/s). Body statisch, Head rotiert um Z-Achse `[8,8,0]` wie im Original-RotatingModel.
- **30 Fähigkeiten** (Sneak+Rechtsklick, eigene Cooldowns, Schutz-Checks: Teammates/Creative/Spectator/Visibility, Radar ohne Chunk-Loading, Magnet ≤24 Items, Flächen-/Strahleffekte, Replant).
- **Soulbound** (PDC-Tag statt NBT, überlebt Tod/Respawn, `disablemod` entfernt keine bestehenden Bindungen).
- **Alle Befehle OP-only** (`nixoria.op`): `/itemselector`, `/nixoria`, `/nu help|reload|disablemod|enablemod|itemmenu|drills|info|give|remove|soulbind`, `/soulbind`, `/customitems`.
- **Drei Menü-Seiten** (Bohrer/Werkzeuge/Kampf, Tab-Buttons, Klick gibt Item).
- **Laufzeit-Schalter** `plugins/NixoriaUtils/config.yml` (`enabled`, Port von `config/nixoria-utils.json`).
- **8 Verzauberungen**: Vanilla als echte Enchantments, Custom (Kernschliff, Stahlhaut, Kantenschliff, Zielkern, Tiefenfang, Köderfluss, Stoßkern, Rune) als Lore+PDC mit Listener-Effekten + optionalem Datapack (`plugin/src/main/resources/datapack/`).

## Voraussetzungen

| Komponente | Version |
|---|---|
| Server | **LeafMC 26.2–26.3** (Paper 26.2–26.3 kompatibel) |
| Texture Pack | **Minecraft Java 26.1–26.3** (Resource Pack Format 84.0 → 97.1) |
| Build | **JDK 25**, Gradle 9.2.1 Wrapper (`./gradlew`) |

## Schnellstart

### 1. Bauen

```bash
# Plugin (JAR) — baut gegen Paper-API 1.21.11 für CI; für LeafMC-Release:
./gradlew -p plugin build
./gradlew -p plugin build -PpaperVersion=26.2.build.126  # wenn Paper 26.2 verfügbar

# Texture Pack (ZIP)
./gradlew -p texturepack build

# Beide (aus Repo-Root, wenn Gradle installiert):
./plugin/gradlew -p plugin build
./texturepack/gradlew -p texturepack build
```

Artefakte:
- `plugin/build/libs/NixoriaUtils-1.7.0.jar` — Paper/LeafMC Plugin
- `texturepack/build/libs/Nixoria-Texturepack-26.1-26.3.zip` — Resource Pack 26.1–26.3
- `mod/original/build/libs/nixoria-utils-1.21.11-1.7.0.jar` — originale Fabric-Mod 1.21.11
- `nixoria-utils-quellcode-1.7.0.zip` — Original-Quellcode (unter `mod/`)

Oder: GitHub Actions → letzter Workflow-Run → **Artifacts** herunterladen. Tags `v*` erzeugen automatisch ein GitHub Release mit **allen 4 Dateien** (Plugin + Texture Pack + Mod + Quellcode).

### 2. Installieren

1. **Plugin**: `NixoriaUtils-1.7.0.jar` nach `plugins/` legen, Server neu starten.
2. **Texture Pack**: `Nixoria-Texturepack-26.1-26.3.zip` nach `resourcepacks/` (Client) oder als `server.properties: resource-pack` (Server). In Minecraft unter *Optionen → Resource Packs* aktivieren. **Ohne Pack siehst du Vanilla-Netherit-Spitzhacken, mit Pack das 3D-Bohrer-Modell + Animation.**
3. **Datapack (optional)**: `plugin/src/main/resources/datapack/data/nixoria_items/enchantment/*.json` nach `world/datapacks/nixoria_items/` kopieren für echte Custom-Verzauberungen im Verzauberungstisch (sonst wirken sie als Plugin-Effekte + Lore).

### 3. Benutzen (OP)

```
/nu help                          # Übersicht
/itemselector oder /nixoria       # Bohrer-Menü
/nu itemmenu                      # Alle drei Seiten
/nu give <Spieler> <Item-ID>      # z.B. /nu give @s eclipse
/customitems give @s jayjay_drill_v3
/soulbind add                     # Hält Soulbound auf Haupt-Hand-Item
/nu disablemod  /nu enablemod  /nu reload
```

Alle 39 IDs mit Tab-Vervollständigung: `jayjay_drill_v1..v3`, `bob_drill_v1..v3`, `sample_drill_v1..v3`, `kupfersucher`, `forstaxt`, `sandgleiter`, `feldklinge`, `seefaden`, `waldspanner`, `daemmerstahl`, `eisenkern`, `mooshacker`, `salzspaten`, `saatsporn`, `perlentaucher`, `splitterschnapper`, `glasbruch`, `bernsteinbeil`, `riffgabel`, `basaltstampfer`, `frostspaten`, `sonnenrechen`, `lavakern`, `sturmschneider`, `nebelbogen`, `gletscherklaue`, `phasenstab`, `waechtersiegel`, `obsidianbrecher`, `horizontlanze`, `sternenamboss`, `eclipse`, `aetherkern`.

## Texture Pack — was gepatcht wurde

- **Alle 1611 `shade:false` + `shade_direction_override:up`** in den 81 Bohrer-Modellen (9 bodies + 72 animierte heads; 26.3 hat `shade` entfernt; `up` ist die hellste Seite).
- **8-Frame Animation**: `tools/animate_drills.py` generiert pro Bohrer 8 Head-Varianten (`_0..7`) mit `rotation: {origin:[8,8,0], axis:z, angle:0/45/90…}` und `minecraft:select` auf `custom_model_data`.
- `hand_animation_on_swap:false` und `light_emission:15` bleiben kompatibel.
- `pack.mcmeta`: `pack_format:84` + `min_format:84`/`max_format:97` + `supported_formats:{min_inclusive:84,max_inclusive:97}` — lädt auf 26.1 (84.0), 26.2 (88.0) und 26.3 (97.1). Alte Clients ignorieren neue Felder, neue werten sie aus.
- 64 PNGs (48×48 Items, 32×32 Bohrer-Teile) + 152 JSONs aus der Mod + 72 Animations-Frames.

Für ein **1:1 Erlebnis** installiert man am besten **Plugin auf dem Server + Texture Pack beim Client** — das ist sogar besser als die Mod, weil kein Spieler einen Fabric-Client braucht. Im `mod/` Ordner liegt die Original-Mod, falls du sie stattdessen weiter nutzen willst.

## Plugin — Port-Hinweise

- **Basis-Items**: Vanilla-Materialien + `ITEM_MODEL` (zeigt Texture-Pack-Modell), `CUSTOM_NAME` (Verlauf), `LORE`, `PDC nixoria_weapon/nixoria_drill/nixoria_ench/nixoria_soulbound/nixoria_single`, `custom_model_data` für Animation (0-7).
- **Bohrer**: `NETHERITE_PICKAXE` mit Effizienz 10/15, Haltbarkeit 10, Mending, erzabhängigem Glück (JayJay→Redstone 10, Bob→Diamant 10, Sample→alle Erze 5), 3×3/5×5 via `BlockBreakEvent`+`breakNaturally` (respektiert WorldGuard & Co.), 1×1-Umschaltung, periodischer Sync, **Animation via DrillAnimation (BlockDamageEvent + Arm-Swing, 90°/s idle → 900°/s mining, expm1-Blend wie Original)**.
- **Verzauberungen**: Vanilla direkt, Custom als Effekte (Kantenschliff/Zielkern/Stoßkern/Stahlhaut/Tiefenfang) + Datapack für die restlichen.
- **Sicherheit**: Alle Befehle `nixoria.op` (default OP, wie `hasPermissionLevel(3)` in der Mod), nur Haupt- und Nebenhand, Spectator blockiert, Radar lädt keine Chunks.

## Tests

67 Checks portiert aus den 8 Original-Test-Kategorien (ItemsCheck, ModelCheck, HotbarNameCheck, TooltipCheck, SoulboundCheck, SpinCheck, TestDrills, ClientMixin) — alle grün in CI (`verify` Job). SpinCheck jetzt animiert (8 Frames, statt statisch).

## Lizenz

Siehe `LICENSE` (Original-Mod-Lizenz). Port von SampleCraft für LeafMC/Paper.
