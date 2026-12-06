package net.nixoria.items;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import java.util.*;

public final class WeaponCatalog {
    private WeaponCatalog() {}
    public enum Group { TOOLS, COMBAT }
    public enum Skill { COPPER_RADAR, LUMBER_RUSH, SAND_DASH, FIELD_HEAL, FISH_LUCK, VINE_SHOT, DUSK_SLASH, IRON_FOCUS, MOSS_HEAL, SALT_MAGNET, SEED_MAGNET, PEARL_DIVE, SHARD_SHOT, CRYSTAL_RADAR, AMBER_GUARD, TIDE, BASALT_WAVE, FROST_FIELD, SOLAR_HARVEST, LAVA_CORE, STORM_CUT, MIST_ARROW, GLACIER_FOCUS, SHADOW_STEP, GUARDIAN, OBSIDIAN_CLEAVE, LIGHTNING, GRAVITY_SMASH, ECLIPSE, AETHER_RADAR }
    public record Spec(String id,String label,String material,Group group,Skill skill,float damage,double range,int cooldown,
                       String rarity,int dark,int light,String enchantments,String description,String ability) {}
    public static final List<Spec> ALL=CatalogEntries.ALL;
    public static Optional<Spec> byId(String id){return ALL.stream().filter(s->s.id.equals(id)).findFirst();}
    public static List<Spec> group(Group group){return ALL.stream().filter(s->s.group==group).toList();}
    public static ItemStack create(Spec spec,boolean preview){return create(spec,preview,null);}
    public static ItemStack create(Spec spec,boolean preview,ServerWorld world){
        var item=Registries.ITEM.get(Identifier.ofVanilla(spec.material));
        ItemStack stack=new ItemStack(item);
        stack.set(DataComponentTypes.MAX_STACK_SIZE,1);
        stack.set(DataComponentTypes.ITEM_MODEL,Identifier.of("nixoria_items:"+spec.id));
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE,false);
        stack.set(DataComponentTypes.CUSTOM_NAME,gradient(spec.label,spec.dark,spec.light));
        ArrayList<Text> lore=new ArrayList<>(List.of(
            Text.literal("NIXORIA • "+spec.rarity).setStyle(Style.EMPTY.withColor(spec.light).withBold(true).withItalic(false)),
            plain(spec.description,Formatting.GRAY),
            plain(spec.ability,Formatting.AQUA)));
        if(spec.cooldown>0){
            lore.add(plain("Sneaken + Rechtsklick: Fähigkeit",Formatting.YELLOW));
            lore.add(plain("Abklingzeit: "+spec.cooldown/20+" Sekunden",Formatting.GRAY));
        }
        if(preview)lore.add(plain("Klicken zum Erhalten (OP)",Formatting.GREEN));
        else {
            var nbt=new NbtCompound();nbt.putString("nixoria_weapon",spec.id);
            stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(nbt));
        }
        stack.set(DataComponentTypes.LORE,new LoreComponent(lore));
        if(world!=null)applyEnchantments(stack,spec,world);
        return stack;
    }
    static void applyEnchantments(ItemStack stack,Spec spec,ServerWorld world){
        applyEnchantments(stack,spec,world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT));
    }
    static void applyEnchantments(ItemStack stack,Spec spec,Registry<Enchantment> registry){
        for(String pair:spec.enchantments.split(";")){
            String[] parts=pair.split(":");
            String ns=enchantmentNamespace(parts[0]);
            var key=RegistryKey.of(RegistryKeys.ENCHANTMENT,Identifier.of(ns+parts[0]));
            stack.addEnchantment(registry.getOrThrow(key),Integer.parseInt(parts[1]));
        }
    }
    static String enchantmentNamespace(String id){
        return switch(id){
                case "kernschliff","stahlhaut","kantenschliff","zielkern","tiefenfang","koederfluss","stosskern","rune" -> "nixoria_items:";
                default -> "minecraft:";
        };
    }
    static Text gradient(String text,int dark,int light){
        int[] cps=text.codePoints().toArray();
        MutableText line=Text.empty().setStyle(Style.EMPTY.withBold(true).withItalic(false));
        for(int i=0;i<cps.length;i++){
            double t=cps.length<2?0:(double)i/(cps.length-1);
            int rgb=channel(dark,light,16,t)<<16|channel(dark,light,8,t)<<8|channel(dark,light,0,t);
            line.append(Text.literal(new String(Character.toChars(cps[i]))).setStyle(Style.EMPTY.withColor(rgb).withBold(true).withItalic(false)));
        }
        return line;
    }
    private static int channel(int a,int b,int shift,double t){return (int)Math.round(((a>>shift)&255)*(1-t)+((b>>shift)&255)*t);}
    static Text plain(String s,Formatting color){return Text.literal(s).setStyle(Style.EMPTY.withColor(color).withItalic(false).withBold(false));}
    public static Optional<Spec> fromStack(ItemStack stack){
        if(stack.isEmpty())return Optional.empty();
        String id=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt().getString("nixoria_weapon","");
        return byId(id).filter(s->stack.getItem()==Registries.ITEM.get(Identifier.ofVanilla(s.material)));
    }
}
