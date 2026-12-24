package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public class HitmarkerHud {
    private static HitmarkerConfig.Style style;
    private static long hitTime = 0;

    public static void trigger(HitmarkerConfig.Style hitStyle, boolean allowSound) {
        style = hitStyle;
        hitTime = System.currentTimeMillis();

        if (allowSound && style.sound) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(Holder.direct(SoundEvents.ARROW_HIT_PLAYER),
                            style.pitch, style.volume));
        }
    }

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("arrowhitmarker", "hitmarker"),
                (graphics) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        if (style == null) return;

        long age = System.currentTimeMillis() - hitTime;
        if (age >= style.durationMs) return;

        int alpha = (int) (255 * (1 - (double) age / style.durationMs));
        if (alpha < 8) return;
        int color = (alpha << 24) | style.rgb();

        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2;

        for (int i = style.gap; i < style.gap + style.length; i++) {
            graphics.fill(x - i, y - i, x - i + 1, y - i + 1, color);
            graphics.fill(x + i, y - i, x + i + 1, y - i + 1, color);
            graphics.fill(x - i, y + i, x - i + 1, y + i + 1, color);
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, color);
        }
    }
}