package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

// Crystals and target blocks send no damage event, so a hit is: a crystal disappears or a
// target block powers up where our projectile should be.
// Far away the game stops showing the projectile, so we calculate the rest of its flight.
public class CrystalTracker {
    // the last time we saw one of our projectiles in flight
    private record Shot(int id, Vec3 position, Vec3 velocity, HitmarkerConfig.Style style, int tick,
                        boolean burning) {}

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

            for (int id : ShotTracker.ids()) record(id);
        });
    }

    // also called when a projectile spawns, so point-blank shots are not missed
    public static void record(int id) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(id) instanceof AbstractArrow arrow)) return;
        if (!ShotTracker.isMine(id)) return;

        // stuck or barely moving: keep the last flying position, since
        // a trident bounces off a crystal before the crystal is removed
        Vec3 velocity = arrow.getDeltaMovement();
        if (velocity.lengthSqr() < 0.25) return;

        var config = HitmarkerConfig.get();
        var style = arrow instanceof ThrownTrident ? config.trident
                : ShotTracker.isCrossbow(id) ? config.crossbow
                : config.bow;
        boolean burning = arrow.isOnFire() || (SHOTS.containsKey(id) && SHOTS.get(id).burning());
        SHOTS.put(id, new Shot(id, arrow.position(), velocity, style, tick, burning));
    }

    public static void onTargetBlock(BlockPos pos, int power) {
        var config = HitmarkerConfig.get();
        var target = power == 15 && config.bullseye.enabled ? config.bullseye : config.targetBlock;
        onBlockHit(pos, target, false, power == 15 ? "Bullseye!" : "Target Hit");
    }

    public static void onTnt(BlockPos pos) {
        onBlockHit(pos, HitmarkerConfig.get().tnt, true, "TNT Lit!");
    }

    public static void onBell(BlockPos pos) {
        onBlockHit(pos, HitmarkerConfig.get().bell, false, "Bell Rung!");
    }

    private static void onBlockHit(BlockPos pos, HitmarkerConfig.Extra target, boolean needsFire,
                                   String text) {
        var level = Minecraft.getInstance().level;
        var player = Minecraft.getInstance().player;
        if (!target.enabled || level == null || player == null || level != lastLevel) return;

        var iterator = SHOTS.values().iterator();
        while (iterator.hasNext()) {
            Shot shot = iterator.next();
            // the flame may only reach us after the arrow spawns, so check again now
            boolean burning = shot.burning()
                    || (level.getEntity(shot.id()) instanceof AbstractArrow arrow && arrow.isOnFire());
            if (needsFire && !burning) continue;
            if (hitsBlock(level, shot, Vec3.atCenterOf(pos), player)) {
                iterator.remove(); // one marker per shot
                HitmarkerHud.trigger(target.apply(shot.style()), true, text);
                return;
            }
        }
    }

    // follows the shot until it runs into a block, and checks it is this one
    private static boolean hitsBlock(ClientLevel level, Shot shot, Vec3 center, Entity viewer) {
        int elapsed = tick - shot.tick();
        Vec3 position = shot.position();
        Vec3 velocity = shot.velocity();

        for (int step = 0; step <= elapsed + SLACK_TICKS; step++) {
            Vec3 next = position.add(velocity);
            var block = level.clip(new ClipContext(position, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
            if (block.getType() != HitResult.Type.MISS) {
                return step >= elapsed - SLACK_TICKS && block.getLocation().distanceTo(center) <= 1.2;
            }
            position = next;
            velocity = velocity.scale(0.99).add(0, -0.05, 0);
        }
        return false;
    }

    // called just before the client removes an entity
    public static void onRemove(EndCrystal crystal) {
        var config = HitmarkerConfig.get();
        var level = lastLevel;
        if (!config.crystal.enabled || level == null) return;

        for (Shot shot : SHOTS.values()) {
            if (reaches(level, shot, crystal)) {
                HitmarkerHud.trigger(config.crystal.apply(shot.style()), true, "Crystal Popped!");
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
        t = Math.clamp(t, 0.0, 1.0);
        return point.distanceTo(from.add(line.scale(t)));
    }
}