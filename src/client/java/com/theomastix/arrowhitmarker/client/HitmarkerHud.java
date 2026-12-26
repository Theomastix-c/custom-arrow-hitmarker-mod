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
    public static final String[] DESIGNS =
            {"x", "plus", "corners", "circle", "burst", "focus", "none"};
    public static final String[] SOUNDS =
            {"arrow", "bell", "pling", "chime", "xylophone", "cowbell", "levelup", "anvil"};

    private static HitmarkerConfig.Style style;
    private static long hitTime = 0;
    private static String caption = "";
    private static int captionColor = 0;
    private static long captionTime = 0;
    public static final String[] CAPTION_POSITIONS =
            {"middle", "top-left", "top-right", "bottom-left", "bottom-right"};
    private static final float CAPTION_SCALE = 0.75F; // smaller than normal text
    private static final int CAPTION_MS = 1500; // longer than the marker, so it can be read

    public static void trigger(HitmarkerConfig.Style hitStyle, boolean allowSound, String text) {
        if (!hitStyle.enabled) return; // this weapon is turned off

        style = hitStyle;
        hitTime = System.currentTimeMillis();
        if (HitmarkerConfig.get().captions) {
            caption = text;
            captionColor = style.rgb();
            captionTime = hitTime;
        }
        if (allowSound && style.sound) playSound(style);
    }

    public static void playSound(HitmarkerConfig.Style s) {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(Holder.direct(sound(s.soundType)), s.pitch, s.volume));
    }

    private static SoundEvent sound(String name) {
        return switch (String.valueOf(name)) {
            case "bell" -> SoundEvents.NOTE_BLOCK_BELL.value();
            case "pling" -> SoundEvents.NOTE_BLOCK_PLING.value();
            case "chime" -> SoundEvents.NOTE_BLOCK_CHIME.value();
            case "xylophone" -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            case "cowbell" -> SoundEvents.NOTE_BLOCK_COW_BELL.value();
            case "levelup" -> SoundEvents.PLAYER_LEVELUP;
            case "anvil" -> SoundEvents.ANVIL_LAND;
            default -> SoundEvents.ARROW_HIT_PLAYER;
        };
    }

    public static void register() {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("arrowhitmarker", "hitmarker"),
                HitmarkerHud::draw);
    }

    private static void drawCaption(GuiGraphicsExtractor graphics) {
        long age = System.currentTimeMillis() - captionTime;
        if (age >= CAPTION_MS || !HitmarkerConfig.get().captions) return;

        // solid at first, then fades out over the last half second
        int alpha = (int) Math.min(255, 255 * (CAPTION_MS - age) / 500);
        if (alpha < 8) return;

        var font = Minecraft.getInstance().font;
        String position = String.valueOf(HitmarkerConfig.get().captionPosition);

        // centre of the text; corners sit 6 pixels in from the screen edges
        float half = font.width(caption) * CAPTION_SCALE / 2;
        float x = position.endsWith("left") ? 6 + half
                : position.endsWith("right") ? graphics.guiWidth() - 6 - half
                : graphics.guiWidth() / 2F;
        float y = position.startsWith("top") ? 6
                : position.startsWith("bottom") ? graphics.guiHeight() - 14
                : graphics.guiHeight() / 2F + 20;

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(CAPTION_SCALE, CAPTION_SCALE);
        graphics.centeredText(font, caption, 0, 0, (alpha << 24) | captionColor);
        graphics.pose().popMatrix();
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        drawCaption(graphics);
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
            case "none" -> {
            }
            case "plus" -> {
                for (int i = start + 2; i < end + 2; i++) {
                    mirrored(graphics, x, y, i, 0, color);
                    mirrored(graphics, x, y, 0, i, color);
                }
            }
            case "corners" -> {
                int edge = end - 2;
                int arm = Math.max(2, s.length - 2);
                for (int i = 0; i < arm; i++) {
                    mirrored(graphics, x, y, edge - i, edge, color);
                    mirrored(graphics, x, y, edge, edge - i, color);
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
            case "burst" -> {
                // long diagonals with short straight lines between them
                for (int i = start; i < end; i++) mirrored(graphics, x, y, i, i, color);
                for (int i = start + 2; i < end; i++) {
                    mirrored(graphics, x, y, i, 0, color);
                    mirrored(graphics, x, y, 0, i, color);
                }
            }
            case "focus" -> {
                // four arrowheads pointing toward the crosshair
                for (int i = 0; i < s.length - 1; i++) {
                    mirrored(graphics, x, y, start + i, start, color);
                    mirrored(graphics, x, y, start, start + i, color);
                }
            }
            default -> {
                for (int i = start; i < end; i++) mirrored(graphics, x, y, i, i, color);
            }
        }
    }

    // draws the pixel in all four directions, without drawing any spot twice
    private static void mirrored(GuiGraphicsExtractor graphics, int x, int y,
                                 int dx, int dy, int color) {
        pixel(graphics, x + dx, y + dy, color);
        if (dx != 0) pixel(graphics, x - dx, y + dy, color);
        if (dy != 0) pixel(graphics, x + dx, y - dy, color);
        if (dx != 0 && dy != 0) pixel(graphics, x - dx, y - dy, color);
    }

    private static void pixel(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x, y, x + 1, y + 1, color);
    }
}