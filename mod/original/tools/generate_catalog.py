from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
a=json.loads((root/'tools/item_designs.json').read_text())
assert len(a)==30 and len(set(d['id'] for d in a))==30
q=lambda s:json.dumps(s,ensure_ascii=False)
p=root/'src/main/java/net/nixoria/items/CatalogEntries.java'
rows=[]
for d in a:
 rows.append('        new Spec('+', '.join([q(d['id']),q(d['label']),q(d['material']),'Group.'+d['group'],'Skill.'+d['skill'],str(d['damage'])+'f',str(d['range']),str(d['seconds']*20),q(d['rarity']),'0x'+d['dark'],'0x'+d['light'],q(d['ench']),q(d['lore']),q(d['ability'])])+')')
p.write_text('package net.nixoria.items;\n\nimport java.util.List;\nimport net.nixoria.items.WeaponCatalog.*;\n\n/** Generated from tools/item_designs.json. */\nfinal class CatalogEntries {\n    static final List<Spec> ALL=List.of(\n'+',\n'.join(rows)+'\n    );\n}\n')
d=root/'src/main/resources/data/nixoria_items/enchantment';d.mkdir(parents=True,exist_ok=True)
def lin(base,step):return {'type':'minecraft:linear','base':base,'per_level_above_first':step}
def effect(k,v):return {k:[{'effect':{'type':'minecraft:add','value':v}}]}
effects={
 'kernschliff': ('Kernschliff',4,{'minecraft:attributes':[{'amount':lin(2.,2.),'attribute':'minecraft:mining_efficiency','id':'nixoria_items:kernschliff','operation':'add_value'}]}),
 'stahlhaut': ('Stahlhaut',3,{'minecraft:item_damage':[{'effect':{'type':'minecraft:remove_binomial','chance':lin(.15,.10)}}]}),
 'kantenschliff': ('Kantenschliff',4,effect('minecraft:damage',lin(1.,.75))),
 'zielkern': ('Zielkern',3,{'minecraft:damage':[{'effect':{'type':'minecraft:add','value':lin(1.5,1.)},'requirements':{'condition':'minecraft:entity_properties','entity':'direct_attacker','predicate':{'type':['minecraft:arrow','minecraft:spectral_arrow']}}}]}),
 'tiefenfang': ('Tiefenfang',3,effect('minecraft:fishing_luck_bonus',lin(1.,1.))),
 'koederfluss': ('Köderfluss',2,effect('minecraft:fishing_time_reduction',lin(3.,2.))),
 'stosskern': ('Stoßkern',3,effect('minecraft:knockback',lin(.4,.35))),
 'rune': ('Lebensrune',2,{'minecraft:attributes':[{'amount':lin(.04,.04),'attribute':'minecraft:movement_speed','id':'nixoria_items:lebensrune','operation':'add_multiplied_base'}]})
}
for id,(name,levels,fx) in effects.items():
 supported=sorted({'minecraft:'+s['material'] for s in a if any(x.split(':')[0]==id for x in s['ench'].split(';'))})
 assert supported,id
 obj={'description':{'text':name},'supported_items':supported,'weight':1,'max_level':levels,'min_cost':{'base':5,'per_level_above_first':8},'max_cost':{'base':40,'per_level_above_first':8},'anvil_cost':2,'slots':['any'] if id=='stahlhaut' else ['mainhand'],'effects':fx}
 (d/(id+'.json')).write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
print('Catalog +',len(effects),'real enchantments generated')
