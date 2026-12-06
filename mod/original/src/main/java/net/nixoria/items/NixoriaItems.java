package net.nixoria.items;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.nixoria.drills.Soulbound;
import java.io.IOException;

public final class NixoriaItems implements ModInitializer {
    public static final String VERSION="1.7.0";
    @Override public void onInitialize(){
        try{NixoriaConfig.initialize(FabricLoader.getInstance().getConfigDir().resolve("nixoria-utils.json"));}
        catch(IOException e){System.err.println("[Nixoria Utils] "+e.getMessage());}
        CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->registerCommands(dispatcher));
        WeaponAbilities.register();
    }
    static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher){
        dispatcher.register(CommandManager.literal("itemselector").requires(NixoriaItems::canUse)
            .executes(ctx->menu(ctx.getSource(),ItemsMenu.Page.DRILLS)));
        dispatcher.register(CommandManager.literal("nixoria").requires(NixoriaItems::canUse)
            .executes(ctx->menu(ctx.getSource(),ItemsMenu.Page.DRILLS))
            .then(CommandManager.literal("items").executes(ctx->menu(ctx.getSource(),ItemsMenu.Page.DRILLS)))
            .then(CommandManager.literal("give").then(itemArgument()
                .executes(ctx->give(ctx.getSource(),ctx.getSource().getPlayer(),StringArgumentType.getString(ctx,"item"))))));
        dispatcher.register(soulbindTree().requires(NixoriaItems::canUse));
        dispatcher.register(CommandManager.literal("customitems").requires(NixoriaItems::canUse)
            .executes(ctx->itemHelp(ctx.getSource())).then(itemOperation("give",false)).then(itemOperation("remove",true)));
        dispatcher.register(CommandManager.literal("nu").requires(NixoriaItems::canUse)
            .executes(ctx->help(ctx.getSource()))
            .then(CommandManager.literal("help").executes(ctx->help(ctx.getSource())))
            .then(CommandManager.literal("reload").executes(ctx->reload(ctx.getSource())))
            .then(CommandManager.literal("disablemod").executes(ctx->setEnabled(ctx.getSource(),false)))
            .then(CommandManager.literal("enablemod").executes(ctx->setEnabled(ctx.getSource(),true)))
            .then(CommandManager.literal("itemmenu").executes(ctx->menu(ctx.getSource(),ItemsMenu.Page.DRILLS)))
            .then(CommandManager.literal("drills").executes(ctx->menu(ctx.getSource(),ItemsMenu.Page.DRILLS)))
            .then(soulbindTree())
            .then(CommandManager.literal("info").executes(ctx->info(ctx.getSource()))
                .then(itemArgument().executes(ctx->itemInfo(ctx.getSource(),StringArgumentType.getString(ctx,"item")))))
            .then(itemOperation("give",false)).then(itemOperation("remove",true)));
    }
    private static RequiredArgumentBuilder<ServerCommandSource,String> itemArgument(){
        return CommandManager.argument("item",StringArgumentType.word()).suggests((ctx,builder)->{
            String prefix=builder.getRemainingLowerCase();
            CustomItems.IDS.stream().filter(id->id.startsWith(prefix)).forEach(builder::suggest);
            return builder.buildFuture();
        });
    }
    private static LiteralArgumentBuilder<ServerCommandSource> itemOperation(String name,boolean remove){
        return CommandManager.literal(name).then(CommandManager.argument("player",EntityArgumentType.player())
            .then(itemArgument().executes(ctx->{
                var target=EntityArgumentType.getPlayer(ctx,"player");
                String id=StringArgumentType.getString(ctx,"item");
                return remove?remove(ctx.getSource(),target,id):give(ctx.getSource(),target,id);
            })));
    }
    private static LiteralArgumentBuilder<ServerCommandSource> soulbindTree(){
        return CommandManager.literal("soulbind")
            .executes(ctx->soulHelp(ctx.getSource()))
            .then(soulOperation("add",true)).then(soulOperation("remove",false));
    }
    private static LiteralArgumentBuilder<ServerCommandSource> soulOperation(String name,boolean add){
        return CommandManager.literal(name)
            .executes(ctx->Soulbound.editHeld(ctx.getSource(),ctx.getSource().getPlayer(),add))
            .then(CommandManager.argument("player",EntityArgumentType.player())
                .executes(ctx->Soulbound.editHeld(ctx.getSource(),EntityArgumentType.getPlayer(ctx,"player"),add)));
    }
    public static boolean canUse(ServerCommandSource source) {
        ServerPlayerEntity player=source.getPlayer();
        return player!=null && source.getServer().getPlayerManager().isOperator(player.getPlayerConfigEntry());
    }
    static boolean available(ServerCommandSource source){
        if(!canUse(source)){source.sendError(Text.literal("Nur OPs dürfen diesen Befehl verwenden."));return false;}
        if(!NixoriaConfig.isEnabled()){source.sendError(Text.literal("Nixoria Utils ist deaktiviert. /nu enablemod"));return false;}
        return true;
    }
    static int menu(ServerCommandSource source,ItemsMenu.Page page){
        if(!available(source))return 0;
        ItemsMenu.open(source.getPlayer(),page);return 1;
    }
    static int give(ServerCommandSource source,ServerPlayerEntity target,String rawId){
        if(!available(source)||target==null)return 0;
        String id=CustomItems.normalize(rawId);
        if(!CustomItems.known(id)){source.sendError(Text.literal("Unbekanntes Custom-Item: "+rawId));return 0;}
        var stack=CustomItems.create(id,target.getEntityWorld());
        if(stack.isEmpty()){source.sendError(Text.literal("Item nicht verfügbar: "+id));return 0;}
        target.getInventory().offerOrDrop(stack);
        source.sendFeedback(()->Text.literal("§a"+id+" an "+target.getCommandSource().getName()+" gegeben."),false);
        if(source.getPlayer()!=target)target.sendMessage(Text.literal("§aDu hast "+id+" erhalten."),false);
        return 1;
    }
    static int remove(ServerCommandSource source,ServerPlayerEntity target,String rawId){
        if(!canUse(source)||target==null)return 0;
        String id=CustomItems.normalize(rawId);
        if(!CustomItems.known(id)){source.sendError(Text.literal("Unbekanntes Custom-Item: "+rawId));return 0;}
        if(!CustomItems.removeOne(target.getInventory(),id)){
            source.sendError(Text.literal("Dieser Spieler besitzt kein passendes "+id+"."));return 0;
        }
        source.sendFeedback(()->Text.literal("§aEin "+id+" aus dem Inventar von "+target.getCommandSource().getName()+" entfernt."),false);
        return 1;
    }
    private static int setEnabled(ServerCommandSource source,boolean enable){
        if(!canUse(source))return 0;
        try{
            NixoriaConfig.setEnabled(enable);
            source.sendFeedback(()->Text.literal(enable?"§aNixoria Utils aktiviert.":"§eNixoria Utils deaktiviert. Spezialfähigkeiten und Ausgabe sind aus; vorhandene Soulbound-Bindungen bleiben geschützt."),true);
            return 1;
        }catch(IOException e){source.sendError(Text.literal("Konfiguration konnte nicht gespeichert werden: "+e.getMessage()));return 0;}
    }
    private static int reload(ServerCommandSource source){
        if(!canUse(source))return 0;
        try{
            NixoriaConfig.reload();
            source.sendFeedback(()->Text.literal("§aNixoria Utils neu geladen. Status: "+(NixoriaConfig.isEnabled()?"aktiv":"deaktiviert")),false);
            return 1;
        }catch(IOException e){source.sendError(Text.literal("Reload fehlgeschlagen: "+e.getMessage()));return 0;}
    }
    private static int info(ServerCommandSource source){
        source.sendFeedback(()->Text.literal("§bNixoria Utils §f"+VERSION+" | "+(NixoriaConfig.isEnabled()?"§aAktiv":"§cDeaktiviert")+" §7| 39 Items (9 Bohrer, 30 Custom-Items)."),false);
        return 1;
    }
    private static int itemInfo(ServerCommandSource source,String rawId){
        String id=CustomItems.normalize(rawId);
        if(CustomItems.isDrill(id)){
            source.sendFeedback(()->Text.literal("§b"+id+" §7| Nixoria-Bohrer • Sneaken + Rechtsklick: Modus wechseln."),false);return 1;
        }
        var spec=WeaponCatalog.byId(id);
        if(spec.isEmpty()){source.sendError(Text.literal("Unbekanntes Custom-Item: "+rawId));return 0;}
        var s=spec.get();
        source.sendFeedback(()->Text.literal("§b"+s.label()+" §7("+s.id()+")\n"+s.ability()+"\nCooldown: "+s.cooldown()/20+" s"),false);
        return 1;
    }
    private static int help(ServerCommandSource source){
        source.sendFeedback(()->Text.literal("§b§lNIXORIA UTILS §7| Befehle\n§f/nu reload • disablemod • enablemod • help • info [Item]\n/nu itemmenu • drills\n/nu give <Player> <Item>\n/nu remove <Player> <Item>\n/nu soulbind add/remove [Player]\n/itemselector • /nixoria\n/customitems give/remove <Player> <Item>\n/soulbind add/remove [Player]"),false);return 1;
    }
    private static int itemHelp(ServerCommandSource source){
        source.sendFeedback(()->Text.literal("§b/customitems give <Player> <Item>\n/customitems remove <Player> <Item>"),false);return 1;
    }
    private static int soulHelp(ServerCommandSource source){
        source.sendFeedback(()->Text.literal("§b/soulbind add [Player]\n/soulbind remove [Player]\n§7Ohne Player: eigene Haupthand."),false);return 1;
    }
}
