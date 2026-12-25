package com.theomastix.arrowhitmarker.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

public class ShotTracker {
    // projectile id -> was it fired from a crossbow (keeps the latest 256)
    private static final Map<Integer, Boolean> SHOTS = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Boolean> eldest) {
            return size() > 256;
        }
    };

    public static void onSpawn(int entityId, int ownerData, LocalPlayer player) {
        if (ownerData != player.getId()) {
            SHOTS.remove(entityId);
            return;
        }
        SHOTS.put(entityId, isHoldingCrossbow(player));
    }

    public static Iterable<Integer> ids() {
        return SHOTS.keySet();
    }

    public static boolean isMine(int projectileId) {
        return SHOTS.containsKey(projectileId);
    }

    public static boolean isCrossbow(int projectileId) {
        return SHOTS.getOrDefault(projectileId, false);
    }

    private static boolean isHoldingCrossbow(LocalPlayer player) {
        if (player.getMainHandItem().is(Items.CROSSBOW)) return true;
        if (player.getMainHandItem().is(Items.BOW)) return false;
        return player.getOffhandItem().is(Items.CROSSBOW);
    }
}