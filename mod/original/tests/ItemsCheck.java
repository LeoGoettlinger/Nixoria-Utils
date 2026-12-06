package net.nixoria.items;
import java.util.*;
import java.util.jar.JarFile;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.client.item.ItemAsset;
import net.minecraft.client.render.item.model.ItemModelTypes;
import net.minecraft.client.render.item.model.BasicItemModel;
import net.minecraft.client.render.model.json.JsonUnbakedModel;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.SimpleRegistry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public class ItemsCheck {
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static String read(String path)throws Exception{
        try(var in=ItemsCheck.class.getClassLoader().getResourceAsStream(path)){
            if(in==null)throw new AssertionError("Missing resource: "+path);
            return new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }
    }
    public static void main(String[] args)throws Exception{
        SharedConstants.createGameVersion();Bootstrap.initialize();ItemModelTypes.bootstrap();
        check(WeaponCatalog.ALL.size()==30,"wrong item count");
        check(WeaponCatalog.group(WeaponCatalog.Group.TOOLS).size()==19,"tool count");
        check(WeaponCatalog.group(WeaponCatalog.Group.COMBAT).size()==11,"combat count");
        check(WeaponCatalog.ALL.stream().filter(s->s.material().endsWith("_sword")).count()==2,"not exactly two swords");
        check(WeaponCatalog.ALL.stream().noneMatch(s->s.material().matches(".*_(helmet|chestplate|leggings|boots)|elytra")),"armor present");
        check(WeaponCatalog.ALL.stream().filter(s->s.material().endsWith("_pickaxe")).count()==6,"pickaxe count");
        check(WeaponCatalog.ALL.stream().filter(s->s.material().endsWith("_axe")).count()==5,"axe count");
        check(WeaponCatalog.byId("midas_sword").isEmpty()&&WeaponCatalog.byId("power_sword").isEmpty(),"old catalog survives");
        var ops=RegistryOps.of(JsonOps.INSTANCE,DynamicRegistryManager.of(Registries.REGISTRIES));
        var enchantments=new SimpleRegistry<Enchantment>(RegistryKeys.ENCHANTMENT,Lifecycle.stable());
        Set<String> enchantIds=new HashSet<>();
        for(var spec:WeaponCatalog.ALL)for(String ench:spec.enchantments().split(";")){
            String name=ench.split(":")[0],ns=WeaponCatalog.enchantmentNamespace(name).replace(":","");
            String full=ns+":"+name;
            if(!enchantIds.add(full))continue;
            var json=JsonParser.parseString(read("data/"+ns+"/enchantment/"+name+".json")).getAsJsonObject();
            // The test JVM has no loaded world datapacks. Built-in supported-item/primary/exclusion
            // tags are supplied by the normal server. Substitute the corresponding test materials
            // only in the isolated registry; the custom enchantment JSON is parsed without changes.
            if(ns.equals("minecraft")){
                var supported=new com.google.gson.JsonArray();
                WeaponCatalog.ALL.stream().filter(s->Arrays.stream(s.enchantments().split(";")).anyMatch(e->e.startsWith(name+":"))).map(s->"minecraft:"+s.material()).distinct().forEach(supported::add);
                json.add("supported_items",supported);json.remove("primary_items");json.remove("exclusive_set");
                // Built-in effects can reference world tag bindings not loaded in this test JVM.
                // Keep all exact custom effects; vanilla enchantment levels are checked below.
                json.add("effects",new com.google.gson.JsonObject());
            }
            var value=Enchantment.CODEC.parse(ops,json).getOrThrow();
            Registry.register(enchantments,RegistryKey.of(RegistryKeys.ENCHANTMENT,Identifier.of(full)),value);
        }
        check(enchantIds.stream().filter(s->s.startsWith("nixoria_items:")).count()==8,"custom enchant count");
        Set<String> ids=new HashSet<>();Set<WeaponCatalog.Skill> skills=new HashSet<>();Set<Integer> geometryHashes=new HashSet<>();Set<Integer> textureHashes=new HashSet<>();
        for(var spec:WeaponCatalog.ALL){
            check(ids.add(spec.id()),"duplicate id");
            check(skills.add(spec.skill())&&spec.cooldown()>=200,"ability missing or duplicated");
            var stack=WeaponCatalog.create(spec,false);
            var preview=WeaponCatalog.create(spec,true);
            check(!stack.isEmpty()&&!preview.isEmpty(),"unknown material: "+spec.material());
            check(stack.getName().getString().equals(spec.label()),"wrong display name");
            check(WeaponCatalog.fromStack(stack).orElseThrow().equals(spec),"missing custom weapon marker");
            check(WeaponCatalog.fromStack(stack.copy()).orElseThrow().equals(spec),"marker lost on copy");
            check(WeaponCatalog.fromStack(preview).isEmpty(),"preview has a real ability marker");
            check(WeaponCatalog.fromStack(new ItemStack(stack.getItem())).isEmpty(),"plain vanilla item became weapon");
            var hud=Text.empty().append(stack.getName()).formatted(Formatting.WHITE);
            var colors=new ArrayList<Integer>();
            hud.visit((style,chunk)->{if(!chunk.isEmpty()){check(style.isBold(),"not bold");colors.add(style.getColor().getRgb());}return Optional.empty();},Style.EMPTY);
            check(colors.getFirst()==spec.dark()&&colors.getLast()==spec.light(),"gradient did not survive HUD");
            check(stack.getOrDefault(DataComponentTypes.ITEM_MODEL,null).equals(Identifier.of("nixoria_items:"+spec.id())),"custom model missing");
            var model=ItemAsset.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString(read("assets/nixoria_items/items/"+spec.id()+".json"))).getOrThrow();
            check(model.model() instanceof BasicItemModel.Unbaked,"invalid item model");
            JsonUnbakedModel.deserialize(new java.io.StringReader(read("assets/nixoria_items/models/item/"+spec.id()+".json")));
            var geometry=JsonParser.parseString(read("assets/nixoria_items/models/item/"+spec.id()+".json")).getAsJsonObject().getAsJsonArray("elements");
            check(geometry!=null&&geometry.size()>=10,"flat/incomplete model");
            check(geometryHashes.add(geometry.toString().hashCode()),"duplicate 3D geometry");
            try(var in=ItemsCheck.class.getClassLoader().getResourceAsStream("assets/nixoria_items/textures/item/"+spec.id()+".png")){
                var img=ImageIO.read(in);check(img!=null&&img.getWidth()==48&&img.getHeight()==48,"invalid texture");
                check(textureHashes.add(Arrays.hashCode(img.getRGB(0,0,48,48,null,0,48))),"duplicated sprite");
            }
            var lore=stack.getOrDefault(DataComponentTypes.LORE,null);
            check(lore.lines().stream().noneMatch(t->t.getString().contains("Wert:")||t.getString().contains("$")||t.getString().contains("Preis:")),"unexpected price");
            check(stack.getOrDefault(DataComponentTypes.USE_COOLDOWN,null)==null,"normal use cooldown imposed");
            WeaponCatalog.applyEnchantments(stack,spec,enchantments);
            for(String pair:spec.enchantments().split(";")){
                String[] parts=pair.split(":");
                var entry=enchantments.getOrThrow(RegistryKey.of(RegistryKeys.ENCHANTMENT,Identifier.of(WeaponCatalog.enchantmentNamespace(parts[0])+parts[0])));
                check(stack.getEnchantments().getLevel(entry)==Integer.parseInt(parts[1]),"wrong enchant: "+spec.id()+" "+pair);
            }
            if(spec.material().endsWith("_pickaxe")){
                check(Set.of(WeaponCatalog.Skill.COPPER_RADAR,WeaponCatalog.Skill.IRON_FOCUS,WeaponCatalog.Skill.CRYSTAL_RADAR,WeaponCatalog.Skill.LAVA_CORE,WeaponCatalog.Skill.GLACIER_FOCUS,WeaponCatalog.Skill.AETHER_RADAR).contains(spec.skill()),"pick has destructive ability");
                check(Arrays.stream(spec.enchantments().split(";")).filter(e->e.startsWith("efficiency:")).allMatch(e->Integer.parseInt(e.split(":")[1])<=7),"pick too strong");
            }
        }
        check(ItemsMenu.build(ItemsMenu.Page.DRILLS).commands().isEmpty(),"missing drill mod produced invalid commands");
        var frozen=SimpleRegistry.class.getDeclaredField("frozen");
        var holders=SimpleRegistry.class.getDeclaredField("intrusiveValueToEntry");
        frozen.setAccessible(true);holders.setAccessible(true);frozen.setBoolean(Registries.ITEM,false);holders.set(Registries.ITEM,new IdentityHashMap<>());
        for(String owner:List.of("jayjay","bob","sample"))for(int tier=1;tier<=3;tier++){
            var key=RegistryKey.of(RegistryKeys.ITEM,Identifier.of("nixoria_drills:"+owner+"_drill_v"+tier));
            Registry.register(Registries.ITEM,key,new net.nixoria.drills.DrillItem(net.nixoria.drills.DrillItem.Owner.valueOf(owner.toUpperCase(Locale.ROOT)),tier,new Item.Settings().registryKey(key).maxDamage(2000)));
        }
        var drills=ItemsMenu.build(ItemsMenu.Page.DRILLS);
        check(drills.commands().size()==9,"all drill commands not shown");
        for(var e:drills.commands().entrySet()){
            String id=e.getValue();
            check(CustomItems.isDrill(id),"invalid drill ID");
            check(drills.inventory().getStack(e.getKey()).getItem()==Registries.ITEM.get(Identifier.of("nixoria_drills:"+id)),"wrong drill icon");
        }
        Set<String> menuIds=new HashSet<>();
        for(var page:List.of(ItemsMenu.Page.TOOLS,ItemsMenu.Page.COMBAT)){
            var layout=ItemsMenu.build(page);
            var group=page==ItemsMenu.Page.TOOLS?WeaponCatalog.Group.TOOLS:WeaponCatalog.Group.COMBAT;
            check(layout.commands().size()==WeaponCatalog.group(group).size(),"wrong page size");
            for(var e:layout.commands().entrySet()){
                String id=e.getValue();
                var spec=WeaponCatalog.byId(id).orElseThrow();check(menuIds.add(id),"duplicate menu command");
                check(spec.group()==group,"crossed categories");
                check(layout.inventory().getStack(e.getKey()).getName().getString().equals(spec.label()),"menu command mismatched");
                check(WeaponCatalog.fromStack(layout.inventory().getStack(e.getKey())).isEmpty(),"active preview");
            }
        }
        check(menuIds.equals(ids),"missing give command");
        check(skills.size()==30&&geometryHashes.size()==30,"wrong active skill / model count");
        var tracker=new AbilityCooldowns();var p1=UUID.randomUUID();var p2=UUID.randomUUID();
        check(tracker.start(p1,"eclipse",1000,440),"initial ability rejected");
        check(!tracker.start(p1,"eclipse",1001,440)&&tracker.remaining(p1,"eclipse",1100)==340,"cooldown bypass");
        check(tracker.start(p1,"aetherkern",1001,600)&&tracker.start(p2,"eclipse",1001,440),"cooldowns not independent");
        check(tracker.start(p1,"eclipse",1440,440),"expired cooldown rejected");
        // Real Brigadier trees and all item IDs, using the actual 1.21.11 entity argument type.
        var dispatcher=new CommandDispatcher<ServerCommandSource>();
        NixoriaItems.registerCommands(dispatcher);
        var root=dispatcher.getRoot();
        var nonPlayer=new ServerCommandSource(null,null,null,null,null,"Test",Text.literal("Test"),null,null);
        for(String name:List.of("nu","nixoria","itemselector","customitems","soulbind")){
            check(root.getChild(name)!=null&&!root.getChild(name).canUse(nonPlayer),"missing OP-only root "+name);
        }
        check(root.getChild("nixoria").getCommand()!=null&&root.getChild("itemselector").getCommand()!=null,"root menus not executable");
        var nu=root.getChild("nu");
        for(String cmd:List.of("reload","disablemod","enablemod","help","itemmenu","drills","info"))
            check(nu.getChild(cmd)!=null&&nu.getChild(cmd).getCommand()!=null,"missing "+cmd);
        check(nu.getChild("info").getChild("item").getCommand()!=null,"missing item info");
        for(var group:List.of(nu,root.getChild("customitems"))){
            for(String op:List.of("give","remove")){
                var leaf=group.getChild(op).getChild("player").getChild("item");
                check(leaf.getCommand()!=null,"invalid item operation grammar");
                var arg=(com.mojang.brigadier.tree.ArgumentCommandNode<?,?>)leaf;
                var suggestions=arg.getCustomSuggestions();
                check(suggestions!=null,"missing item completion");
                var names=suggestions.getSuggestions(null,new com.mojang.brigadier.suggestion.SuggestionsBuilder("",0)).join().getList().stream().map(com.mojang.brigadier.suggestion.Suggestion::getText).collect(java.util.stream.Collectors.toSet());
                check(names.equals(new HashSet<>(CustomItems.IDS)),"incomplete tab completion");
            }
        }
        for(var group:List.of(nu.getChild("soulbind"),root.getChild("soulbind"))){
            for(String op:List.of("add","remove")){
                check(group.getChild(op).getCommand()!=null&&group.getChild(op).getChild("player").getCommand()!=null,"missing soulbind operation "+op);
            }
        }
        check(CustomItems.IDS.size()==39&&new HashSet<>(CustomItems.IDS).size()==39,"wrong command catalogue");
        for(String id:CustomItems.IDS){
            var issued=CustomItems.create(id,null);
            check(!issued.isEmpty()&&CustomItems.matches(issued,id),"cannot give or match "+id);
        }
        var issued=CustomItems.create("eclipse",null);
        var issued2=CustomItems.create("eclipse",null);
        var vanilla=new ItemStack(issued.getItem());
        var inv=new net.minecraft.inventory.SimpleInventory(4);
        inv.setStack(0,vanilla);inv.setStack(1,issued);inv.setStack(2,issued2);
        check(CustomItems.removeOne(inv,"eclipse"),"targeted removal failed");
        check(inv.getStack(0)==vanilla&&inv.getStack(1).isEmpty()&&inv.getStack(2)==issued2,"removed wrong stack or more than one");
        check(CustomItems.removeOne(inv,"eclipse")&&!CustomItems.removeOne(inv,"eclipse")&&inv.getStack(0)==vanilla,"removed vanilla base item");
        var drillStack=CustomItems.create("jayjay_drill_v3",null);
        inv.setStack(3,drillStack);
        check(CustomItems.removeOne(inv,"jayjay_drill_v3")&&inv.getStack(3).isEmpty(),"drill removal failed");
        // Persisted disable/enable/reload, including corrupt file recovery.
        var dir=java.nio.file.Files.createTempDirectory("nu-config-test");
        var config=dir.resolve("nixoria-utils.json");
        try{
            NixoriaConfig.initialize(config);
            check(NixoriaConfig.isEnabled()&&java.nio.file.Files.exists(config),"default config");
            NixoriaConfig.setEnabled(false);
            check(!NixoriaConfig.isEnabled()&&java.nio.file.Files.readString(config).contains("false"),"disable not persisted");
            var disabledDrill=CustomItems.create("jayjay_drill_v3",null);
            ((net.nixoria.drills.DrillItem)disabledDrill.getItem()).inventoryTick(disabledDrill,null,null,null); // disabled path must not enter sync
            NixoriaConfig.reload();check(!NixoriaConfig.isEnabled(),"reload lost disabled status");
            java.nio.file.Files.writeString(config,"{\"enabled\":true}");
            NixoriaConfig.reload();check(NixoriaConfig.isEnabled(),"reload didn't read edited config");
            java.nio.file.Files.writeString(config,"{\"enabled\":\"false\"}");
            boolean rejected=false;try{NixoriaConfig.reload();}catch(java.io.IOException e){rejected=true;}
            check(rejected&&NixoriaConfig.isEnabled(),"invalid config changed current status");
            NixoriaConfig.setEnabled(false);NixoriaConfig.setEnabled(true);
            check(NixoriaConfig.isEnabled()&&java.nio.file.Files.readString(config).contains("true"),"enable not persisted");
        }finally{java.nio.file.Files.deleteIfExists(config);java.nio.file.Files.deleteIfExists(dir);}
        System.out.println("ITEMS PASS: 30 unique cuboid 3D models, 30 independent abilities/cooldowns, 30 RGB hotbar names, no price tags, actual custom enchantment codecs and applied enchant levels, 39 item IDs and exact admin command tree, OP-only give/remove and soulbind, safe removal, persistent feature switch, balanced pickaxes, two swords, no armor.");
    }
}
