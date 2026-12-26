package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public class KillTracker {
    private static class Watch {
        final HitmarkerConfig.Style hitStyle;
        final String name;
        int ticks = 0;

        Watch(HitmarkerConfig.Style hitStyle, String name) {
            this.hitStyle = hitStyle;
            this.name = name;
        }
    }

    private static final Map<Integer, Watch> WATCHED = new HashMap<>();

    public static void watch(int entityId, HitmarkerConfig.Style hitStyle, String name) {
        WATCHED.put(entityId, new Watch(hitStyle, name));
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
                Watch watch = entry.getValue();
                watch.ticks++;

                if (level.getEntity(entry.getKey()) instanceof LivingEntity target
                        && target.isDeadOrDying()) {
                    HitmarkerHud.trigger(HitmarkerConfig.get().kill, true, "Killed " + watch.name);
                    iterator.remove();
                    continue;
                }

                // still alive after 2 ticks: show the normal hit
                if (watch.ticks == 2) HitmarkerHud.trigger(watch.hitStyle, true, "Hit " + watch.name);
                if (watch.ticks >= 10) iterator.remove();
            }
        });
    }
}