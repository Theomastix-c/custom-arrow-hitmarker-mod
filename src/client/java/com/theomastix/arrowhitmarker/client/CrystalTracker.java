package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

// Crystals send no damage event, so a hit is: a crystal disappears next to our projectile
public class CrystalTracker {
    // where one of our projectiles has just been and is about to be
    private record Path(Vec3 from, Vec3 to, HitmarkerConfig.Style style, int tick) {}

    private static final List<Path> PATHS = new ArrayList<>();
    private static ClientLevel lastLevel;
    private static int tick = 0;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var level = client.level;
            if (level != lastLevel) {
                PATHS.clear();
                lastLevel = level;
            }
            if (level == null) return;

            tick++;
            PATHS.removeIf(path -> tick - path.tick() > 10);

            var config = HitmarkerConfig.get();
            for (int id : ShotTracker.ids()) {
                if (!(level.getEntity(id) instanceof AbstractArrow arrow)) continue;

                Vec3 velocity = arrow.getDeltaMovement();
                if (velocity.lengthSqr() < 0.25) continue; // stuck or barely moving

                var style = arrow instanceof ThrownTrident ? config.trident
                        : ShotTracker.isCrossbow(id) ? config.crossbow
                        : config.bow;
                Vec3 reach = velocity.scale(2);
                PATHS.add(new Path(arrow.position().subtract(reach),
                        arrow.position().add(reach), style, tick));
            }
        });
    }

    // called just before the client removes an entity
    public static void onRemove(EndCrystal crystal) {
        var config = HitmarkerConfig.get();
        if (!config.crystal.enabled) return;

        Vec3 center = crystal.getBoundingBox().getCenter();
        // newest first, so the latest shot decides the style
        for (int i = PATHS.size() - 1; i >= 0; i--) {
            Path path = PATHS.get(i);
            if (distance(center, path.from(), path.to()) <= 2.5) {
                HitmarkerHud.trigger(path.style().with(config.crystal), true);
                return;
            }
        }
    }

    private static double distance(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        double t = point.subtract(from).dot(line) / line.lengthSqr();
        t = Math.max(0, Math.min(1, t));
        return point.distanceTo(from.add(line.scale(t)));
    }
}