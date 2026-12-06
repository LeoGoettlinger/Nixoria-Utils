package net.nixoria.items;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.nixoria.drills.DrillItem;
import java.util.*;

/** One authoritative item-ID catalogue for commands, menus, and targeted removal. */
public final class CustomItems {
    public static final List<String> DRILL_IDS=java.util.stream.Stream.of("jayjay","bob","sample")
        .flatMap(owner->java.util.stream.IntStream.rangeClosed(1,3).mapToObj(tier->owner+"_drill_v"+tier)).toList();
    public static final List<String> IDS=java.util.stream.Stream.concat(
        DRILL_IDS.stream(),WeaponCatalog.ALL.stream().map(WeaponCatalog.Spec::id)).toList();
    private CustomItems(){}
    public static boolean known(String id){return IDS.contains(id);}
    public static boolean isDrill(String id){return DRILL_IDS.contains(id);}
    public static String normalize(String id){return id.toLowerCase(Locale.ROOT);}
    static ItemStack create(String id,ServerWorld world){
        if(isDrill(id)){
            var identifier=Identifier.of("nixoria_drills",id);
            if(!Registries.ITEM.containsId(identifier))return ItemStack.EMPTY;
            var stack=new ItemStack(Registries.ITEM.get(identifier));
            if(world!=null&&stack.getItem() instanceof DrillItem drill)drill.sync(stack,world,0);
            return stack;
        }
        return WeaponCatalog.byId(id).map(spec->WeaponCatalog.create(spec,false,world)).orElse(ItemStack.EMPTY);
    }
    static boolean matches(ItemStack stack,String id){
        if(stack.isEmpty())return false;
        if(isDrill(id)){
            var identifier=Identifier.of("nixoria_drills",id);
            return Registries.ITEM.containsId(identifier)&&stack.getItem()==Registries.ITEM.get(identifier);
        }
        return WeaponCatalog.fromStack(stack).map(spec->spec.id().equals(id)).orElse(false);
    }
    /** Remove exactly one matching custom item, never a similar vanilla base item. */
    static boolean removeOne(Inventory inventory,String id){
        if(!known(id))return false;
        for(int slot=0;slot<inventory.size();slot++){
            var stack=inventory.getStack(slot);
            if(matches(stack,id)){
                stack.decrement(1);
                if(stack.isEmpty())inventory.setStack(slot,ItemStack.EMPTY);
                inventory.markDirty();
                return true;
            }
        }
        return false;
    }
}
