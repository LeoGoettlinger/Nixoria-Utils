package net.nixoria.ability;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.kyori.adventure.text.Component;
import net.nixoria.NixoriaUtilsPlugin;
import net.nixoria.catalog.WeaponCatalog;
import net.nixoria.config.NixoriaConfig;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Die 30 Spezialfähigkeiten (Sneaken + Rechtsklick) — Port von WeaponAbilities.
 * Nur die explizite Sneak-Geste wird abgefangen; normale Klicks bleiben Vanilla.
 * Cooldowns starten vor der Ausführung, damit Block-/Entity-/Item-Interaktionen
 * nicht doppelt auslösen (wie in der Mod).
 */
public final class WeaponAbilities implements Listener {
    private final NixoriaUtilsPlugin plugin;
    private final Map<World, AbilityCooldowns> cooldowns = new WeakHashMap<>();

    public WeaponAbilities(NixoriaUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != PlayerInteractEvent.Action.RIGHT_CLICK_AIR
                && event.getAction() != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        use(event.getPlayer(), event.getHand());
        if (event.getPlayer().isSneaking()
                && WeaponCatalog.fromStack(event.getPlayer().getInventory().getItemInMainHand(), plugin).isPresent()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        use(event.getPlayer(), event.getHand());
        if (event.getPlayer().isSneaking()
                && WeaponCatalog.fromStack(event.getPlayer().getInventory().getItemInMainHand(), plugin).isPresent()) {
            event.setCancelled(true);
        }
    }

    void use(Player player, EquipmentSlot hand) {
        ItemStack stack = hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        var specOpt = WeaponCatalog.fromStack(stack, plugin);
        if (specOpt.isEmpty() || !player.isSneaking() || player.isSpectator()) return;
        var spec = specOpt.get();
        if (hand != EquipmentSlot.HAND && !spec.id().equals("waechtersiegel")) return;
        if (!NixoriaConfig.isEnabled()) return;
        AbilityCooldowns cd = cooldowns.computeIfAbsent(player.getWorld(), w -> new AbilityCooldowns());
        long now = System.currentTimeMillis();
        long remaining = cd.remainingMillis(player.getUniqueId(), spec.id(), now);
        if (remaining > 0) {
            player.sendActionBar(Component.text("§7Fähigkeit lädt noch §e" + ((remaining + 999) / 1000) + " s"));
            return;
        }
        if (!cd.start(player.getUniqueId(), spec.id(), now, spec.cooldownTicks() * 50L)) return;
        player.sendActionBar(Component.text("§b" + spec.label() + " §7• Fähigkeit aktiviert"));
        activate(player, player.getWorld(), spec);
    }

    static void activate(Player p, World world, WeaponCatalog.Spec s) {
        switch (s.skill()) {
            case COPPER_RADAR, CRYSTAL_RADAR, AETHER_RADAR -> {
                if (s.skill() == WeaponCatalog.Skill.AETHER_RADAR) {
                    effect(p, PotionEffectType.HASTE, 300, 1);
                    effect(p, PotionEffectType.NIGHT_VISION, 300, 0);
                }
                radar(p, world, s);
                burst(world, p, Particle.ENCHANTMENT_TABLE, 25);
            }
            case LUMBER_RUSH -> {
                effect(p, PotionEffectType.HASTE, 200, 0);
                effect(p, PotionEffectType.SPEED, 200, 0);
                burst(world, p, Particle.VILLAGER_HAPPY, 24);
            }
            case SAND_DASH -> {
                dash(p, 1.05, 0.25);
                effect(p, PotionEffectType.SLOW_FALLING, 100, 0);
                burst(world, p, Particle.CLOUD, 24);
            }
            case FIELD_HEAL -> {
                effect(p, PotionEffectType.REGENERATION, 120, 0);
                burst(world, p, Particle.VILLAGER_HAPPY, 25);
            }
            case FISH_LUCK -> {
                effect(p, PotionEffectType.LUCK, 400, 1);
                effect(p, PotionEffectType.WATER_BREATHING, 400, 0);
                burst(world, p, Particle.SPLASH, 25);
            }
            case VINE_SHOT, DUSK_SLASH, SHARD_SHOT, MIST_ARROW, LIGHTNING, ECLIPSE -> strike(p, world, s);
            case IRON_FOCUS -> {
                effect(p, PotionEffectType.HASTE, 240, 0);
                effect(p, PotionEffectType.NIGHT_VISION, 240, 0);
                burst(world, p, Particle.CRIT, 25);
            }
            case MOSS_HEAL -> {
                p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 4));
                p.removePotionEffect(PotionEffectType.POISON);
                burst(world, p, Particle.HEART, 8);
            }
            case SALT_MAGNET, SEED_MAGNET -> magnet(p, world, s.range());
            case PEARL_DIVE -> {
                effect(p, PotionEffectType.WATER_BREATHING, 360, 0);
                effect(p, PotionEffectType.NIGHT_VISION, 360, 0);
                effect(p, PotionEffectType.DOLPHINS_GRACE, 360, 0);
                burst(world, p, Particle.SPLASH, 35);
            }
            case AMBER_GUARD -> {
                effect(p, PotionEffectType.RESISTANCE, 160, 0);
                effect(p, PotionEffectType.ABSORPTION, 160, 0);
                burst(world, p, Particle.ENCHANTMENT_TABLE, 30);
            }
            case TIDE -> {
                dash(p, 1.05, 0.18);
                effect(p, PotionEffectType.WATER_BREATHING, 300, 0);
                LivingEntity t = aimed(p, world, s.range());
                if (t != null) hurt(p, world, t, s.damage());
                burst(world, p, Particle.SPLASH, 38);
            }
            case BASALT_WAVE, STORM_CUT, FROST_FIELD, OBSIDIAN_CLEAVE, GRAVITY_SMASH -> area(p, world, s);
            case SOLAR_HARVEST -> {
                effect(p, PotionEffectType.HASTE, 240, 1);
                magnet(p, world, s.range());
                burst(world, p, Particle.VILLAGER_HAPPY, 30);
            }
            case LAVA_CORE -> {
                effect(p, PotionEffectType.FIRE_RESISTANCE, 400, 0);
                effect(p, PotionEffectType.HASTE, 240, 1);
                burst(world, p, Particle.FLAME, 25);
            }
            case GLACIER_FOCUS -> {
                effect(p, PotionEffectType.HASTE, 300, 1);
                effect(p, PotionEffectType.RESISTANCE, 100, 0);
                burst(world, p, Particle.SNOWFLAKE, 35);
            }
            case SHADOW_STEP -> {
                dash(p, 1.5, 0.15);
                effect(p, PotionEffectType.INVISIBILITY, 160, 0);
                effect(p, PotionEffectType.SPEED, 160, 1);
                burst(world, p, Particle.SMOKE, 35);
            }
            case GUARDIAN -> {
                effect(p, PotionEffectType.RESISTANCE, 160, 1);
                effect(p, PotionEffectType.ABSORPTION, 200, 1);
                effect(p, PotionEffectType.REGENERATION, 120, 0);
                burst(world, p, Particle.TOTEM, 40);
            }
        }
    }

    static void strike(Player p, World w, WeaponCatalog.Spec s) {
        Particle particles = switch (s.skill()) {
            case VINE_SHOT -> Particle.VILLAGER_HAPPY;
            case MIST_ARROW -> Particle.SMOKE;
            case LIGHTNING -> Particle.ELECTRIC_SPARK;
            case ECLIPSE -> Particle.FLAME;
            case SHARD_SHOT -> Particle.CRIT;
            default -> Particle.SWEEP_ATTACK;
        };
        LivingEntity target = aimed(p, w, s.range());
        beam(w, p, target, s.range(), particles);
        if (target == null || !hurt(p, w, target, s.damage())) return;
        burst(w, target, particles, 20);
        switch (s.skill()) {
            case VINE_SHOT -> effect(target, PotionEffectType.SLOWNESS, 80, 0);
            case DUSK_SLASH -> p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 2));
            case MIST_ARROW -> {
                effect(target, PotionEffectType.BLINDNESS, 80, 0);
                effect(target, PotionEffectType.SLOWNESS, 80, 0);
            }
            case LIGHTNING -> {
                effect(target, PotionEffectType.GLOWING, 80, 0);
                effect(target, PotionEffectType.SLOWNESS, 60, 1);
            }
            case ECLIPSE -> {
                target.setFireTicks(80);
                p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 4));
            }
            case SHARD_SHOT -> {
                for (LivingEntity t : w.getNearbyEntitiesByType(LivingEntity.class,
                        target.getLocation(), 3, x -> x != target && eligible(p, x)
                                && target.getLocation().distanceSquared(x.getLocation()) <= 9)) {
                    if (hurt(p, w, t, s.damage() / 2)) {
                        burst(w, t, particles, 12);
                        break;
                    }
                }
            }
            default -> {}
        }
    }

    static void area(Player p, World w, WeaponCatalog.Spec s) {
        for (LivingEntity t : near(p, w, s.range())) {
            if (!hurt(p, w, t, s.damage())) continue;
            switch (s.skill()) {
                case BASALT_WAVE -> pushAway(t, p, 0.8, 0.23);
                case STORM_CUT -> pushAway(t, p, 1.3, 0.24);
                case FROST_FIELD -> effect(t, PotionEffectType.SLOWNESS, 100, 1);
                case OBSIDIAN_CLEAVE -> effect(t, PotionEffectType.WEAKNESS, 100, 0);
                case GRAVITY_SMASH -> pushAway(t, p, 0.5, 1.05);
                default -> {}
            }
        }
        Particle fx = switch (s.skill()) {
            case FROST_FIELD -> Particle.SNOWFLAKE;
            case GRAVITY_SMASH -> Particle.ENCHANTMENT_TABLE;
            case STORM_CUT -> Particle.CLOUD;
            case OBSIDIAN_CLEAVE -> Particle.SWEEP_ATTACK;
            default -> Particle.SCRAPE;
        };
        for (int i = 0; i < 24; i++) {
            double a = 2 * Math.PI * i / 24;
            w.spawnParticle(fx, p.getX() + s.range() * Math.cos(a), p.getY() + 0.25, p.getZ() + s.range() * Math.sin(a),
                    1, 0.05, 0.05, 0.05, 0);
        }
    }

    // Begrenzte Suche, lädt nie Chunks und baut nichts ab.
    static void radar(Player p, World w, WeaponCatalog.Spec s) {
        int r = (int) s.range();
        int bestDistance = r * r + 1;
        int px = p.getLocation().getBlockX();
        int py = p.getLocation().getBlockY();
        int pz = p.getLocation().getBlockZ();
        Block best = null;
        for (int x = px - r; x <= px + r; x++) {
            for (int z = pz - r; z <= pz + r; z++) {
                if (!w.isChunkLoaded(x >> 4, z >> 4)) continue;
                int horiz = (x - px) * (x - px) + (z - pz) * (z - pz);
                for (int y = Math.max(w.getMinHeight(), py - r); y <= Math.min(w.getMaxHeight(), py + r); y++) {
                    int dist = horiz + (y - py) * (y - py);
                    if (dist >= bestDistance) continue;
                    Block bp = w.getBlockAt(x, y, z);
                    if (matchesRadar(s.skill(), bp.getType())) {
                        best = bp;
                        bestDistance = dist;
                    }
                }
            }
        }
        if (best == null) {
            p.sendActionBar(Component.text("§7Kein passendes Erz im Radius " + r + " gefunden."));
        } else {
            p.sendActionBar(Component.text("§bErz gefunden: " + prettyName(best.getType())
                    + " §7| §f" + best.getX() + " " + best.getY() + " " + best.getZ()));
        }
    }

    static boolean matchesRadar(WeaponCatalog.Skill skill, Material t) {
        return switch (skill) {
            case COPPER_RADAR -> t == Material.COPPER_ORE || t == Material.DEEPSLATE_COPPER_ORE;
            case CRYSTAL_RADAR -> t == Material.IRON_ORE || t == Material.DEEPSLATE_IRON_ORE
                    || t == Material.GOLD_ORE || t == Material.DEEPSLATE_GOLD_ORE || t == Material.NETHER_GOLD_ORE;
            case AETHER_RADAR -> t == Material.DIAMOND_ORE || t == Material.DEEPSLATE_DIAMOND_ORE
                    || t == Material.EMERALD_ORE || t == Material.DEEPSLATE_EMERALD_ORE
                    || t == Material.ANCIENT_DEBRIS;
            default -> false;
        };
    }

    static String prettyName(Material t) {
        String n = t.name().toLowerCase().replace('_', ' ');
        return n.substring(0, 1).toUpperCase() + n.substring(1);
    }

    static void magnet(Player p, World w, double radius) {
        List<Item> items = w.getNearbyEntitiesByType(Item.class, p.getLocation(), radius,
                e -> e.isAlive() && p.getLocation().distanceSquared(e.getLocation()) <= radius * radius);
        items.stream().sorted(Comparator.comparingDouble(e -> p.getLocation().distanceSquared(e.getLocation())))
                .limit(24).forEach(item -> {
                    Vector delta = new Vector(p.getX() - item.getX(), p.getY() + 0.45 - item.getY(), p.getZ() - item.getZ());
                    item.setVelocity(delta.normalize().multiply(1.05));
                });
        burst(w, p, Particle.ENCHANTMENT_TABLE, 25);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (!NixoriaConfig.isEnabled()) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == org.bukkit.GameMode.CREATIVE) return;
        var specOpt = WeaponCatalog.fromStack(player.getInventory().getItemInMainHand(), plugin);
        if (specOpt.isEmpty()) return;
        var skill = specOpt.get().skill();
        if (skill != WeaponCatalog.Skill.FIELD_HEAL && skill != WeaponCatalog.Skill.SEED_MAGNET
                && skill != WeaponCatalog.Skill.SOLAR_HARVEST) return;
        Block block = event.getBlock();
        BlockData data = block.getBlockData();
        if (!(data instanceof Ageable ageable) || ageable.getAge() < ageable.getMaximumAge()) return;
        Material seed = seedFor(block.getType());
        if (seed == null) return;
        Location loc = block.getLocation();
        World world = block.getWorld();
        Bukkit.getScheduler().runTaskLater(plugin, () -> replant(player, world, loc, data, seed), 1L);
    }

    static Material seedFor(Material type) {
        if (type == Material.WHEAT) return Material.WHEAT_SEEDS;
        if (type == Material.BEETROOTS) return Material.BEETROOT_SEEDS;
        if (type == Material.CARROTS) return Material.CARROT;
        if (type == Material.POTATOES) return Material.POTATO;
        return null;
    }

    static void replant(Player player, World world, Location loc, BlockData cropData, Material seed) {
        if (!NixoriaConfig.isEnabled() || player.getGameMode() == org.bukkit.GameMode.CREATIVE) return;
        Block block = world.getBlockAt(loc);
        if (!block.getType().isAir()) return;
        if (block.getRelative(BlockFace.DOWN).getType() != Material.FARMLAND) return;
        if (!(cropData instanceof Ageable ageable)) return;
        ageable.setAge(0);
        var inv = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack seeds = inv.getItem(slot);
            if (seeds != null && !seeds.getType().isAir() && seeds.getType() == seed) {
                block.setBlockData(ageable);
                seeds.setAmount(seeds.getAmount() - 1);
                if (seeds.getAmount() <= 0) inv.setItem(slot, null);
                world.spawnParticle(Particle.VILLAGER_HAPPY, loc.getX() + 0.5, loc.getY() + 0.3, loc.getZ() + 0.5,
                        4, 0.2, 0.1, 0.2, 0);
                return;
            }
        }
    }

    static boolean eligible(Player p, LivingEntity t) {
        if (t == p || !t.isAlive() || t.isDead() || t.isSpectator()) return false;
        if (p.isTeammate(t)) return false;
        if (t instanceof Player other && (other.getGameMode() == org.bukkit.GameMode.CREATIVE || !p.canSee(other))) return false;
        return p.canSee(t);
    }

    static List<LivingEntity> near(Player p, World w, double radius) {
        List<LivingEntity> out = new ArrayList<>(w.getNearbyEntitiesByType(LivingEntity.class,
                p.getLocation(), radius,
                t -> eligible(p, t) && p.getLocation().distanceSquared(t.getLocation()) <= radius * radius));
        out.sort(Comparator.comparingDouble(t -> p.getLocation().distanceSquared(t.getLocation())));
        return out.stream().limit(8).toList();
    }

    static LivingEntity aimed(Player p, World w, double radius) {
        Location start = p.getEyeLocation();
        Vector dir = p.getEyeLocation().getDirection().normalize();
        RayTraceResult hit = w.rayTraceEntities(start, dir, radius, 0.25);
        if (hit == null || hit.getHitEntity() == null) return null;
        if (hit.getHitEntity() instanceof LivingEntity living && eligible(p, living)) return living;
        return null;
    }

    static boolean hurt(Player p, World w, LivingEntity t, float damage) {
        return damage > 0 && eligible(p, t) && t.damage(damage, p);
    }

    static void effect(LivingEntity e, PotionEffectType type, int ticks, int amplifier) {
        e.addPotionEffect(new PotionEffect(type, ticks, amplifier));
    }

    static void dash(Player p, double speed, double up) {
        Vector v = p.getEyeLocation().getDirection().normalize().multiply(speed);
        p.setVelocity(p.getVelocity().add(v).add(new Vector(0, up, 0)));
    }

    static Vector center(LivingEntity e) {
        return new Vector(e.getX(), e.getY() + e.getHeight() * 0.6, e.getZ());
    }

    static void pushAway(LivingEntity target, LivingEntity origin, double amount, double up) {
        Vector dir = center(target).subtract(center(origin)).normalize().multiply(amount);
        target.setVelocity(target.getVelocity().add(dir).add(new Vector(0, up, 0)));
    }

    static void burst(World w, LivingEntity e, Particle type, int count) {
        w.spawnParticle(type, e.getX(), e.getY() + e.getHeight() * 0.55, e.getZ(), count, 0.9, 0.55, 0.9, 0.025);
    }

    static void beam(World w, Player p, LivingEntity target, double range, Particle particle) {
        Location from = p.getEyeLocation();
        double len = target == null ? Math.min(range, 6) : from.distance(center(target).toLocation(w));
        Vector dir = target == null ? p.getEyeLocation().getDirection().normalize()
                : center(target).subtract(from.toVector()).normalize();
        for (double d = 0.5; d <= len; d += 0.75) {
            Vector pos = from.toVector().add(dir.clone().multiply(d));
            w.spawnParticle(particle, pos.getX(), pos.getY(), pos.getZ(), 1, 0.03, 0.03, 0.03, 0);
        }
    }
}
