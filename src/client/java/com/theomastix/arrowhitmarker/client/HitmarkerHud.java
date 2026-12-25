package com.theomastix.arrowhitmarker.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class HitmarkerHud {
    private static HitmarkerConfig.Style style;
    private static long hitTime = 0;

    public static void trigger(HitmarkerConfig.Style hitStyle, boolean allowSound) {
        style = hitStyle;
        hitTime = System.currentTimeMillis();
        if (allowSound && style.sound) playSound(style);
    }

    public static void playSound(HitmarkerConfig.Style s) {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(Holder.direct(sound(s.soundType)), s.pitch, s.volume));
    }

    private static SoundEvent sound(String name) {
        return switch (String.valueOf(name)) {
            case "orb" -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
            case "pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
            case "anvil" -> SoundEvents.ANVIL_LAND;
            default -> SoundEvents.ARROW_HIT_PLAYER;
        };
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

        // same math the vanilla crosshair uses, so both share a center
        int x = (graphics.guiWidth() - 15) / 2 + 7;
        int y = (graphics.guiHeight() - 15) / 2 + 7;
        drawShape(graphics, style, x, y, (alpha << 24) | style.rgb());
    }

    public static void drawShape(GuiGraphicsExtractor graphics, HitmarkerConfig.Style s,
                                 int x, int y, int color) {
        int start = s.gap;
        int end = s.gap + s.length;

        switch (String.valueOf(s.design)) {
            case "plus" -> {
                for (int i = start + 2; i < end + 2; i++) {
                    pixel(graphics, x - i, y, color);
                    pixel(graphics, x + i, y, color);
                    pixel(graphics, x, y - i, color);
                    pixel(graphics, x, y + i, color);
                }
            }
            case "corners" -> {
                int edge = end - 2;
                int arm = Math.max(2, s.length - 2);
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        pixel(graphics, x + sx * edge, y + sy * edge, color);
                        for (int i = 1; i < arm; i++) {
                            pixel(graphics, x + sx * (edge - i), y + sy * edge, color);
                            pixel(graphics, x + sx * edge, y + sy * (edge - i), color);
                        }
                    }
                }
            }
            case "circle" -> {
                int radius = end - 1;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dy = -radius; dy <= radius; dy++) {
                        if (Math.round(Math.sqrt(dx * dx + dy * dy)) == radius) {
                            pixel(graphics, x + dx, y + dy, color);
                        }
                    }
                }
            }
            default -> {
                for (int i = start; i < end; i++) {
                    pixel(graphics, x - i, y - i, color);
                    pixel(graphics, x + i, y - i, color);
                    pixel(graphics, x - i, y + i, color);
                    pixel(graphics, x + i, y + i, color);
                }
            }
        }
    }

    private static void pixel(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x, y, x + 1, y + 1, color);
    }
}