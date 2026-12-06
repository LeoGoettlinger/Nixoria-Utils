package net.nixoria.items;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import java.util.*;

public final class ItemsMenu extends GenericContainerScreenHandler {
    public enum Page { DRILLS, TOOLS, COMBAT }
    static final int SIZE=54;
    private static final int DRILL_TAB=45, TOOLS_TAB=47, COMBAT_TAB=51, CLOSE=53;
    private final ServerPlayerEntity owner;
    private final Page page;
    private final Map<Integer,String> commands;
    record Layout(SimpleInventory inventory,Map<Integer,String> commands) {}
    public static void open(ServerPlayerEntity player,Page page){
        if(player==null||!NixoriaConfig.isEnabled()||!NixoriaItems.canUse(player.getCommandSource()))return;
        Layout layout=build(page,player.getEntityWorld());
        Text title=Text.literal( "NIXORIA UTILS  •  "+switch(page){case DRILLS->"Items";case TOOLS->"Werkzeuge";case COMBAT->"Waffen";})
            .setStyle(Style.EMPTY.withColor(0xE2D6FF).withBold(true));
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
            (syncId,inventory,ignored)->new ItemsMenu(syncId,inventory,player,page,layout),title));
    }
    private ItemsMenu(int syncId,PlayerInventory inventory,ServerPlayerEntity owner,Page page,Layout layout){
        super(ScreenHandlerType.GENERIC_9X6,syncId,inventory,layout.inventory(),6);
        this.owner=owner;this.page=page;this.commands=layout.commands();
    }
    static Layout build(Page page){return build(page,null);}
    static Layout build(Page page,ServerWorld world){
        SimpleInventory inv=new SimpleInventory(SIZE);
        Map<Integer,String> commands=new LinkedHashMap<>();
        for(int i=0;i<SIZE;i++) inv.setStack(i,icon(Items.BLACK_STAINED_GLASS_PANE," ",Formatting.DARK_GRAY));
        inv.setStack(4,icon(Items.NETHER_STAR,"NIXORIA UTILS",Formatting.GOLD,"OP-Ausgabemenü","Wähle ein Item per Klick."));
        if(page==Page.DRILLS){
            String[] ids={"jayjay","bob","sample"};
            String[] names={"JayJays Bohrer","Bobs Bohrer","Samples Bohrer"};
            Item[] markers={Items.REDSTONE,Items.DIAMOND,Items.ORANGE_DYE};
            Item[] trim={Items.RED_STAINED_GLASS_PANE,Items.BLUE_STAINED_GLASS_PANE,Items.ORANGE_STAINED_GLASS_PANE};
            Formatting[] color={Formatting.RED,Formatting.AQUA,Formatting.GOLD};
            for(int r=0;r<3;r++){
                int start=(r+1)*9;
                inv.setStack(start,icon(markers[r],names[r],color[r]));
                for(int c:new int[]{1,3,5,7,8})inv.setStack(start+c,icon(trim[r]," ",color[r]));
                for(int tier=1;tier<=3;tier++){
                    int slot=start+tier*2;
                    String itemId="nixoria_drills:"+ids[r]+"_drill_v"+tier;
                    Identifier identifier=Identifier.of(itemId);
                    if(Registries.ITEM.containsId(identifier)){
                        inv.setStack(slot,new ItemStack(Registries.ITEM.get(identifier)));
                        commands.put(slot,ids[r]+"_drill_v"+tier);
                    } else {
                        inv.setStack(slot,icon(Items.BARRIER,names[r]+" V"+tier,color[r],"Nixoria Drills nicht installiert"));
                    }
                }
            }
        } else {
            var list=WeaponCatalog.group(page==Page.TOOLS?WeaponCatalog.Group.TOOLS:WeaponCatalog.Group.COMBAT);
            for(int i=0;i<list.size();i++){
                int slot=10+(i/7)*9+(i%7);
                var spec=list.get(i);
                inv.setStack(slot,WeaponCatalog.create(spec,true,world));
                commands.put(slot,spec.id());
            }
        }
        inv.setStack(DRILL_TAB, icon(Items.NETHERITE_PICKAXE,"Bohrer",Formatting.RED,"9 Nixoria-Bohrer"));
        inv.setStack(TOOLS_TAB,icon(Items.DIAMOND_PICKAXE,"Werkzeuge",Formatting.GOLD,"19 individuelle Werkzeuge"));
        inv.setStack(COMBAT_TAB,icon(Items.NETHERITE_SWORD,"Waffen & Spezialitems",Formatting.AQUA,"11 individuelle Ausrüstungsstücke"));
        inv.setStack(CLOSE,icon(Items.BARRIER,"Schließen",Formatting.RED));
        return new Layout(inv,Map.copyOf(commands));
    }
    static ItemStack icon(Item item,String name,Formatting color,String... lore){
        ItemStack stack=new ItemStack(item);
        stack.set(DataComponentTypes.CUSTOM_NAME,Text.literal(name).setStyle(Style.EMPTY.withColor(color).withBold(!name.isBlank()).withItalic(false)));
        if(lore.length>0)stack.set(DataComponentTypes.LORE,new LoreComponent(Arrays.stream(lore).map(s->WeaponCatalog.plain(s,Formatting.GRAY)).toList()));
        return stack;
    }
    @Override public boolean canUse(PlayerEntity player){
        return player==owner && NixoriaConfig.isEnabled() && NixoriaItems.canUse(owner.getCommandSource());
    }
    @Override public ItemStack quickMove(PlayerEntity player,int slot){return ItemStack.EMPTY;}
    @Override public void onSlotClick(int slot,int button,SlotActionType action,PlayerEntity player){
        if(!canUse(player)){owner.closeHandledScreen();return;}
        if(slot>=0 && slot<SIZE && action==SlotActionType.PICKUP && (button==0||button==1)){
            switch(slot){
                case DRILL_TAB -> {if(page!=Page.DRILLS){open(owner,Page.DRILLS);return;}}
                case TOOLS_TAB -> {if(page!=Page.TOOLS){open(owner,Page.TOOLS);return;}}
                case COMBAT_TAB -> {if(page!=Page.COMBAT){open(owner,Page.COMBAT);return;}}
                case CLOSE -> {owner.closeHandledScreen();return;}
                default -> {
                    String command=commands.get(slot);
                    if(command!=null) {
                        var source=owner.getCommandSource();
                        NixoriaItems.give(source,owner,command);
                    }
                }
            }
        }
        // Block cursor pickup, number-key swaps, hotbar changes, drag and shift-click;
        // resync the vanilla client after the click prediction.
        syncState();
    }
}
