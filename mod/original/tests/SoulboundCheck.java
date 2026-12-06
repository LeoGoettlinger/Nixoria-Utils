package net.nixoria.drills;

import java.util.IdentityHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.SimpleRegistry;
import net.minecraft.util.Identifier;

/** Runs against actual Minecraft classes, independent of the Mixin runtime. */
public class SoulboundCheck {
    static void check(boolean ok,String message) { if (!ok) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        // Vanilla alone freezes the registries before Fabric's usual mod-registration hook.
        // Reopen the item registry in this isolated test JVM, mimicking that hook.
        var frozen=SimpleRegistry.class.getDeclaredField("frozen");
        var holders=SimpleRegistry.class.getDeclaredField("intrusiveValueToEntry");
        frozen.setAccessible(true);holders.setAccessible(true);
        frozen.setBoolean(Registries.ITEM,false);
        holders.set(Registries.ITEM,new IdentityHashMap<>());
        var key=RegistryKey.of(RegistryKeys.ITEM, Identifier.of("nixoria_drills","soulbound_test"));
        var drill=Registry.register(Registries.ITEM,key,new DrillItem(DrillItem.Owner.SAMPLE,3,
                new Item.Settings().registryKey(key).maxDamage(2000)));
        var bound=new ItemStack(drill);
        var ordinary=new ItemStack(drill);
        var stone=new ItemStack(Items.STONE,32);
        var second=new ItemStack(drill);
        bound.setDamage(123);
        NbtCompound nbt=new NbtCompound();
        nbt.putBoolean("nixoria_single",true);
        bound.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(nbt));
        check(!Soulbound.isBound(bound),"new drill must be unbound");
        Soulbound.bind(bound);Soulbound.bind(second);Soulbound.bind(bound);
        check(Soulbound.isBound(bound)&&Soulbound.isBound(second),"binding failed");
        check(!Soulbound.isBound(ordinary)&&!Soulbound.isBound(stone),"binding affected other items");
        check(Soulbound.isBound(bound.copy()),"binding not part of copied item data");
        check(drill.single(bound)&&bound.getDamage()==123,"binding changed existing data");
        var dying=new SimpleInventory(41);
        dying.setStack(2,bound);dying.setStack(9,ordinary);dying.setStack(14,stone);dying.setStack(40,second);
        var protectedStacks=Soulbound.takeBound(dying);
        check(protectedStacks.size()==2 && dying.getStack(2).isEmpty() && dying.getStack(40).isEmpty(),"protected items still exposed to drops");
        check(dying.getStack(9)==ordinary&&dying.getStack(14)==stone,"unbound items intercepted");
        // Represents the vanilla drop loop: remaining items leave the old inventory.
        dying.setStack(9,ItemStack.EMPTY);dying.setStack(14,ItemStack.EMPTY);
        Soulbound.restoreToDeadInventory(dying,protectedStacks);
        var respawned=new SimpleInventory(41);
        check(Soulbound.moveBound(dying,respawned).isEmpty(),"unexpected inventory overflow");
        check(respawned.getStack(2)==bound && respawned.getStack(40)==second,"bound items not returned to their slots");
        check(dying.isEmpty()&&respawned.getStack(9).isEmpty()&&respawned.getStack(14).isEmpty(),"ordinary items retained or duplicates remained");
        check(Soulbound.moveBound(dying,respawned).isEmpty(),"repeat transfer duplicated item");
        check(respawned.getStack(2)==bound&&drill.single(bound)&&bound.getDamage()==123,"returned drill data changed");
        var tooltip = Class.forName("net.nixoria.drills.client.DrillTooltip").getDeclaredMethod("styleStackTooltip", ItemStack.class, List.class);
        tooltip.setAccessible(true);
        var lines = new ArrayList<Text>(List.of(Text.literal("Samples Bohrer V3"),Text.literal("Final normal lore")));
        tooltip.invoke(null,bound,lines);
        check(lines.getLast().getString().equals("Soulbound"),"Soulbound label not last");
        var style=lines.getLast().getStyle();
        check(!style.isBold()&&!style.isItalic()&&style.getColor().getRgb()==0xAAAAAA,"Soulbound label not plain gray Minecraft font");
        var normalLines=new ArrayList<Text>(List.of(Text.literal("Unbound drill"),Text.literal("Final normal lore")));
        tooltip.invoke(null,ordinary,normalLines);
        check(normalLines.stream().noneMatch(line->line.getString().equals("Soulbound")),"unbound drill displayed binding");
        // Another mod may occupy a slot at respawn: no intentional replacement.
        var old2=new SimpleInventory(41); var new2=new SimpleInventory(41);
        old2.setStack(2,bound); new2.setStack(2,stone);
        check(Soulbound.moveBound(old2,new2).isEmpty()&&new2.getStack(2)==stone&&new2.getStack(0)==bound,"slot conflict lost an item");
        // Universal protection: a complete ordinary stack and a custom item, preserving all components.
        var normal=new ItemStack(Items.STONE,32);
        var ordinaryUnbound=new ItemStack(Items.STONE,16);
        var custom=net.nixoria.items.WeaponCatalog.create(net.nixoria.items.WeaponCatalog.byId("eclipse").orElseThrow(),false);
        Soulbound.bind(normal);Soulbound.bind(custom);
        check(Soulbound.isBound(normal)&&Soulbound.isBound(custom)&&!Soulbound.isBound(ordinaryUnbound),"universal stack marker");
        check(normal.getCount()==32&&Soulbound.isBound(normal.copy()),"ordinary stack count/marker changed");
        var universalDead=new SimpleInventory(41);var universalLive=new SimpleInventory(41);
        universalDead.setStack(0,normal);universalDead.setStack(1,custom);universalDead.setStack(2,ordinaryUnbound);
        var protectedUniversal=Soulbound.takeBound(universalDead);
        check(protectedUniversal.size()==2&&universalDead.getStack(2)==ordinaryUnbound,"wrong universal interception");
        universalDead.setStack(2,ItemStack.EMPTY);
        Soulbound.restoreToDeadInventory(universalDead,protectedUniversal);
        check(Soulbound.moveBound(universalDead,universalLive).isEmpty(),"universal transfer overflow");
        check(universalLive.getStack(0)==normal&&universalLive.getStack(1)==custom&&universalDead.isEmpty(),"universal transfer lost or duplicated stacks");
        check(net.nixoria.items.WeaponCatalog.fromStack(custom).orElseThrow().id().equals("eclipse"),"custom item marker lost");
        var stoneTooltip=new ArrayList<Text>(List.of(Text.literal("Stone"),Text.literal("Original lore")));
        tooltip.invoke(null,normal,stoneTooltip);
        check(stoneTooltip.size()==3&&stoneTooltip.getLast().getString().equals("Soulbound"),"universal tooltip");
        var customTooltip=new ArrayList<Text>(List.of(Text.literal("Eclipse"),Text.literal("Custom description")));
        tooltip.invoke(null,custom,customTooltip);
        check(customTooltip.size()==3&&customTooltip.getLast().getString().equals("Soulbound"),"custom tooltip");
        // Removing the binding changes only the marker, not drill mode, damage, or weapon ID.
        Soulbound.unbind(normal);Soulbound.unbind(bound);Soulbound.unbind(custom);
        check(!Soulbound.isBound(normal)&&!Soulbound.isBound(bound)&&!Soulbound.isBound(custom),"unbind didn't remove flag");
        check(normal.getCount()==32&&drill.single(bound)&&bound.getDamage()==123,"unbind changed item state");
        check(net.nixoria.items.WeaponCatalog.fromStack(custom).orElseThrow().id().equals("eclipse"),"unbind erased custom item identity");
        var unboundTooltip=new ArrayList<Text>(List.of(Text.literal("Eclipse")));
        tooltip.invoke(null,custom,unboundTooltip);
        check(unboundTooltip.size()==1,"unbind left tooltip label");
        var removed=new SimpleInventory(4);removed.setStack(0,normal);removed.setStack(1,bound);removed.setStack(2,custom);
        check(Soulbound.takeBound(removed).isEmpty(),"unbound items still protected");
        System.out.println("SOULBOUND PASS: persistent marker, original components, bound drills, vanilla stacks and custom items retained, ordinary items dropped, original slots, no duplication, plain bottom tooltip label, safe unbind preserving custom data");
    }
}
