# Nixoria Utils — Plugin + Texture Pack

Port der Fabric-Mod **Nixoria Utils 1.7.0** (ursprünglich von JayJay/Nixoria) als Bukkit/Paper/LeafMC-Plugin und Resource Pack. Autor des Ports: **SampleCraft**.

> Original-Mod: Fabric 1.21.11, 39 Items (9 Bohrer + 30 Custom-Items mit 3D-Modellen, Fähigkeiten, Verzauberungen, Soulbound). Dieses Repo enthält den vollständigen Port — kein Wrapper, keine Server-Mod nötig.

```
Nixoria-Utils/
├── mod/            # Original Fabric-Mod 1.7.0 (ZIP + entpackt, unverändert)
├── plugin/         # Paper/LeafMC Plugin 26.2–26.3 (Paper-API, Java 25)
├── texturepack/    # Resource Pack 26.1–26.3 (pack_format 84–97, 26.3-Kompatibilität gepatcht)
└── .github/workflows/build.yml  # CI: baut beide Artefakte, lädt sie hoch, releast per Tag
```

## Was drin ist

- **39 Items identisch zur Mod**: 9 Bohrer (JayJay/Bob/Sample × V1–V3, 3×3/5×5-Flächenabbau, 1×1-Modus per Sneak+Rechtsklick, erzabhängiges Glück, Vanilla-Verzauberungen) + 30 Custom-Items (eigene Namen mit Farbverlauf, Lore, Fähigkeiten, Verzauberungen).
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
- `plugin/build/libs/NixoriaUtils-1.7.0.jar`
- `texturepack/build/libs/Nixoria-Texturepack-26.1-26.3.zip`

Oder: GitHub Actions → letzter Workflow-Run → **Artifacts** herunterladen. Tags `v*` erzeugen automatisch ein GitHub Release.

### 2. Installieren

1. **Plugin**: `NixoriaUtils-1.7.0.jar` nach `plugins/` legen, Server neu starten.
2. **Texture Pack**: `Nixoria-Texturepack-26.1-26.3.zip` nach `resourcepacks/` (Client) oder als `server.properties: resource-pack` (Server). In Minecraft unter *Optionen → Resource Packs* aktivieren.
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

- **Alle 771 `shade:false` → `shade:false` + `shade_direction_override:up`** in den 12 Bohrer-Body/Head-Modellen (26.3 hat `shade` entfernt; `up` ist die hellste Seite, identisch zu `shade:false` — beide Felder behalten, damit 26.1/26.2 *und* 26.3 laden).
- `hand_animation_on_swap:false` und `light_emission:15` bleiben kompatibel (seit 1.21.9 unverändert).
- `pack.mcmeta`: `pack_format:84` + `min_format:84`/`max_format:97` + `supported_formats:{min_inclusive:84,max_inclusive:97}` — lädt auf 26.1 (84.0), 26.2 (88.0) und 26.3 (97.1). Alte Clients ignorieren neue Felder, neue werten sie aus.
- 64 PNGs (48×48 Items, 32×32 Bohrer-Teile) + 89 JSONs unverändert aus der Mod.

Die Bohrer-Dreh-Animation (clientseitiger `RotatingModel`) kann ein Server-Plugin nicht nachbauen — das Modell ist statisch, alle anderen Eigenschaften (Name, Lore, Verzauberungen, Abbau) sind identisch. Für ein **1:1 Erlebnis** installiert man am besten **Plugin auf dem Server + Texture Pack beim Client** — das ist sogar besser als die Mod, weil kein Spieler einen Fabric-Client braucht. Im `mod/` Ordner liegt die Original-Mod, falls du sie stattdessen weiter nutzen willst.

## Plugin — Port-Hinweise

- **Basis-Items**: Vanilla-Materialien + `ITEM_MODEL` (zeigt Texture-Pack-Modell), `CUSTOM_NAME` (Verlauf), `LORE`, `PDC nixoria_weapon/nixoria_drill/nixoria_ench/nixoria_soulbound/nixoria_single`.
- **Bohrer**: `NETHERITE_PICKAXE` mit Effizienz 10/15, Haltbarkeit 10, Mending, erzabhängigem Glück (JayJay→Redstone 10, Bob→Diamant 10, Sample→alle Erze 5), 3×3/5×5 via `BlockBreakEvent`+`breakNaturally` (respektiert WorldGuard & Co.), 1×1-Umschaltung, periodischer Sync.
- **Verzauberungen**: Vanilla direkt, Custom als Effekte (Kantenschliff/Zielkern/Stoßkern/Stahlhaut/Tiefenfang) + Datapack für die restlichen.
- **Sicherheit**: Alle Befehle `nixoria.op` (default OP, wie `hasPermissionLevel(3)` in der Mod), nur Haupt- und Nebenhand, Spectator blockiert, Radar lädt keine Chunks.

## Lizenz

Siehe `LICENSE` (Original-Mod-Lizenz). Port von SampleCraft für LeafMC/Paper.
