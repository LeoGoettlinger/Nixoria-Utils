package net.nixoria.drills;

import com.mojang.authlib.GameProfile;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import java.util.UUID;

public class TestDrills implements ModInitializer {
  static void check(boolean found, String message) { if (!found) throw new AssertionError(message); }
  @Override public void onInitialize() {
    ServerLifecycleEvents.SERVER_STARTED.register(server -> {
      try {
        var world=server.getOverworld();
        var profile=new GameProfile(UUID.randomUUID(),"DrillTest");
        var player=new ServerPlayerEntity(server,world,profile,SyncedClientOptions.createDefault());
        player.networkHandler=new ServerPlayNetworkHandler(server,new ClientConnection(NetworkSide.SERVERBOUND),player,ConnectedClientData.createDefault(profile,false));
        player.changeGameMode(GameMode.SURVIVAL);
        world.getChunk(0,0); world.getChunk(0,-1);
        BlockPos center=new BlockPos(8,100,8);
        player.setPosition(8.5,98.55,5.5); player.setYaw(0); player.setPitch(0);
        for (String owner:new String[]{"jayjay","bob","sample"}) {
          for (int tier=1;tier<=3;tier++) {
            var item=Registries.ITEM.get(Identifier.of("nixoria_drills",owner+"_drill_v"+tier));
            check(item instanceof DrillItem,"registered "+owner+tier);
            DrillItem drill=(DrillItem)item;
            ItemStack stack=new ItemStack(item);
            player.setStackInHand(Hand.MAIN_HAND,stack);
            drill.inventoryTick(stack,world,player,EquipmentSlot.MAINHAND);
            check(EnchantmentHelper.getLevel(DrillItem.enchant(world,Enchantments.EFFICIENCY),stack)==(tier==1?10:15),"efficiency");
            check(EnchantmentHelper.getLevel(DrillItem.enchant(world,Enchantments.UNBREAKING),stack)==10,"unbreaking");
            check(EnchantmentHelper.getLevel(DrillItem.enchant(world,Enchantments.MENDING),stack)==1,"mending");
            for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)world.setBlockState(center.add(x,y,0),Blocks.STONE.getDefaultState());
            check(player.interactionManager.tryBreakBlock(center),"center broken");
            int air=0; for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)if(world.isAir(center.add(x,y,0)))air++;
            check(air==(tier==3?25:9),"area broken "+air+" expected "+(tier==3?25:9));
            // Facing south, target at the second block above level ground.
            player.setPosition(8.5,99,5.5);
            for(int x=-2;x<=2;x++)for(int y=-2;y<=3;y++)world.setBlockState(center.add(x,y,0),Blocks.STONE.getDefaultState());
            check(player.interactionManager.tryBreakBlock(center),"eye-height center broken");
            for(int x=-2;x<=2;x++)for(int y=-2;y<=3;y++) {
              boolean expected=tier==3 ? y>=-1 : Math.abs(x)<=1 && Math.abs(y)<=1;
              check(world.isAir(center.add(x,y,0))==expected,"eye-height "+owner+tier+" at "+x+","+y);
            }
            // Facing east: verify the same shift for the other horizontal axis.
            if(tier==3) {
              BlockPos east=new BlockPos(11,100,8);
              player.setPosition(8.5,99,8.5); player.setYaw(-90);
              for(int z=-2;z<=2;z++)for(int y=-2;y<=3;y++)world.setBlockState(east.add(0,y,z),Blocks.STONE.getDefaultState());
              check(player.interactionManager.tryBreakBlock(east),"east center broken");
              for(int z=-2;z<=2;z++)for(int y=-2;y<=3;y++)check(world.isAir(east.add(0,y,z))==(y>=-1),"east eye-height "+owner+" at "+z+","+y+" air="+world.isAir(east.add(0,y,z)));
              // Looking at the first block intentionally digs below foot level.
              player.setPosition(8.5,100,5.5); player.setYaw(0); player.setPitch(35);
              for(int x=-2;x<=2;x++)for(int y=-2;y<=3;y++)world.setBlockState(center.add(x,y,0),Blocks.STONE.getDefaultState());
              check(player.interactionManager.tryBreakBlock(center),"first-level center broken");
              for(int x=-2;x<=2;x++)for(int y=-2;y<=3;y++)check(world.isAir(center.add(x,y,0))==(y<=2),"first-block down "+owner);
              player.setPitch(0);
            }
            player.setPosition(8.5,98.55,5.5);player.setYaw(0);
            player.setSneaking(true);
            drill.use(world,player,Hand.MAIN_HAND);
            check(drill.single(stack),"toggle single");
            check(EnchantmentHelper.getLevel(DrillItem.enchant(world,Enchantments.EFFICIENCY),stack)==5,"single efficiency");
            for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)world.setBlockState(center.add(x,y,0),Blocks.STONE.getDefaultState());
            check(player.interactionManager.tryBreakBlock(center),"single center broken");
            air=0; for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)if(world.isAir(center.add(x,y,0)))air++;
            check(air==1,"single area broken "+air);
            check(EnchantmentHelper.getLevel(DrillItem.enchant(world,Enchantments.UNBREAKING),stack)==10,"single unbreaking");
            check(EnchantmentHelper.getLevel(DrillItem.enchant(world,Enchantments.MENDING),stack)==1,"single mending");
            player.getItemCooldownManager().remove(stack.getItem().getDefaultStack().getItem().getRegistryEntry().registryKey().getValue());
            drill.use(world,player,Hand.MAIN_HAND);
            check(!drill.single(stack),"toggle back");
            player.setSneaking(false);
            check(drill.fortuneFor(Blocks.REDSTONE_ORE.getDefaultState())==(owner.equals("jayjay")?10:owner.equals("sample")?5:0),"redstone");
            check(drill.fortuneFor(Blocks.DIAMOND_ORE.getDefaultState())==(owner.equals("bob")?10:owner.equals("sample")?5:0),"diamond");
            check(drill.fortuneFor(Blocks.IRON_ORE.getDefaultState())==(owner.equals("sample")?5:0),"iron");
            System.out.println("DRILL-TEST PASS "+owner+"_drill_v"+tier+" geometry, eye-height on X/Z, normal, single, enchants, ore selection");
          }
        }
        System.out.println("DRILL-TEST ALL 9 PASSED");
      } catch(Throwable t) { System.err.println("DRILL-TEST FAIL"); t.printStackTrace(); }
    });
  }
}
