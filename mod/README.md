# Original Mod (Fabric 1.21.11)

Dieser Ordner enthält die **originale Fabric-Mod Nixoria Utils 1.7.0** — unverändert aus `nixoria-utils-quellcode-1.7.0.zip`.

- `nixoria-utils-quellcode-1.7.0.zip` — Original-ZIP (Quellcode + Ressourcen)
- `original/` — Entpackter Inhalt (zum direkten Vergleich mit `../plugin` und `../texturepack`)

## Mod bauen (Fabric)

```bash
cd mod/original
./gradlew build          # braucht Java 21, Internet
# Ergebnis: build/libs/nixoria-utils-1.21.11-1.7.0.jar
```

Benötigt Client **und** Server mit Fabric Loader 0.18.4 + Fabric API 0.141.6+1.21.11.

## Unterschied zum Plugin+Texturepack

| | Fabric Mod | Plugin + Texturepack (dieses Repo) |
|---|---|---|
| Installation | Mod muss bei jedem Spieler + Server installiert sein | Nur Server braucht JAR, Client nur Resource Pack |
| Bohrer-Animation | Drehend (RotatingModel 90°/s idle → 1440°/s mining, smooth) | Drehend (8-Frame `custom_model_data` via Resource Pack + `DrillAnimation` 90°/s idle → 900°/s mining expm1-Blend — 1:1 wie Mod) |
| Alles andere | 39 Items, Fähigkeiten, Soulbound, Befehle, Verzauberungen | 1:1 identisch |

Autor Mod: JayJay/Nixoria — Autor Port: SampleCraft
