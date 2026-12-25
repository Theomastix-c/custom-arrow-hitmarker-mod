package com.theomastix.arrowhitmarker.client;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

public class HitmarkerConfigScreen extends Screen {
    private static final String[] WEAPONS = {"Bow", "Crossbow", "Trident"};
    private static final String[] COLORS = {"#FFFFFF", "#FF0000", "#FFD700", "#00FFFF", "#00FF00", "#FF55FF"};
    private static final String[] COLOR_NAMES = {"White", "Red", "Gold", "Aqua", "Green", "Pink"};
    private static final String[] SIZES = {"Small", "Medium", "Large"};
    private static final int[][] SIZE_VALUES = {{3, 3}, {4, 5}, {6, 8}}; // gap, length

    private final Screen parent;
    private int weapon = 0;
    private boolean killTab = false;

    public HitmarkerConfigScreen(Screen parent) {
        super(Component.literal("Arrow Hitmarker Settings"));
        this.parent = parent;
    }

    private HitmarkerConfig.Style style() {
        var config = HitmarkerConfig.get();
        if (killTab) return config.kill;
        return weapon == 0 ? config.bow : weapon == 1 ? config.crossbow : config.trident;
    }

    @Override
    protected void init() {
        var style = style();
        var config = HitmarkerConfig.get();
        int left = width / 2 - 100;

        if (killTab) {
            button("Kill marker: " + onOff(config.killEnabled), left, 62, 200,
                    () -> config.killEnabled = !config.killEnabled);
        } else {
            button("Weapon: " + WEAPONS[weapon], left, 62, 200,
                    () -> weapon = (weapon + 1) % WEAPONS.length);
        }

        button("Design: " + style.design, left, 84, 200,
                () -> style.design = next(HitmarkerHud.DESIGNS, style.design));

        // size and color share a row so everything fits on small screens
        int size = sizeIndex(style);
        button("Size: " + (size < 0 ? "Custom" : SIZES[size]), left, 106, 98, () -> {
            int[] values = SIZE_VALUES[(size + 1) % SIZES.length];
            style.gap = values[0];
            style.length = values[1];
        });

        int color = Arrays.asList(COLORS).indexOf(style.color);
        button("Color: " + (color < 0 ? "Custom" : COLOR_NAMES[color]), left + 102, 106, 98,
                () -> style.color = next(COLORS, style.color));

        button("Sound: " + (style.sound ? style.soundType : "off"), left, 128, 200, () -> {
            String[] sounds = HitmarkerHud.SOUNDS;
            if (!style.sound) {
                style.sound = true;
                style.soundType = sounds[0];
            } else if (style.soundType.equals(sounds[sounds.length - 1])) {
                style.sound = false;
            } else {
                style.soundType = next(sounds, style.soundType);
            }
            if (style.sound) HitmarkerHud.playSound(style);
        });

        var defaults = new HitmarkerConfig();
        var defaultStyle = killTab ? defaults.kill : defaults.bow;

        int percent = Math.round(style.volume * 100);
        button("-", left, 150, 30, () -> setVolume(style, percent - 10));
        button("Volume: " + percent + "%", left + 32, 150, 100, () -> HitmarkerHud.playSound(style));
        button("+", left + 134, 150, 30, () -> setVolume(style, percent + 10));
        button("Reset", left + 166, 150, 34,
                () -> setVolume(style, Math.round(defaultStyle.volume * 100)));

        // pitch is handled in tenths to avoid rounding drift
        int tenths = Math.round(style.pitch * 10);
        button("-", left, 172, 30, () -> setPitch(style, tenths - 1));
        button("Pitch: " + tenths / 10 + "." + tenths % 10, left + 32, 172, 100,
                () -> HitmarkerHud.playSound(style));
        button("+", left + 134, 172, 30, () -> setPitch(style, tenths + 1));
        button("Reset", left + 166, 172, 34,
                () -> setPitch(style, Math.round(defaultStyle.pitch * 10)));

        if (!killTab) {
            button("Mob: " + onOff(config.mob.enabled), left, 194, 64,
                    () -> config.mob.enabled = !config.mob.enabled);
            button("Player: " + onOff(config.player.enabled), left + 68, 194, 64,
                    () -> config.player.enabled = !config.player.enabled);
            button("Crystal: " + onOff(config.crystal.enabled), left + 136, 194, 64,
                    () -> config.crystal.enabled = !config.crystal.enabled);
        }

        // switches between the weapon page and the kill marker page
        button(killTab ? "Back to Weapons" : "Kill Marker...", left, 216, 98,
                () -> killTab = !killTab);
        button("Done", left + 102, 216, 98, null);
    }

    private void setVolume(HitmarkerConfig.Style style, int percent) {
        style.volume = Math.max(0, Math.min(100, percent)) / 100F;
        HitmarkerHud.playSound(style);
    }

    private void setPitch(HitmarkerConfig.Style style, int tenths) {
        style.pitch = Math.max(5, Math.min(20, tenths)) / 10F;
        HitmarkerHud.playSound(style);
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            if (action == null) {
                onClose();
            } else {
                action.run();
                rebuildWidgets();
            }
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);

        // preview with a fake crosshair
        int x = width / 2;
        int y = 43;
        graphics.fill(x - 4, y, x + 5, y + 1, 0xFFAAAAAA);
        graphics.fill(x, y - 4, x + 1, y + 5, 0xFFAAAAAA);
        HitmarkerHud.drawShape(graphics, style(), x, y, 0xFF000000 | style().rgb());
    }

    @Override
    public void onClose() {
        try {
            var path = FabricLoader.getInstance().getConfigDir().resolve("arrowhitmarker.json");
            var gson = new GsonBuilder().setPrettyPrinting().create();
            Files.writeString(path, gson.toJson(HitmarkerConfig.get()));
        } catch (IOException e) {
            System.err.println("[arrowhitmarker] Could not save config: " + e.getMessage());
        }
        minecraft.gui.setScreen(parent);
    }

    private static int sizeIndex(HitmarkerConfig.Style style) {
        for (int i = 0; i < SIZE_VALUES.length; i++) {
            if (SIZE_VALUES[i][0] == style.gap && SIZE_VALUES[i][1] == style.length) return i;
        }
        return -1;
    }

    private static String next(String[] options, String current) {
        return options[(Arrays.asList(options).indexOf(current) + 1) % options.length];
    }

    private static String onOff(boolean value) {
        return value ? "On" : "Off";
    }
}