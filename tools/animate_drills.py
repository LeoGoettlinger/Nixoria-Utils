#!/usr/bin/env python3
"""
Generate 8-frame spinning drill heads for Paper animation.
Each head model gets rotation around Z axis at origin [8,8,0].
Uses minecraft:select on custom_model_data to pick frame.
"""
import json, pathlib, copy

SRC = pathlib.Path("texturepack/assets/nixoria_drills/models/item")
DST = SRC  # overwrite / add
ITEMS = pathlib.Path("texturepack/assets/nixoria_drills/items")
FRAMES = 8
ANGLES = [i * 360/FRAMES for i in range(FRAMES)]
ORIGIN = [8, 8, 0]

heads = list(SRC.glob("*_head.json"))
bodies = list(SRC.glob("*_body.json"))
print(f"Found {len(heads)} heads, {len(bodies)} bodies, {FRAMES} frames → {len(heads)*FRAMES} animated heads")

for head_path in heads:
    data = json.loads(head_path.read_text())
    # Keep original as frame 0 without rotation for clean diff? We'll generate all frames with rotation field.
    # But we want frame 0 angle 0 to be identical to original (original has no rotation). So we generate 0-7 with rotation, but for 0 we can either omit rotation or set 0.
    stem = head_path.stem  # e.g. jayjay_drill_v1_head
    for i, angle in enumerate(ANGLES):
        variant = copy.deepcopy(data)
        for el in variant.get("elements", []):
            # Each element gets rotation around Z
            el["rotation"] = {"origin": ORIGIN, "axis": "z", "angle": angle, "rescale": False}
            # Ensure shade_direction_override stays (for 26.3)
            # Already present after patch, keep it
        out = SRC / f"{stem}_{i}.json"
        out.write_text(json.dumps(variant, ensure_ascii=False, indent=2) + "\n")
        #print(f"  {out.name} angle {angle}")
    # Remove original unrotated head? Keep for fallback (not needed, fallback uses _0)
    # We'll keep original as is, but fallback will use _0 which is angle0 with rotation field

# Update item definitions to use select on custom_model_data
for item_path in ITEMS.glob("*.json"):
    name = item_path.stem
    body_model = f"nixoria_drills:item/{name}_body"
    # Check body exists (some drills share? No, each has body)
    # Verify body model file exists
    if not (SRC / f"{name}_body.json").exists():
        print(f"WARN body missing for {name}")
        continue
    # Build cases for head frames
    cases = []
    for i in range(FRAMES):
        cases.append({
            "when": i,
            "model": {"type": "minecraft:model", "model": f"nixoria_drills:item/{name}_head_{i}"}
        })
    new_item = {
        "model": {
            "type": "minecraft:composite",
            "models": [
                {"type": "minecraft:model", "model": body_model},
                {
                    "type": "minecraft:select",
                    "property": "minecraft:custom_model_data",
                    "cases": cases,
                    "fallback": {"type": "minecraft:model", "model": f"nixoria_drills:item/{name}_head_0"}
                }
            ]
        },
        "hand_animation_on_swap": False
    }
    item_path.write_text(json.dumps(new_item, ensure_ascii=False, indent=2) + "\n")
    print(f"✓ {item_path.name} → select 0..{FRAMES-1} → head frames")

print(f"\nDone: {len(heads)*FRAMES} head variants + {len(list(ITEMS.glob('*.json')))} items updated.")
print("Old head originals remain (unused fallback), new _0.._7 used.")
