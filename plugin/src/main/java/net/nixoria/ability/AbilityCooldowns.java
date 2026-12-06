package net.nixoria.ability;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-seitige Fähigkeits-Abklingzeiten, getrennt vom normalen Item-Gebrauch. */
final class AbilityCooldowns {
    private final Map<UUID, Map<String, Long>> timers = new HashMap<>();

    long remainingMillis(UUID player, String ability, long now) {
        return Math.max(0, timers.getOrDefault(player, Map.of()).getOrDefault(ability, 0L) - now);
    }

    boolean start(UUID player, String ability, long now, long durationMillis) {
        if (durationMillis <= 0 || remainingMillis(player, ability, now) > 0) return false;
        timers.values().forEach(m -> m.entrySet().removeIf(e -> e.getValue() <= now));
        timers.entrySet().removeIf(e -> e.getValue().isEmpty());
        timers.computeIfAbsent(player, k -> new HashMap<>()).put(ability, now + durationMillis);
        return true;
    }
}
