package net.nixoria.drill;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import net.nixoria.NixoriaUtilsPlugin;

/**
 * Drehanimation für Bohrer — emuliert DrillClient/DrillSpin über Resource-Pack + CustomModelData.
 * Original: clientseitiger RotatingModel mit 90°/s idle, 1440°/s mining, smooth Blend (-expm1).
 * Plugin-Ansatz: 8 Frames (45° Schritte) via minecraft:select auf custom_model_data 0-7.
 * Head-Modelle sind in texturepack als jayjay_drill_v1_head_0..7 etc. vorhanden (tools/animate_drills.py).
 * Mining-Erkennung via BlockDamageEvent + Arm-Swing, Verlangsamung nach 200ms Inaktivität.
 * Task läuft jede 2 Ticks (10Hz) idle, elke Tick (20Hz) mining → 900°/s max (20fps*45°) vs 1440°/s original.
 * Für GUI (Inventar offen) bleibt Animation stehen wie im Original (display==GUI → return).
 */
public final class DrillAnimation implements Listener {
    private static final int FRAMES = 8;
    private static final double IDLE_SPEED = 90.0;
    private static final double MINING_SPEED = 1440.0;

    private final NixoriaUtilsPlugin plugin;
    private final Map<UUID, SpinState> states = new HashMap<>();
    private final Map<UUID, Long> miningUntil = new HashMap<>();

    private static final class SpinState {
        double angle = 0;
        double speed = IDLE_SPEED;
        long prevNanos = Long.MIN_VALUE;
    }

    public DrillAnimation(NixoriaUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockDamage(BlockDamageEvent event) {
        // Jeder Damage-Tick = Spieler hämmert auf Block mit Bohrer
        ItemStack held = event.getPlayer().getInventory().getItemInMainHand();
        if (DrillManager.infoOfStack(held, plugin) != null) {
            miningUntil.put(event.getPlayer().getUniqueId(), System.nanoTime() + 200_000_000L); // 200ms
        }
    }

    @EventHandler
    public void onBlockDamageAbort(BlockDamageAbortEvent event) {
        // Optional: abort löst mining-Ende schneller aus — wir lassen natürlichen Timeout
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Player p = event.getPlayer();
        ItemStack held = p.getInventory().getItemInMainHand();
        if (DrillManager.infoOfStack(held, plugin) != null) {
            // Nur wenn er schlägt und Bohrer hält, kurz als mining werten (für schnellen Start)
            miningUntil.put(p.getUniqueId(), System.nanoTime() + 120_000_000L);
        }
    }

    private boolean isMining(Player p) {
        Long until = miningUntil.get(p.getUniqueId());
        return until != null && System.nanoTime() < until;
    }

    public void start() {
        // 2-Tick Task (100ms) — interpoliert intern mit dt=0.05-0.1, also smooth
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 2L, 2L);
        // Zusätzlicher schneller Tick während Mining für höhere FPS (20Hz)
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (isMining(p)) tickOne(p, true);
            }
        }, 1L, 1L);
    }

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            // Inventar offen → wie Original GUI: keine Animation (head bleibt stehen)
            // Wir erkennen via openInventory type != CRAFTING
            try {
                if (p.getOpenInventory() != null && p.getOpenInventory().getType() != org.bukkit.event.inventory.InventoryType.CRAFTING
                        && p.getOpenInventory().getType() != org.bukkit.event.inventory.InventoryType.CREATIVE) {
                    continue;
                }
            } catch (Throwable ignored) {}
            tickOne(p, false);
        }
    }

    private void tickOne(Player p, boolean fastOnly) {
        // Nur Haupt- und Nebenhand animieren (wie Original: Held & placed, nicht GUI)
        for (ItemStack stack : new ItemStack[]{p.getInventory().getItemInMainHand(), p.getInventory().getItemInOffHand()}) {
            if (stack == null || stack.getType().isAir()) continue;
            if (DrillManager.infoOfStack(stack, plugin) == null) continue;
            boolean mining = isMining(p);
            // Im fastOnly-Tick nur mining updaten, idle skip
            if (fastOnly && !mining) continue;
            if (!fastOnly && mining) continue; // mining wird im 1-Tick Task gehandelt

            SpinState s = states.computeIfAbsent(p.getUniqueId(), k -> new SpinState());
            long now = System.nanoTime();
            if (s.prevNanos != Long.MIN_VALUE) {
                double dt = Math.max(0, Math.min(0.10, (now - s.prevNanos) / 1e9));
                double target = mining ? MINING_SPEED : IDLE_SPEED;
                double blend = -Math.expm1(-12 * dt);
                s.angle = (s.angle + target * dt + (s.speed - target) * blend / 12) % 360;
                s.speed += (target - s.speed) * blend;
            }
            s.prevNanos = now;
            int frame = ((int) Math.floor(s.angle / (360.0 / FRAMES))) % FRAMES + FRAMES) % FRAMES;
            setFrame(stack, frame);
        }
        // Für Zuschauer: andere Spieler sehen Bohrer in fremder Hand als idle-drehend (wie Original: (now-START)*IDLE %360)
        // Wir emulieren das als globalen Spin für alle nicht-lokalen: jeder Tick alle Bohrer in Inventaren leicht weiterdrehen
        // Aber zu viel Update-Cost, daher lassen wir nur gehaltene zählen — Zuschauer sehen trotzdem Animation da custom_model_data am ItemStack klebt
    }

    static void setFrame(ItemStack stack, int frame) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return;
        // Paper 1.21.11: setCustomModelData(Integer) noch vorhanden (legacy), neuer Weg setCustomModelDataComponent
        // Versuche beides via Reflektion für Kompatibilität 26.2
        try {
            // Neuer API (1.21.5+): CustomModelDataComponent
            // Versuche setCustomModelData(Integer) zuerst
            var m = meta.getClass().getMethod("setCustomModelData", Integer.class);
            Integer cur = null;
            try { cur = (Integer) meta.getClass().getMethod("getCustomModelData").invoke(meta); } catch (Throwable ignored) {}
            if (cur != null && cur == frame) return; // kein Update nötig
            m.invoke(meta, frame);
            stack.setItemMeta(meta);
            return;
        } catch (NoSuchMethodException e) {
            // Fallback: primitive int
            try {
                var m2 = meta.getClass().getMethod("setCustomModelData", int.class);
                m2.invoke(meta, frame);
                stack.setItemMeta(meta);
                return;
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        // Letzter Fallback: PDC-basiert geht nicht für model dispatch — ignoriere
    }

    public static void initFrame(ItemStack stack) {
        // Beim Erstellen auf 0 setzen
        setFrame(stack, 0);
    }
}
