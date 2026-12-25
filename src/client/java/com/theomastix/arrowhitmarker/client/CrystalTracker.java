package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

// Crystals send no damage event, so a hit is: a crystal disappears where our projectile should be.
// Far away the game stops showing the projectile, so we calculate the rest of its flight.
public class CrystalTracker {
    // the last time we saw one of our projectiles in flight
    private record Shot(Vec3 position, Vec3 velocity, HitmarkerConfig.Style style, int tick) {}

    private static final Map<Integer, Shot> SHOTS = new LinkedHashMap<>();
    private static final int MEMORY_TICKS = 200; // 10 seconds
    private static final int SLACK_TICKS = 10;   // allows for lag
    private static ClientLevel lastLevel;
    private static int tick = 0;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var level = client.level;
            if (level != lastLevel) {
                SHOTS.clear();
                lastLevel = level;
            }
            if (level == null) return;

            tick++;
            SHOTS.values().removeIf(shot -> tick - shot.tick() > MEMORY_TICKS);

            var config = HitmarkerConfig.get();
            for (int id : ShotTracker.ids()) {
                if (!(level.getEntity(id) instanceof AbstractArrow arrow)) continue;

                Vec3 velocity = arrow.getDeltaMovement();
                // stuck or barely moving: keep the last flying position, since
                // a trident bounces off a crystal before the crystal is removed
                if (velocity.lengthSqr() < 0.25) continue;

                var style = arrow instanceof ThrownTrident ? config.trident
                        : ShotTracker.isCrossbow(id) ? config.crossbow
                        : config.bow;
                SHOTS.put(id, new Shot(arrow.position(), velocity, style, tick));
            }
        });
    }

    // called just before the client removes an entity
    public static void onRemove(EndCrystal crystal) {
        var config = HitmarkerConfig.get();
        var level = lastLevel;
        if (!config.crystal.enabled || level == null) return;

        for (Shot shot : SHOTS.values()) {
            if (reaches(level, shot, crystal)) {
                HitmarkerHud.trigger(shot.style().with(config.crystal), true);
                return;
            }
        }
    }

    // would this shot be at the crystal about now?
    private static boolean reaches(ClientLevel level, Shot shot, EndCrystal crystal) {
        Vec3 center = crystal.getBoundingBox().getCenter();
        int elapsed = tick - shot.tick();
        Vec3 position = shot.position();
        Vec3 velocity = shot.velocity();

        // just behind the last sighting
        if (elapsed <= SLACK_TICKS
                && distance(center, position.subtract(velocity.scale(2)), position) <= 2.5) {
            return true;
        }

        for (int step = 0; step <= elapsed + SLACK_TICKS; step++) {
            Vec3 next = position.add(velocity);
            var block = level.clip(new ClipContext(position, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, crystal));
            boolean blocked = block.getType() != HitResult.Type.MISS;
            Vec3 end = blocked ? block.getLocation() : next;

            if (step >= elapsed - SLACK_TICKS && distance(center, position, end) <= 2.5) return true;
            if (blocked) return false;

            position = next;
            velocity = velocity.scale(0.99).add(0, -0.05, 0); // arrow drag and gravity
        }
        return false;
    }

    private static double distance(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        if (line.lengthSqr() == 0) return point.distanceTo(from);
        double t = point.subtract(from).dot(line) / line.lengthSqr();
        t = Math.max(0, Math.min(1, t));
        return point.distanceTo(from.add(line.scale(t)));
    }
}