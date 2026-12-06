# Nixoria Utils 1.7.0
Fabric-Mod für Minecraft Java 1.21.11. 39 Items: neun Bohrer und 30 individuelle Custom-Items mit eigenen 3D-Modellen, Fähigkeiten und Verzauberungen.

## Installation
- Java 21, Fabric Loader ab 0.18.4 und Fabric API passend zu 1.21.11.
- Alte Nixoria-JARs aus dem mods-Ordner entfernen und durch nixoria-utils-1.21.11-1.7.0.jar ersetzen.
- Auf Multiplayer-Fabric-Servern dieselbe Mod auf Server und Clients installieren.
- Der sichtbare Mod-Name ist Nixoria Utils; die interne Mod-ID nixoria_drills sowie alle Item-IDs und gespeicherten Soulbound-Markierungen bleiben kompatibel. Die Mod stellt zusätzlich nixoria_utils und nixoria_items als Aliase bereit. Vor dem Update eine Weltsicherung anlegen.

## Befehlsübersicht — alle nur für OP-Spieler
| Befehl | Funktion |
|---|---|
| `/itemselector` oder `/nixoria` | Öffnet das OP-Item-Menü. |
| `/nu` oder `/nu help` | Übersicht aller Befehle. |
| `/nu reload` | Liest config/nixoria-utils.json neu ein. Ungültige Dateien ändern den aktuellen Status nicht. |
| `/nu disablemod` | Deaktiviert Spezialfähigkeiten, automatischen Bohrer-Flächenabbau, Moduswechsel, Menü, neue Item-Ausgabe und neue Soulbound-Bindungen. |
| `/nu enablemod` | Aktiviert diese Funktionen wieder. |
| `/nu itemmenu` | Öffnet das OP-Item-Menü mit allen drei Seiten. |
| `/nu drills` | Öffnet die Bohrer-Seite. |
| `/nu info` | Mod-Version, Status, Item-Anzahl. |
| `/nu info [Item]` | Information zum angegebenen Item. |
| `/soulbind add [Player]` | Bindet den kompletten Stapel in der Haupthand des Zielspielers. |
| `/soulbind remove [Player]` | Entfernt die Bindung des Stapels in der Haupthand des Zielspielers. |
| `/nu soulbind add/remove [Player]` | Gleiche Soulbound-Funktion. |
| `/customitems give <Player> <Item>` | Gibt dem Online-Zielspieler ein Exemplar. |
| `/customitems remove <Player> <Item>` | Entfernt genau ein passendes Exemplar aus seinem Inventar; normale Vanilla-Items werden nicht angetastet. |
| `/nu give <Player> <Item>` und `/nu remove <Player> <Item>` | Identische Aliase. |

Bei Soulbound ist Player optional; ohne Ziel wird die eigene Haupthand verwendet. Player bezeichnet einen Online-Spieler; @s funktioniert ebenfalls. Es gibt keine Namensbindung an eine Person: Soulbound bezeichnet die Todesschutz-Eigenschaft des Itemstapels. Normale Spieler dürfen bereits gebundene Items besitzen, nicht selbst binden oder entbinden.
Alle 39 kurzen Item-IDs werden bei give/remove und info per Tab vorgeschlagen. Die bisherigen Aliase /nixoria items und /nixoria give <Item> (an den eigenen Spieler) bleiben kompatibel. Der frühere Befehl /soulbind ohne Argument zeigt jetzt die Syntax. Serverkonsole und Commandblöcke sind nicht freigeschaltet, weil die bisherigen Berechtigungen ausschließlich OP-Spieler zulassen.

## Laufzeit-Schalter
Fabric lädt registrierte Items und Ressourcen beim Spielstart; sie lassen sich nicht zur Laufzeit entladen. Der Aktivierungsstatus wird deshalb in config/nixoria-utils.json gespeichert und ist nach Neustarts weiterhin gültig.
Vorhandene Items, 3D-Modelle, Namen, bereits gespeicherte Verzauberungen und bereits vorhandene Soulbound-Todesschutz-Bindungen werden durch disablemod nicht gelöscht oder entfernt. Während die Spezialfunktionen deaktiviert sind, bleiben help/info/reload/enablemod sowie das gezielte Entfernen von Items oder Bindungen durch OPs möglich. Vanilla-Befehle wie /give bleiben Vanilla-Befehle. Bereits aktive Statuseffekte laufen normal aus.

## Beispiele
- `/customitems give @s eclipse`
- `/customitems give JayJayMC jayjay_drill_v3`
- `/customitems remove JayJayMC eclipse`
- `/soulbind add JayJayMC`
- `/soulbind remove JayJayMC`
- `/nu give @s aetherkern`

## Bohrer-IDs
| ID | Version |
|---|---|
| jayjay_drill_v1 | V1 |
| jayjay_drill_v2 | V2 |
| jayjay_drill_v3 | V3 |
| bob_drill_v1 | V1 |
| bob_drill_v2 | V2 |
| bob_drill_v3 | V3 |
| sample_drill_v1 | V1 |
| sample_drill_v2 | V2 |
| sample_drill_v3 | V3 |

## 30 Custom-Items
| Item | ID | Seltenheit | Fähigkeit | Cooldown |
|---|---|---|---|---|
| Kupfersucher | kupfersucher | BASIS | Kupferradar: zeigt das nächste Kupfererz im Radius 8. | 18 s |
| Forstaxt | forstaxt | BASIS | Holzfällerrausch: 10 s Eile I und Schnelligkeit I. | 20 s |
| Sandgleiter | sandgleiter | BASIS | Dünensprung: Vorwärtsschub und 5 s sanfter Fall. | 15 s |
| Feldklinge | feldklinge | BASIS | Feldpflege: 6 s Regeneration I; pflanzt reife Feldfrüchte mit Saatgut nach. | 22 s |
| Seefaden | seefaden | BASIS | Fischerglück: 20 s Glück II und Wasseratmung. | 24 s |
| Waldspanner | waldspanner | BASIS | Rankenschuss: 3 Herzen Rohschaden und 4 s Verlangsamung. | 15 s |
| Dämmerstahl | daemmerstahl | BASIS | Dämmerhieb: 3,5 Herzen Rohschaden; heilt bei Treffer 1 Herz. | 14 s |
| Eisenkern | eisenkern | SELTEN | Eisenfokus: 12 s Eile I und Nachtsicht. | 20 s |
| Mooshacker | mooshacker | SELTEN | Moosheilung: heilt 2 Herzen und entfernt Gift. | 25 s |
| Salzspaten | salzspaten | SELTEN | Salzmagnet: zieht bis zu 24 lose Items aus 6 Blöcken heran. | 16 s |
| Saatsporn | saatsporn | SELTEN | Saatensog: zieht bis zu 24 Drops an; pflanzt reife Feldfrüchte mit Saatgut nach. | 18 s |
| Perlentaucher | perlentaucher | SELTEN | Perlentauchgang: 18 s Wasseratmung, Nachtsicht und Delfingnade. | 25 s |
| Splitterschnapper | splitterschnapper | SELTEN | Splitterblitz: 4 Herzen Rohschaden am Ziel; ein naher Gegner erhält 2 Herzen. | 18 s |
| Glasbruch | glasbruch | SELTEN | Kristallspürer: zeigt das nächste Eisen- oder Golderz im Radius 10. | 24 s |
| Bernsteinbeil | bernsteinbeil | SELTEN | Bernsteinpanzer: 8 s Resistenz I und 2 Absorptionsherzen. | 22 s |
| Riffgabel | riffgabel | EPISCH | Gezeitenstoß: Vorwärtsschub, 4 Herzen Rohschaden und 15 s Wasseratmung. | 18 s |
| Basaltstampfer | basaltstampfer | EPISCH | Basaltwelle: 3,5 Herzen Rohschaden und Rückstoß in 4 Blöcken. | 20 s |
| Frostspaten | frostspaten | EPISCH | Frostfeld: 2,5 Herzen Rohschaden und 5 s Verlangsamung in 5 Blöcken. | 20 s |
| Sonnenrechen | sonnenrechen | EPISCH | Sonnenernte: 12 s Eile II und Drop-Magnet; pflanzt mit Saatgut nach. | 24 s |
| Lavakern | lavakern | EPISCH | Lavakern: 20 s Feuerresistenz und 12 s Eile II. | 25 s |
| Sturmschneider | sturmschneider | EPISCH | Sturmstoß: 4,5 Herzen Rohschaden und heftiger Rückstoß in 4 Blöcken. | 16 s |
| Nebelbogen | nebelbogen | EPISCH | Nebelstrahl: 5 Herzen Rohschaden, 4 s Blindheit und Verlangsamung. | 16 s |
| Gletscherklaue | gletscherklaue | EPISCH | Gletscherfokus: 15 s Eile II und 5 s Resistenz I. | 22 s |
| Phasenstab | phasenstab | LIMITIERT | Schattensprung: Vorwärtsschub, 8 s Unsichtbarkeit und Schnelligkeit II. | 22 s |
| Wächtersiegel | waechtersiegel | LIMITIERT | Wächterschild: 8 s Resistenz II, 4 Absorptionsherzen und Regeneration. | 35 s |
| Obsidianbrecher | obsidianbrecher | LIMITIERT | Obsidianhieb: 5,5 Herzen Rohschaden und 5 s Schwäche in 4,5 Blöcken. | 20 s |
| Horizontlanze | horizontlanze | LIMITIERT | Horizontblitz: 6 Herzen Rohschaden, kurzes Glühen und Verlangsamung. | 22 s |
| Sternenamboss | sternenamboss | LIMITIERT | Sternensturz: 6 Herzen Rohschaden und schleudert Gegner hoch. | 24 s |
| Nixoria Eclipse | eclipse | LIMITIERT | Sonnenfinsternis: 7 Herzen Rohschaden, 4 s Brand, heilt bei Treffer 2 Herzen. | 22 s |
| Aetherkern | aetherkern | LIMITIERT | Aetherradar: findet seltenes Erz im Radius 14; 15 s Eile II und Nachtsicht. | 30 s |

## Gameplay
Keine Preisangaben und keine Economy-Anbindung. Die vier Seltenheitsstufen bilden die Stärke-Abstufung ab. Genau zwei Schwerter, keine Rüstung. Spitzhacken bleiben bei 1×1 und höchstens Effizienz VII / Glück IV. Die neun Bohrer behalten ihre höheren Effizienzstufen, Flächenabbau, Eigentümerfarben, 3D-Designs und Animationen. Alle 30 neuen Spezialfähigkeiten bleiben unverändert: Sneaken + Rechtsklick. Die acht echten datengetriebenen Verzauberungen und die 30 individuellen Cuboid-3D-Modelle sind byte-identisch mit 1.6.0.

## Tests
Isolierte JVM-Prüfung mit Minecraft-1.21.11-Bibliotheken: 5 OP-Befehlswurzeln, alle Unterbefehle und Parameter, tatsächliche Brigadier-Tab-Vervollständigung für alle 39 Item-IDs, eindeutige Item-Zuordnung, gezielte Entfernung eines Exemplars ohne Vanilla-Item-Verlust, dauerhaft gespeicherte Statusumschaltung, Reload mit gültigem/ungültigem JSON, deaktivierter Drill-Inventartick, Soulbound add/remove und unveränderte gespeicherte Item-Daten, Todesschutz, Originalslots und keine Duplikation, 30 echte 3D-Modelle und Enchantment-Codecs, RGB-Namen und Tooltips.
Ein vollständiger laufender Fabric-Server/Client und grafischer Ingame-Test wurden nicht gestartet.

## Quellcode und Build
Java 21 und Gradle/Fabric Loom: `./gradlew build` (unter Windows `gradlew.bat build`).
`python tools/generate_catalog.py` generiert den Itemkatalog und die acht datengetriebenen Verzauberungen.
`python tools/generate_3d_items.py` generiert 30 JSON-Modelle, die 48×48 Farbtexturatlanten und die Modellvorschau (Python Pillow).
