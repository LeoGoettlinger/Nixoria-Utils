package net.nixoria.items;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.*;

final class WeaponAbilities {
    private WeaponAbilities(){}
    private static final Map<MinecraftServer,AbilityCooldowns> COOLDOWNS=new WeakHashMap<>();
    static void register(){
        UseItemCallback.EVENT.register(WeaponAbilities::use);
        UseBlockCallback.EVENT.register((player,world,hand,hit)->use(player,world,hand));
        UseEntityCallback.EVENT.register((player,world,hand,entity,hit)->use(player,world,hand));
        PlayerBlockBreakEvents.AFTER.register((world,player,pos,state,blockEntity)->replant(world,player,pos,state));
    }
    static ActionResult use(PlayerEntity player,World world,Hand hand){
        ItemStack stack=player.getStackInHand(hand);
        var spec=WeaponCatalog.fromStack(stack);
        // Only the explicit sneak gesture is intercepted. Normal clicks stay vanilla.
        if(spec.isEmpty()||!player.isSneaking()||player.isSpectator())return ActionResult.PASS;
        if(hand!=Hand.MAIN_HAND && !spec.get().id().equals("waechtersiegel"))return ActionResult.PASS;
        // The client-side SUCCESS tells Fabric to send the same interaction to the server.
        if(!(world instanceof ServerWorld server)||!(player instanceof ServerPlayerEntity sp))return ActionResult.SUCCESS;
        if(!NixoriaConfig.isEnabled())return ActionResult.FAIL;
        var s=spec.get();
        var cooldowns=COOLDOWNS.computeIfAbsent(sp.getEntityWorld().getServer(),k->new AbilityCooldowns());
        long now=sp.getEntityWorld().getServer().getTicks();
        long remaining=cooldowns.remaining(sp.getUuid(),s.id(),now);
        if(remaining>0){
            sp.sendMessage(Text.literal("§7Fähigkeit lädt noch §e"+((remaining+19)/20)+" s"),true);
            return ActionResult.FAIL;
        }
        // Start before execution to prevent doubled block/entity/use interactions.
        if(!cooldowns.start(sp.getUuid(),s.id(),now,s.cooldown()))return ActionResult.FAIL;
        sp.sendMessage(Text.literal("§b"+s.label()+" §7• Fähigkeit aktiviert"),true);
        activate(sp,server,s);
        return ActionResult.SUCCESS;
    }
    static void activate(ServerPlayerEntity p,ServerWorld world,WeaponCatalog.Spec s){
        switch(s.skill()){
            case COPPER_RADAR, CRYSTAL_RADAR, AETHER_RADAR -> {
                if(s.skill()==WeaponCatalog.Skill.AETHER_RADAR){
                    effect(p,StatusEffects.HASTE,300,1);effect(p,StatusEffects.NIGHT_VISION,300,0);
                }
                radar(p,world,s);
                burst(world,p,ParticleTypes.ENCHANT,25);
            }
            case LUMBER_RUSH -> {effect(p,StatusEffects.HASTE,200,0);effect(p,StatusEffects.SPEED,200,0);burst(world,p,ParticleTypes.HAPPY_VILLAGER,24);}
            case SAND_DASH -> {dash(p,1.05,.25);effect(p,StatusEffects.SLOW_FALLING,100,0);burst(world,p,ParticleTypes.CLOUD,24);}
            case FIELD_HEAL -> {effect(p,StatusEffects.REGENERATION,120,0);burst(world,p,ParticleTypes.HAPPY_VILLAGER,25);}
            case FISH_LUCK -> {effect(p,StatusEffects.LUCK,400,1);effect(p,StatusEffects.WATER_BREATHING,400,0);burst(world,p,ParticleTypes.SPLASH,25);}
            case VINE_SHOT, DUSK_SLASH, SHARD_SHOT, MIST_ARROW, LIGHTNING, ECLIPSE -> strike(p,world,s);
            case IRON_FOCUS -> {effect(p,StatusEffects.HASTE,240,0);effect(p,StatusEffects.NIGHT_VISION,240,0);burst(world,p,ParticleTypes.CRIT,25);}
            case MOSS_HEAL -> {p.heal(4);p.removeStatusEffect(StatusEffects.POISON);burst(world,p,ParticleTypes.HEART,8);}
            case SALT_MAGNET, SEED_MAGNET -> magnet(p,world,s.range());
            case PEARL_DIVE -> {effect(p,StatusEffects.WATER_BREATHING,360,0);effect(p,StatusEffects.NIGHT_VISION,360,0);effect(p,StatusEffects.DOLPHINS_GRACE,360,0);burst(world,p,ParticleTypes.SPLASH,35);}
            case AMBER_GUARD -> {effect(p,StatusEffects.RESISTANCE,160,0);effect(p,StatusEffects.ABSORPTION,160,0);burst(world,p,ParticleTypes.ENCHANT,30);}
            case TIDE -> {
                dash(p,1.05,.18);effect(p,StatusEffects.WATER_BREATHING,300,0);
                var t=aimed(p,world,s.range());if(t!=null)hurt(p,world,t,s.damage());
                burst(world,p,ParticleTypes.SPLASH,38);
            }
            case BASALT_WAVE, STORM_CUT, FROST_FIELD, OBSIDIAN_CLEAVE, GRAVITY_SMASH -> area(p,world,s);
            case SOLAR_HARVEST -> {effect(p,StatusEffects.HASTE,240,1);magnet(p,world,s.range());burst(world,p,ParticleTypes.HAPPY_VILLAGER,30);}
            case LAVA_CORE -> {effect(p,StatusEffects.FIRE_RESISTANCE,400,0);effect(p,StatusEffects.HASTE,240,1);burst(world,p,ParticleTypes.FLAME,25);}
            case GLACIER_FOCUS -> {effect(p,StatusEffects.HASTE,300,1);effect(p,StatusEffects.RESISTANCE,100,0);burst(world,p,ParticleTypes.SNOWFLAKE,35);}
            case SHADOW_STEP -> {dash(p,1.5,.15);effect(p,StatusEffects.INVISIBILITY,160,0);effect(p,StatusEffects.SPEED,160,1);burst(world,p,ParticleTypes.SMOKE,35);}
            case GUARDIAN -> {effect(p,StatusEffects.RESISTANCE,160,1);effect(p,StatusEffects.ABSORPTION,200,1);effect(p,StatusEffects.REGENERATION,120,0);burst(world,p,ParticleTypes.TOTEM_OF_UNDYING,40);}
        }
    }
    private static void strike(ServerPlayerEntity p,ServerWorld w,WeaponCatalog.Spec s){
        ParticleEffect particles=switch(s.skill()){
            case VINE_SHOT->ParticleTypes.HAPPY_VILLAGER;
            case MIST_ARROW->ParticleTypes.SMOKE;
            case LIGHTNING->ParticleTypes.ELECTRIC_SPARK;
            case ECLIPSE->ParticleTypes.FLAME;
            case SHARD_SHOT->ParticleTypes.CRIT;
            default->ParticleTypes.SWEEP_ATTACK;
        };
        var target=aimed(p,w,s.range());
        beam(w,p,target,s.range(),particles);
        if(target==null||!hurt(p,w,target,s.damage()))return;
        burst(w,target,particles,20);
        switch(s.skill()){
            case VINE_SHOT -> effect(target,StatusEffects.SLOWNESS,80,0);
            case DUSK_SLASH -> p.heal(2);
            case MIST_ARROW -> {effect(target,StatusEffects.BLINDNESS,80,0);effect(target,StatusEffects.SLOWNESS,80,0);}
            case LIGHTNING -> {effect(target,StatusEffects.GLOWING,80,0);effect(target,StatusEffects.SLOWNESS,60,1);}
            case ECLIPSE -> {target.setOnFireFor(4);p.heal(4);}
            case SHARD_SHOT -> {
                for(var t:w.getEntitiesByClass(LivingEntity.class,target.getBoundingBox().expand(3),x->x!=target&&eligible(p,x)&&target.squaredDistanceTo(x)<=9)){
                    if(hurt(p,w,t,s.damage()/2)){burst(w,t,particles,12);break;}
                }
            }
            default -> {}
        }
    }
    private static void area(ServerPlayerEntity p,ServerWorld w,WeaponCatalog.Spec s){
        for(var t:near(p,w,s.range())){
            if(!hurt(p,w,t,s.damage()))continue;
            switch(s.skill()){
                case BASALT_WAVE -> pushAway(t,p,.8,.23);
                case STORM_CUT -> pushAway(t,p,1.3,.24);
                case FROST_FIELD -> effect(t,StatusEffects.SLOWNESS,100,1);
                case OBSIDIAN_CLEAVE -> effect(t,StatusEffects.WEAKNESS,100,0);
                case GRAVITY_SMASH -> pushAway(t,p,.5,1.05);
                default -> {}
            }
        }
        ParticleEffect fx=switch(s.skill()){
            case FROST_FIELD->ParticleTypes.SNOWFLAKE;
            case GRAVITY_SMASH->ParticleTypes.ENCHANT;
            case STORM_CUT->ParticleTypes.CLOUD;
            case OBSIDIAN_CLEAVE->ParticleTypes.SWEEP_ATTACK;
            default->ParticleTypes.SCRAPE;
        };
        for(int i=0;i<24;i++){
            double a=2*Math.PI*i/24;
            w.spawnParticles(fx,p.getX()+s.range()*Math.cos(a),p.getY()+.25,p.getZ()+s.range()*Math.sin(a),1,.05,.05,.05,0);
        }
    }
    // Bounded search, never loads chunks or mines / modifies terrain.
    private static void radar(ServerPlayerEntity p,ServerWorld w,WeaponCatalog.Spec s){
        int r=(int)s.range(),bestDistance=r*r+1;
        int px=(int)Math.floor(p.getX()),py=(int)Math.floor(p.getY()),pz=(int)Math.floor(p.getZ());
        BlockPos best=null;Block bestBlock=null;
        for(int x=px-r;x<=px+r;x++)for(int z=pz-r;z<=pz+r;z++){
            if(!w.isChunkLoaded(x>>4,z>>4))continue;
            int horiz=(x-px)*(x-px)+(z-pz)*(z-pz);
            for(int y=Math.max(w.getBottomY(),py-r);y<=Math.min(w.getTopYInclusive(),py+r);y++){
                int dist=horiz+(y-py)*(y-py);
                if(dist>=bestDistance)continue;
                BlockPos bp=new BlockPos(x,y,z);
                BlockState state=w.getBlockState(bp);
                boolean matches=switch(s.skill()){
                    case COPPER_RADAR -> state.isIn(BlockTags.COPPER_ORES);
                    case CRYSTAL_RADAR -> state.isIn(BlockTags.IRON_ORES)||state.isIn(BlockTags.GOLD_ORES);
                    case AETHER_RADAR -> state.isIn(BlockTags.DIAMOND_ORES)||state.isIn(BlockTags.EMERALD_ORES)||state.isOf(Blocks.ANCIENT_DEBRIS);
                    default -> false;
                };
                if(matches){best=bp;bestBlock=state.getBlock();bestDistance=dist;}
            }
        }
        if(best==null)p.sendMessage(Text.literal("§7Kein passendes Erz im Radius "+r+" gefunden."),true);
        else p.sendMessage(Text.literal("§bErz gefunden: "+bestBlock.getName().getString()+" §7| §f"+best.getX()+" "+best.getY()+" "+best.getZ()),true);
    }
    private static void magnet(ServerPlayerEntity p,ServerWorld w,double radius){
        var items=w.getEntitiesByClass(ItemEntity.class,p.getBoundingBox().expand(radius),e->e.isAlive()&&p.squaredDistanceTo(e)<=radius*radius);
        items.stream().sorted(Comparator.comparingDouble(p::squaredDistanceTo)).limit(24).forEach(item->{
            // Moves existing entities only. The usual pickup delay / ownership rules still apply.
            Vec3d delta=new Vec3d(p.getX()-item.getX(),p.getY()+.45-item.getY(),p.getZ()-item.getZ());
            item.addVelocity(delta.normalize().multiply(1.05));
        });
        burst(w,p,ParticleTypes.ENCHANT,25);
    }
    // Replant only a successfully player-broken, mature crop; consume one matching planting item.
    static Item seedFor(BlockState state){
        if(state.isOf(Blocks.WHEAT))return Items.WHEAT_SEEDS;
        if(state.isOf(Blocks.BEETROOTS))return Items.BEETROOT_SEEDS;
        if(state.isOf(Blocks.CARROTS))return Items.CARROT;
        if(state.isOf(Blocks.POTATOES))return Items.POTATO;
        return null;
    }
    private static void replant(World world,PlayerEntity player,BlockPos pos,BlockState state){
        if(!NixoriaConfig.isEnabled()||!(world instanceof ServerWorld server)||!(player instanceof ServerPlayerEntity p)||p.isCreative())return;
        var spec=WeaponCatalog.fromStack(p.getMainHandStack());
        if(spec.isEmpty())return;
        var skill=spec.get().skill();
        if(skill!=WeaponCatalog.Skill.FIELD_HEAL&&skill!=WeaponCatalog.Skill.SEED_MAGNET&&skill!=WeaponCatalog.Skill.SOLAR_HARVEST)return;
        if(!(state.getBlock() instanceof CropBlock crop)||!crop.isMature(state)||!server.isAir(pos)||!p.canModifyAt(server,pos))return;
        Item seed=seedFor(state);
        if(seed==null||!crop.withAge(0).canPlaceAt(server,pos))return;
        var inv=p.getInventory();
        for(int slot=0;slot<36;slot++){
            ItemStack seeds=inv.getStack(slot);
            if(!seeds.isEmpty()&&seeds.isOf(seed)){
                if(server.setBlockState(pos,crop.withAge(0),3)){
                    seeds.decrement(1);inv.markDirty();
                    server.spawnParticles(ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+.3,pos.getZ()+.5,4,.2,.1,.2,0);
                }
                return;
            }
        }
    }
    private static boolean eligible(ServerPlayerEntity p,LivingEntity t){
        return t!=p && t.isAlive() && !t.isSpectator() && !p.isTeammate(t)
            && (!(t instanceof PlayerEntity other)||(!other.isCreative()&&p.shouldDamagePlayer(other))) && p.canSee(t);
    }
    private static List<LivingEntity> candidates(ServerPlayerEntity p,ServerWorld w,double radius){
        return w.getEntitiesByClass(LivingEntity.class,p.getBoundingBox().expand(radius),
            t->eligible(p,t)&&p.squaredDistanceTo(t)<=radius*radius);
    }
    static List<LivingEntity> near(ServerPlayerEntity p,ServerWorld w,double radius){
        return candidates(p,w,radius).stream().sorted(Comparator.comparingDouble(p::squaredDistanceTo)).limit(8).toList();
    }
    static LivingEntity aimed(ServerPlayerEntity p,ServerWorld w,double radius){
        Vec3d start=p.getEyePos(),end=start.add(p.getRotationVec(1).normalize().multiply(radius));
        LivingEntity best=null;double dist=radius*radius;
        for(var t:candidates(p,w,radius)){
            var intersection=t.getBoundingBox().expand(.25).raycast(start,end);
            if(intersection.isPresent()){
                double d=start.squaredDistanceTo(intersection.get());
                if(d<dist){dist=d;best=t;}
            }
        }
        return best;
    }
    private static boolean hurt(ServerPlayerEntity p,ServerWorld w,LivingEntity t,float damage){
        return damage>0 && eligible(p,t) && t.damage(w,p.getDamageSources().playerAttack(p),damage);
    }
    private static void effect(LivingEntity e, RegistryEntry<StatusEffect> effect,int ticks,int amplifier){
        e.addStatusEffect(new StatusEffectInstance(effect,ticks,amplifier));
    }
    private static void dash(ServerPlayerEntity p,double speed,double up){
        Vec3d v=p.getRotationVec(1).multiply(speed);p.addVelocity(v.add(0,up,0));
    }
    private static Vec3d center(LivingEntity e){return new Vec3d(e.getX(),e.getY()+e.getHeight()*.6,e.getZ());}
    private static void pushAway(LivingEntity target,LivingEntity origin,double amount,double up){target.addVelocity(center(target).subtract(center(origin)).normalize().multiply(amount).add(0,up,0));}
    private static void burst(ServerWorld w,LivingEntity e,ParticleEffect type,int count){
        w.spawnParticles(type,e.getX(),e.getY()+e.getHeight()*.55,e.getZ(),count,.9,.55,.9,.025);
    }
    private static void beam(ServerWorld w,ServerPlayerEntity p,LivingEntity target,double range,ParticleEffect particle){
        Vec3d from=p.getEyePos();
        double len=target==null?Math.min(range,6):from.distanceTo(center(target));
        Vec3d dir=target==null?p.getRotationVec(1).normalize():center(target).subtract(from).normalize();
        for(double d=.5;d<=len;d+=.75){
            Vec3d pos=from.add(dir.multiply(d));
            w.spawnParticles(particle,pos.x,pos.y,pos.z,1,.03,.03,.03,0);
        }
    }
}
