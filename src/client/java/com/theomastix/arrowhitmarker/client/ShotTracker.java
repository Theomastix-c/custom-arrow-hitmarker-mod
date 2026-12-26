package com.theomastix.arrowhitmarker.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

public class ShotTracker {
    // our projectile id -> which weapon it came from (keeps the latest 256)
    private static final Map<Integer, String> SHOTS = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, String> eldest) {
            return size() > 256;
        }
    };

    public static void onSpawn(int entityId, int ownerData, LocalPlayer player) {
        SHOTS.remove(entityId);
        var level = Minecraft.getInstance().level;
        if (ownerData != player.getId() || level == null) return;

        var entity = level.getEntity(entityId);
        if (entity == null) return;

        String type = EntityType.getKey(entity.getType()).getPath();
        if (type.equals("snowball")) SHOTS.put(entityId, "snowball");
        else if (type.equals("ice_ball")) SHOTS.put(entityId, "iceball");
        else if (type.equals("trident")) SHOTS.put(entityId, "trident");
        else if (type.endsWith("arrow")) {
            SHOTS.put(entityId, isHoldingCrossbow(player) ? "crossbow" : "bow");
        }
    }

    // null if the projectile is not one of ours
    public static String kind(int projectileId) {
        return SHOTS.get(projectileId);
    }

    public static HitmarkerConfig.Style styleFor(HitmarkerConfig config, String kind) {
        return switch (kind) {
            case "crossbow" -> config.crossbow;
            case "trident" -> config.trident;
            case "snowball" -> config.snowball;
            case "iceball" -> config.iceball;
            default -> config.bow;
        };
    }

    public static Iterable<Integer> ids() {
        return SHOTS.keySet();
    }

    private static boolean isHoldingCrossbow(LocalPlayer player) {
        if (player.getMainHandItem().is(Items.CROSSBOW)) return true;
        if (player.getMainHandItem().is(Items.BOW)) return false;
        return player.getOffhandItem().is(Items.CROSSBOW);
    }
}