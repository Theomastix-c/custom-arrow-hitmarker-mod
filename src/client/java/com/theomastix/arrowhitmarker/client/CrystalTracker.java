package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

// Blocks and crystals send no damage event, so hits are matched against our projectile's flight path.
public class CrystalTracker {
    private record Shot(int id, Vec3 position, Vec3 velocity, HitmarkerConfig.Style style, int tick,
                        boolean burning, double gravity) {}

    private static final Map<Integer, Shot> SHOTS = new LinkedHashMap<>();
    private static final int MEMORY_TICKS = 200;
    private static final int SLACK_TICKS = 10;
    private static ClientLevel lastLevel;
    private static final LinkedHashSet<Integer> HANDLED = new LinkedHashSet<>();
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

    public static void record(int id) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var entity = level.getEntity(id);
        String kind = ShotTracker.kind(id);
        if (entity == null || kind == null) return;

        // keep the last flying position: a trident bounces off before the crystal is removed
        Vec3 velocity = entity.getDeltaMovement();
        if (velocity.lengthSqr() < 0.25) return;

        var style = ShotTracker.styleFor(HitmarkerConfig.get(), kind);
        double gravity = kind.equals("snowball") || kind.equals("iceball") ? 0.03 : 0.05;
        boolean burning = entity.isOnFire() || (SHOTS.containsKey(id) && SHOTS.get(id).burning());
        SHOTS.put(id, new Shot(id, entity.position(), velocity, style, tick, burning, gravity));
    }

    public static void markHandled(int projectileId) {
        HANDLED.add(projectileId);
        if (HANDLED.size() > 256) HANDLED.removeFirst();
    }

    public static void hitEntity(Entity entity, int entityId, String kind) {
        var config = HitmarkerConfig.get();
        var target = entity instanceof Player ? config.player : config.mob;
        var style = ShotTracker.styleFor(config, kind);
        if (!target.enabled || !style.enabled) return;

        String name = entity == null ? "target" : entity.getName().getString();
        if (config.killEnabled) {
            KillTracker.watch(entityId, style.with(target), name);
        } else {
            HitmarkerHud.trigger(style.with(target), true, "Hit " + name);
        }
    }

    // Backup: during damage immunity a stronger arrow hurts without a damage event.
    public static void onProjectileRemoved(int id) {
        String kind = ShotTracker.kind(id);
        if (!"bow".equals(kind) && !"crossbow".equals(kind)) return;
        if (HANDLED.contains(id)) return;

        var level = Minecraft.getInstance().level;
        var player = Minecraft.getInstance().player;
        Shot shot = SHOTS.get(id);
        if (level == null || player == null || shot == null || tick - shot.tick() > 20) return;

        var arrow = level.getEntity(id);
        // far arrows are also removed just for going out of view
        if (arrow == null || arrow.distanceTo(player) > 56) return;

        Vec3 from = shot.position().subtract(shot.velocity());
        Vec3 to = shot.position().add(shot.velocity().scale(2));
        var nearby = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                e -> e != player && !(e instanceof ArmorStand));
        for (LivingEntity entity : nearby) {
            var box = entity.getBoundingBox().inflate(0.5);
            if (box.contains(from) || box.clip(from, to).isPresent()) {
                markHandled(id);
                hitEntity(entity, entity.getId(), kind);
                return;
            }
        }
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
            var entity = level.getEntity(shot.id());
            boolean burning = shot.burning() || (entity != null && entity.isOnFire());
            if (needsFire && !burning) continue;
            if (hitsBlock(level, shot, Vec3.atCenterOf(pos), player)) {
                iterator.remove();
                HitmarkerHud.trigger(target.apply(shot.style()), true, text);
                return;
            }
        }
    }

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
            velocity = velocity.scale(0.99).add(0, -shot.gravity(), 0);
        }
        return false;
    }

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

    private static boolean reaches(ClientLevel level, Shot shot, EndCrystal crystal) {
        Vec3 center = crystal.getBoundingBox().getCenter();
        int elapsed = tick - shot.tick();
        Vec3 position = shot.position();
        Vec3 velocity = shot.velocity();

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
            velocity = velocity.scale(0.99).add(0, -shot.gravity(), 0);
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