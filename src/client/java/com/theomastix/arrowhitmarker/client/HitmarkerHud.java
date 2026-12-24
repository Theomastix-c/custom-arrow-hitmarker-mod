package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.Holder;

public class HitmarkerHud {
    private static final long DURATION_MS = 300;
    private static long hitTime = 0;

    public static void trigger(boolean playSound) {
        hitTime = System.currentTimeMillis();

        if (playSound) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(Holder.direct(SoundEvents.ARROW_HIT_PLAYER), 1.0F, 0.5F));
        }
    }

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("arrowhitmarker", "hitmarker"),
                (graphics) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        long age = System.currentTimeMillis() - hitTime;
        if (age >= DURATION_MS) return;

        int alpha = (int) (255 * (1 - (double) age / DURATION_MS));
        if (alpha < 8) return;
        int color = (alpha << 24) | 0xFFFFFF;

        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2;

        // four short diagonal lines around the crosshair
        for (int i = 4; i <= 8; i++) {
            graphics.fill(x - i, y - i, x - i + 1, y - i + 1, color);
            graphics.fill(x + i, y - i, x + i + 1, y - i + 1, color);
            graphics.fill(x - i, y + i, x - i + 1, y + i + 1, color);
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
        }
    }
}