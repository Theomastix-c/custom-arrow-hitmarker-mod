package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public class KillTracker {
    // target id -> ticks left to watch it
    private static final Map<Integer, Integer> WATCHED = new HashMap<>();

    public static void watch(int entityId) {
        WATCHED.put(entityId, 10);
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var level = client.level;
            if (level == null) {
                WATCHED.clear();
                return;
            }

            var iterator = WATCHED.entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                if (level.getEntity(entry.getKey()) instanceof LivingEntity target
                        && target.isDeadOrDying()) {
                    HitmarkerHud.trigger(HitmarkerConfig.get().kill, true);
                    iterator.remove();
                } else if (entry.getValue() <= 1) {
                    iterator.remove();
                } else {
                    entry.setValue(entry.getValue() - 1);
                }
            }
        });
    }
}