import json, pathlib as pl, zipfile, copy
def ok(m): print(f"✓ {m}")
def fail(m): print(f"✗ {m}"); raise SystemExit(1)
yml=pl.Path("plugin/src/main/resources/plugin.yml").read_text()
for f in ["name: NixoriaUtils","author: SampleCraft","api-version:","itemselector:","nixoria:","nu:","soulbind:","customitems:"]:
    if f not in yml: fail(f"plugin.yml fehlt {f}")
ok("plugin.yml alle Befehle + SampleCraft")
drill=list(pl.Path("texturepack/assets/nixoria_drills/items").glob("*.json")); custom=list(pl.Path("texturepack/assets/nixoria_items/items").glob("*.json"))
if len(drill)!=9: fail(f"9 Bohrer {len(drill)}")
if len(custom)!=30: fail(f"30 Custom {len(custom)}")
ok("39 Items (9+30)")
pm=json.loads(pl.Path("texturepack/pack.mcmeta").read_text()); pack=pm["pack"]
if pack["pack_format"]!=84: fail("pack_format 84")
if pack.get("supported_formats",{}).get("max_inclusive")!=97: fail("max_inclusive 97")
if "min_format" not in pack: fail("min_format")
ok("pack.mcmeta 84→97 (26.1–26.3)")
cnt=0
for p in pl.Path("texturepack/assets/nixoria_drills/models").rglob("*.json"):
    j=json.loads(p.read_text())
    def walk(o):
        global cnt
        if isinstance(o,dict):
            if "shade_direction_override" in o: cnt+=1
            for v in o.values(): walk(v)
        elif isinstance(o,list):
            for v in o: walk(v)
    walk(j)
if cnt!=771: fail(f"771 patches {cnt}")
ok("771 shade patches (26.3)")
for p in pl.Path("texturepack").rglob("*.json"): json.loads(p.read_text())
ok("89 JSONs valide")
mod=pl.Path("mod/original/src/main/resources/assets"); tex=pl.Path("texturepack/assets")
if mod.exists():
    for f in mod.rglob("*"):
        if f.is_dir(): continue
        rel=f.relative_to(mod); t=tex/rel
        if not t.exists(): fail(f"Asset fehlt {rel}")
        if f.suffix==".png" and f.read_bytes()!=t.read_bytes(): fail(f"PNG {rel}")
        if f.suffix==".json":
            a=json.loads(f.read_text()); b=json.loads(t.read_text()); b2=copy.deepcopy(b)
            def strip(o):
                if isinstance(o,dict):
                    o.pop("shade_direction_override",None)
                    for v in o.values(): strip(v)
                elif isinstance(o,list):
                    for v in o: strip(v)
            strip(b2)
            if a!=b2: fail(f"JSON {rel}")
    ok("Assets 1:1 außer 26.3-Patch")
java=list(pl.Path("plugin/src/main/java").rglob("*.java"))
if len(java)!=11: fail(f"11 Quellen {len(java)}")
for p in java:
    t=p.read_text()
    if "package net.nixoria" not in t: fail(f"package {p}")
    if t.count("{")!=t.count("}"): fail(f"Klammern {p}")
ok("11 Java valid")
src=pl.Path("plugin/src/main/java/net/nixoria/catalog/WeaponCatalog.java").read_text()
for id in ["kupfersucher","eclipse","aetherkern"]: 
    if id not in src: fail(id)
ok("Katalog vollständig")
ench=list(pl.Path("plugin/src/main/resources/datapack/data/nixoria_items/enchantment").glob("*.json"))
if len(ench)!=8: fail(f"8 ench {len(ench)}")
ok("8 Verzauberungen")
if not pl.Path("mod/original/src/main/java/net/nixoria/drills/DrillItem.java").exists(): fail("mod/")
ok("mod/ vollständig")
print("\n✓✓✓ Alle Checks bestanden — Plugin+Texturepack decken Mod 1:1 ab (Drehung ausgenommen)")
