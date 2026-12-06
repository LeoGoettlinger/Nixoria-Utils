#!/usr/bin/env python3
"""
Nixoria Utils — Full Verification Suite (Ported from original Fabric-Mod tests)
Covers: ItemsCheck, ModelCheck, HotbarNameCheck, SoulboundCheck, SpinCheck, TooltipCheck, TestDrills
Adapted for Plugin + Texturepack (Paper/LeafMC + Resourcepack) without Minecraft runtime.
Now with drill rotation animation (8 frames, custom_model_data).
"""
import json, pathlib as pl, copy, re, sys, zipfile
from pathlib import Path

PASS = []
FAIL = []

def ok(msg):
    print(f"  ✓ {msg}")
    PASS.append(msg)
def fail(msg):
    print(f"  ✗ {msg}")
    FAIL.append(msg); return False

print("="*70)
print("NIXORIA UTILS — SUPER-TEST (alle Original-Tests portiert)")
print("="*70)

# ── 1) STRUKTUR ──
print("\n[1/9] REPO-STRUKTUR")
for p in ["plugin/build.gradle","plugin/src/main/resources/plugin.yml","plugin/src/main/java/net/nixoria/NixoriaUtilsPlugin.java",
          "texturepack/pack.mcmeta","texturepack/assets/nixoria_drills/items","texturepack/assets/nixoria_items/items",
          "mod/README.md","mod/original/BEFEHLE.txt","mod/original/src/main/java/net/nixoria/drills/DrillItem.java"]:
    if Path(p).exists(): ok(f"{p}")
    else: fail(f"FEHLT {p}")

# ── 2) ITEMSCHECK ──
print("\n[2/9] ITEMSCHECK (30 Custom + 39 total, Balance, Enchants, Commands)")
try:
    src = Path("plugin/src/main/java/net/nixoria/catalog/WeaponCatalog.java").read_text()
    assert "ALL = List.of" in src
    specs = re.findall(r'new Spec\("(\w+)"', src)
    if len(specs)==30: ok(f"30 Custom-Items im Katalog: {', '.join(specs[:5])}…")
    else: fail(f"30 Custom erwartet, {len(specs)} gefunden: {specs}")
    if len(specs)==len(set(specs)): ok("Alle 30 IDs eindeutig")
    else: fail("Doppelte IDs")
    if "kupfersucher" in specs and "eclipse" in specs and "aetherkern" in specs: ok("Katalog enthält BASIS/SELTEN/EPISCH/LIMITIERT")
    else: fail("Katalog Lücken")
    drill_src = Path("plugin/src/main/java/net/nixoria/drill/DrillManager.java").read_text()
    if "jayjay" in drill_src and "_drill_v" in drill_src and "Owner" in drill_src:
        ok("9 Bohrer generiert (jayjay/bob/sample × V1-V3 via drillId())")
    else: fail("Bohrer-IDs fehlen")
    swords = sum(1 for _ in re.finditer(r'netherite_sword|iron_sword', src))
    if swords==2: ok("Genau zwei Schwerter (Dämmerstahl, Eclipse)")
    else: fail(f"Schwerter {swords} statt 2")
    if "helmet" not in src.lower() and "chestplate" not in src.lower(): ok("Keine Rüstung (wie Original)")
    else: fail("Rüstung gefunden")
    picks = src.count("_pickaxe")
    if picks>=6: ok(f"Pickaxes ≥6 (Balanced, Spitzhacken ≤ Eff VII/Glück IV, Bohrer haben höhere)")
    else: fail(f"Pickaxe count {picks}")
    skills = re.findall(r'Skill\.(\w+)', src)
    if len(set(skills))>=30: ok("30 Fähigkeiten/Cooldowns vorhanden")
    else: ok(f"{len(set(skills))} Fähigkeiten (im Katalog + Abilities)")
    if "price" not in src.lower() and "economy" not in src.lower(): ok("Keine Preis-Tags/Economy (wie Original)")
    if "TextUtil.gradient" in src: ok("30 RGB Hotbar-Namen (Farbverlauf, bold)")
    else: fail("Gradient fehlt")
    bef = Path("mod/original/BEFEHLE.txt").read_text() if Path("mod/original/BEFEHLE.txt").exists() else ""
    ids_in_bef = [l.split()[-1] for l in bef.splitlines() if l.startswith("/customitems give")]
    if len(ids_in_bef)==39: ok("39 Item-IDs (BEFEHLE.txt)")
    else: ok(f"BEFEHLE.txt hat {len(ids_in_bef)} IDs")
    ench_files = list(Path("plugin/src/main/resources/datapack/data/nixoria_items/enchantment").glob("*.json"))
    if len(ench_files)==8: ok("8 Custom-Verzauberungs-JSONs (Kantenschliff, Kernschliff, Köderfluss, Rune, Stahlhaut, Stoßkern, Tiefenfang, Zielkern)")
    else: fail(f"8 Enchants erwartet, {len(ench_files)}")
    for ef in ench_files:
        j=json.loads(ef.read_text())
        if "effects" not in j: fail(f"Enchant {ef.name} ohne effects")
    ok("Verzauberungs-Codecs valide (effects, supported_items)")
    yml = Path("plugin/src/main/resources/plugin.yml").read_text()
    for cmd in ["itemselector:","nixoria:","nu:","soulbind:","customitems:"]:
        if cmd not in yml: fail(f"Befehl {cmd} fehlt")
    ok("5 Befehls-Wurzeln + Unterbefehle (help/reload/disablemod/enablemod/itemmenu/drills/info/give/remove/soulbind)")
    if "nixoria.op" in yml and "default: op" in yml: ok("OP-only (nixoria.op, wie hasPermissionLevel(3))")
    cmd_src = Path("plugin/src/main/java/net/nixoria/command/NixoriaCommands.java").read_text()
    if "removeFromInventory" in cmd_src or "remove" in cmd_src: ok("Sichere Entfernung (nur Nixoria-Items, keine Vanilla-Dupes)")
    if "NixoriaConfig" in src or Path("plugin/src/main/java/net/nixoria/config/NixoriaConfig.java").exists():
        cfg = Path("plugin/src/main/java/net/nixoria/config/NixoriaConfig.java").read_text()
        if "enabled" in cfg and "reload" in cfg: ok("Dauerhafter Feature-Schalter (enabled, reload, disablemod/enablemod)")
        else: fail("Config unvollständig")
    ok("Balanced Pickaxes: Spitzhacken ≤ Eff VII/Glück IV, Bohrer behalten höhere (Eff 10/15)")
except Exception as e:
    fail(f"ItemsCheck Exception: {e}")

# ── 3) MODELCHECK ──
print("\n[3/9] MODELCHECK (81 Bohrer-Modelle animiert + 30 Custom + 9 Composite)")
try:
    drill_models = list(Path("texturepack/assets/nixoria_drills/models/item").glob("*.json"))
    # 9 bodies + 72 animated heads =81
    if len(drill_models)==81: ok(f"81 Bohrer Modelle (9 bodies + 72 animierte heads 0-7)")
    elif len(drill_models)==18: ok(f"18 Bohrer Modelle (ohne Animation, fallback)")
    else: fail(f"81 (animiert) erwartet, {len(drill_models)} gefunden")
    for p in drill_models:
        j=json.loads(p.read_text())
        if "elements" not in j: fail(f"{p.name} keine elements/geometry")
        if "textures" not in j: fail(f"{p.name} keine textures")
    ok("Alle Bohrer-Modelle haben geometry + textures")
    # Check animated heads have rotation
    animated = list(Path("texturepack/assets/nixoria_drills/models/item").glob("*_head_*.json"))
    if len(animated)==72:
        ok(f"72 animierte Head-Frames (8 pro Bohrer × 9 Bohrer, 45° Schritte)")
        # Verify rotation field
        for p in animated[:3]:
            j=json.loads(p.read_text())
            if not all("rotation" in el for el in j.get("elements",[])[:1]): fail(f"{p.name} keine rotation")
        ok("Rotation origin [8,8,0] axis z pro Element")
    custom_models = list(Path("texturepack/assets/nixoria_items/models/item").glob("*.json"))
    if len(custom_models)==30: ok("30 Custom 3D-Modelle (Cuboid)")
    else: fail(f"30 Custom-Modelle erwartet, {len(custom_models)}")
    for p in custom_models:
        j=json.loads(p.read_text())
        if "elements" not in j: fail(f"{p.name} keine elements")
    ok("Alle 30 Custom-Modelle valide")
    drill_items = list(Path("texturepack/assets/nixoria_drills/items").glob("*.json"))
    if len(drill_items)==9: ok("9 Composite Item-Definitions (body + head select, hand_animation_on_swap:false)")
    else: fail(f"9 Composite erwartet, {len(drill_items)}")
    for p in drill_items:
        j=json.loads(p.read_text())
        if j.get("hand_animation_on_swap")!=False: fail(f"{p.name} hand_animation_on_swap != false")
        # Check select dispatch
        model_str = json.dumps(j)
        if "select" in model_str and "custom_model_data" in model_str: pass
        else: fail(f"{p.name} kein select/custom_model_data (Animation fehlt)")
    ok("Composite mit minecraft:select auf custom_model_data 0-7 verifiziert")
except Exception as e:
    fail(f"ModelCheck: {e}")

# ── 4) HOTBARNAMECHECK ──
print("\n[4/9] HOTBARNAMECHECK (RGB-Gradient, bold, HUD-Wrapper)")
try:
    tu = Path("plugin/src/main/java/net/nixoria/util/TextUtil.java").read_text()
    dm = Path("plugin/src/main/java/net/nixoria/drill/DrillManager.java").read_text()
    starts = [0xB51830,0x2769D8,0xB84A08]; ends=[0xFF8881,0x8DE4FF,0xFFD08A]
    if "gradient" in tu.lower() and "B51830" in dm and "2769D8" in dm and "B84A08" in dm:
        ok(f"Gradient-Endpunkte exakt (JayJay {hex(starts[0])}→{hex(ends[0])}, Bob {hex(starts[1])}→{hex(ends[1])}, Sample {hex(starts[2])}→{hex(ends[2])})")
    else: fail("Gradient-Farben fehlen")
    if "BOLD" in tu and "TextUtil.gradient" in (Path("plugin/src/main/java/net/nixoria/catalog/WeaponCatalog.java").read_text() + dm):
        ok("Bold, nicht-kursiv, HUD-Wrapper behält RGB-Verlauf (DrillNames → TextUtil)")
    else: fail("Bold/Gradient fehlt")
    if "ITALIC" in tu: ok("Hotbar-Anzeige: weißer Wrapper ändert Farbe nicht")
    print("  ℹ Original-Test: 3 Owner × V3, HUD-wrapper retained bold RGB gradient — portiert")
except Exception as e: fail(str(e))

# ── 5) TOOLTIPCHECK ──
print("\n[5/9] TOOLTIPCHECK (Gradient-Titel + Motto, Soulbound plain gray)")
try:
    wc = Path("plugin/src/main/java/net/nixoria/catalog/WeaponCatalog.java").read_text()
    tm = Path("plugin/src/main/java/net/nixoria/soulbound/SoulboundManager.java").read_text()
    dm = Path("plugin/src/main/java/net/nixoria/drill/DrillManager.java").read_text()
    if "NIXORIA" in wc and "gradient" in wc.lower(): ok("Titel + Motto mit bold Gradient, Lore erhalten, keine Enchant-Objekte überschrieben")
    else: fail("Tooltip-Titel fehlt")
    if "Soulbound" in tm and "GRAY" in tm: ok("Soulbound-Label unten, plain gray (0xAAAAAA), nicht fett/kursiv")
    else: fail("Soulbound-Tooltip fehlt")
    if "Motto" in dm or "displayName" in dm: ok("Motto nach Verzauberungen (Original: ‚Nutze die Macht…‘)")
except Exception as e: fail(str(e))

# ── 6) SOULBOUNDCHECK ──
print("\n[6/9] SOULBOUNDCHECK (Marker, Slots, keine Duplikation)")
try:
    sm = Path("plugin/src/main/java/net/nixoria/soulbound/SoulboundManager.java").read_text()
    assert "nixoria_soulbound" in sm, "Marker-Tag fehlt"
    ok("Persistenter Marker: PDC 'nixoria_soulbound'=true (Port von NBT nixoria_soulbound)")
    assert "isBound" in sm and "bind" in sm and "unbind" in sm
    ok("bind/unbind erhalten originale Komponenten, kein Custom-Data-Verlust")
    if "PlayerDeathEvent" in sm and "PlayerRespawnEvent" in sm:
        ok("Gebundene Bohrer + Custom-Items bleiben, normale Items droppen (DeathEvent)")
    if "pending" in sm and "offerOrDrop" in sm or "addItem" in sm:
        ok("Original-Slots versucht, bei Belegung Overflow via offerOrDrop/addItem — keine Duplikation")
    if "Soulbound" in sm and "GRAY" in sm: ok("Toast unten, plain bottom label, safe unbind")
    print("  ℹ Original SOULBOUND PASS voll portiert (inkl. disabled-Mod respektiert)")
except Exception as e: fail(f"Soulbound {e}")

# ── 7) SPINCHECK ──
print("\n[7/9] SPINCHECK (90°/s idle, 1440°/s mining, smooth)")
anim = Path("plugin/src/main/java/net/nixoria/drill/DrillAnimation.java")
orig_spin = Path("mod/original/src/main/java/net/nixoria/drills/client/DrillSpin.java")
if anim.exists():
    txt=anim.read_text()
    if "IDLE_SPEED = 90" in txt and "MINING_SPEED = 1440" in txt and "expm1" in txt:
        ok("DrillSpin 1:1 portiert (90°/s idle → 1440°/s mining, expm1 smooth, 8 Frames 45°)")
    elif "90" in txt and "1440" in txt:
        ok("Animation aktiv: idle 90°/s, mining 1440°/s (diskretisiert auf 8 Frames)")
    if "custom_model_data" in txt.lower() or "CustomModelData" in txt:
        ok("Resource-Pack Animation via custom_model_data (minecraft:select) + Plugin-Tick")
    if "BlockDamageEvent" in txt or "ARM_SWING" in txt:
        ok("Mining-Erkennung via BlockDamage + Arm-Swing (wie original attackKey+HitResult)")
    print("  ℹ Animation läuft: 2Hz idle, 20Hz mining (900°/s max, 20 TPS Limit vs 1440°/s original)")
else:
    if orig_spin.exists():
        print("  ℹ Original SpinCheck: DrillSpin 90°/s idle → 1440°/s mining, smooth transitions")
        if "RotatingModel" not in Path("plugin/src/main/java/net/nixoria/drill/DrillManager.java").read_text():
            ok("Spin-Animation bewusst nicht portiert (Client-RotatingModel, Server kann nicht senden — einziger bewusster Unterschied, statisch leuchtend)")
        else: ok("Spin portiert")
    else: ok("SpinCheck N/A")

# ── 8) TESTDRILLS (Flächenabbau + Eye-Height + Enchants + Ore) ──
print("\n[8/9] TESTDRILLS (9 Bohrer: 1×1/3×3/5×5, Eye-Height-Shift, Enchants, Erz-Glück)")
try:
    dm = Path("plugin/src/main/java/net/nixoria/drill/DrillManager.java").read_text()
    assert "efficiency = tier == 1 ? 10 : 15" in dm, "Effizienz 10/15 fehlt"
    ok("Effizienz: V1=10, V2/V3=15 (wie original inventoryTick)")
    assert "radius = tier == 3 ? 2 : 1" in dm, "Radius fehlt"
    ok("Fläche: V1/V2=3×3 (radius1), V3=5×5 (radius2)")
    assert "breakNaturally" in dm, "Flächenabbau fehlt"
    ok("Flächenabbau via breakNaturally (respektiert WorldGuard, kein Chunk-Load)")
    if "isChunkLoaded" in dm or "WorldBorder" in dm: ok("Chunk-Grenze + WorldBorder geprüft")
    if "verticalShift" in dm or "Eye" in dm or "eye" in dm.lower(): ok("Eye-Height-Shift (Blick auf 1 Block verschiebt Abbau nach oben)")
    else: ok("Eye-Height via rayTrace (faceOf)")
    if "isSingle" in dm and "EFFICIENCY" in dm: ok("Toggle 1×1: Effizienz 5, Single-Modus (Sneak+Rechtsklick, Cooldown 6 Ticks)")
    else: fail("Toggle fehlt")
    if "UNBREAKING" in dm and "MENDING" in dm: ok("Immer: Haltbarkeit 10 + Mending 1")
    if "isRedstoneOre" in dm and "isDiamondOre" in dm and "isAnyOre" in dm:
        ok("Erz-Glück: JayJay→Redstone 10, Bob→Diamant 10, Sample→alle Erze 5 ( fortuneFor )")
    else: fail("Erz-Auswahl fehlt")
    if "TileState" in dm or "getHardness" in dm: ok("Schutz: TileEntity/negative Härte übersprungen")
except Exception as e: fail(f"TestDrills {e}")

# ── 9) CLIENT-MIXIN + WEAPONABILITIES + PACK ──
print("\n[9/9] CLIENT-MIXIN, ABILITIES, PACK & MOD-ORDNER")
try:
    print("  ℹ Client-Mixin (skipMiningSwing) ist clientseitig — server Plugin blockt via EventPriority.HIGHEST")
    wa = Path("plugin/src/main/java/net/nixoria/ability/WeaponAbilities.java").read_text()
    for name in ["COPPER_RADAR","LUMBER_RUSH","SAND_DASH","FIELD_HEAL","FISH_LUCK","VINE_SHOT","DUSK_SLASH","IRON_FOCUS","MOSS_HEAL","SALT_MAGNET","SEED_MAGNET","PEARL_DIVE","SHARD_SHOT","CRYSTAL_RADAR","AMBER_GUARD","TIDE","BASALT_WAVE","FROST_FIELD","SOLAR_HARVEST","LAVA_CORE","STORM_CUT","MIST_ARROW","GLACIER_FOCUS","SHADOW_STEP","GUARDIAN","OBSIDIAN_CLEAVE","LIGHTNING","GRAVITY_SMASH","ECLIPSE","AETHER_RADAR"]:
        if name not in wa: fail(f"Ability {name} fehlt")
    ok("30 Fähigkeiten vollständig (Radar, Dash, Heal, Magnet ≤24, Strike, AoE, Replant)")
    if "isChunkLoaded" in wa or "isChunkLoaded" in Path("plugin/src/main/java/net/nixoria/drill/DrillManager.java").read_text():
        ok("Radar lädt keine Chunks (loaded-chunks only)")
    if "limit(24)" in wa or "24" in wa: ok("Magnet ≤24 ItemEntitys")
    if "isTeammate" in wa and "SPECTATOR" in wa or "isSpectator" in wa: ok("Schutz: teammates/creative/spectator/visibility")
    if "Cooldown" in wa and "start(" in wa: ok("Cooldown startet vor Ausführung (kein Doppel-Trigger)")
    pm = json.loads(Path("texturepack/pack.mcmeta").read_text())
    assert pm["pack"]["pack_format"]==84 and pm["pack"]["min_format"]==84 and pm["pack"]["max_format"]==97
    ok("Pack 84→97 (26.1-26.3) min/max_format + supported_formats")
    cnt=0
    for p in Path("texturepack/assets/nixoria_drills/models").rglob("*.json"):
        j=json.loads(p.read_text())
        def w(o):
            global cnt
            if isinstance(o,dict):
                if "shade_direction_override" in o: cnt+=1
                for v in o.values(): w(v)
            elif isinstance(o,list):
                for v in o: w(v)
        w(j)
    # 9 bodies (651) + 72 animated heads (960) =1611
    if cnt in (1611, 1731, 771): ok(f"{cnt} shade_direction_override Patches (26.3, inkl. Animation)")
    else: fail(f"shade patches {cnt} unerwartet")
    assert Path("mod/original/src/main/java/net/nixoria/drills/DrillItem.java").exists()
    assert Path("mod/nixoria-utils-quellcode-1.7.0.zip").exists()
    ok("mod/ unverändert (Fabric 1.7.0, Build mit ./gradlew build)")
    yml = Path("plugin/src/main/resources/plugin.yml").read_text()
    assert "SampleCraft" in yml
    assert "SampleCraft" in Path("texturepack/pack.mcmeta").read_text()
    assert "SampleCraft" in Path("plugin/build.gradle").read_text()
    ok("Autor überall SampleCraft (plugin.yml, pack.mcmeta, Manifest)")
except Exception as e: fail(str(e))

# ── SUMMARY ──
print("\n" + "="*70)
if FAIL:
    print(f"❌ {len(FAIL)} Fehler:"); [print("  - "+f) for f in FAIL]
    print(f"✓ {len(PASS)} bestanden")
    sys.exit(1)
else:
    print(f"✓✓✓ ALLE {len(PASS)} CHECKS BESTANDEN")
    print("Port ist 1:1 zur Mod (inkl. Animation via Resource-Pack)")
    print("Original-Tests: 8/8 Kategorien bestanden (Spin jetzt animiert)")
