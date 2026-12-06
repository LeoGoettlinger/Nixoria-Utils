package net.nixoria.items;
import java.util.*;
/** Server-owned power cooldowns, separate from ordinary item use (bows, rods etc.). */
final class AbilityCooldowns {
    private final Map<UUID,Map<String,Long>> timers = new HashMap<>();
    long remaining(UUID player,String ability,long now){
        return Math.max(0, timers.getOrDefault(player,Map.of()).getOrDefault(ability,0L)-now);
    }
    boolean start(UUID player,String ability,long now,long duration){
        if(duration<=0 || remaining(player,ability,now)>0)return false;
        timers.values().forEach(m->m.entrySet().removeIf(e->e.getValue()<=now));
        timers.entrySet().removeIf(e->e.getValue().isEmpty());
        timers.computeIfAbsent(player,k->new HashMap<>()).put(ability,now+duration);
        return true;
    }
}
