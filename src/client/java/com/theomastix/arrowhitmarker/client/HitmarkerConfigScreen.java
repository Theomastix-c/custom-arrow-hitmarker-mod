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
    private static final String[] DESIGNS = {"x", "plus", "corners", "circle"};
    private static final String[] SOUNDS = {"arrow", "orb", "bell", "pling", "anvil"};
    private static final String[] COLORS = {"#FFFFFF", "#FF0000", "#FFD700", "#00FFFF", "#00FF00", "#FF55FF"};
    private static final String[] COLOR_NAMES = {"White", "Red", "Gold", "Aqua", "Green", "Pink"};
    private static final String[] SIZES = {"Small", "Medium", "Large"};
    private static final int[][] SIZE_VALUES = {{3, 3}, {4, 5}, {6, 8}}; // gap, length

    private final Screen parent;
    private int weapon = 0;

    public HitmarkerConfigScreen(Screen parent) {
        super(Component.literal("Arrow Hitmarker Settings"));
        this.parent = parent;
    }

    private HitmarkerConfig.Style style() {
        var config = HitmarkerConfig.get();
        return weapon == 0 ? config.bow : weapon == 1 ? config.crossbow : config.trident;
    }

    @Override
    protected void init() {
        var style = style();
        var config = HitmarkerConfig.get();
        int left = width / 2 - 100;

        button("Weapon: " + WEAPONS[weapon], left, 75, 200,
                () -> weapon = (weapon + 1) % WEAPONS.length);

        button("Design: " + style.design, left, 99, 200,
                () -> style.design = next(DESIGNS, style.design));

        int size = sizeIndex(style);
        button("Size: " + (size < 0 ? "Custom" : SIZES[size]), left, 123, 200, () -> {
            int[] values = SIZE_VALUES[(size + 1) % SIZES.length];
            style.gap = values[0];
            style.length = values[1];
        });

        int color = Arrays.asList(COLORS).indexOf(style.color);
        button("Color: " + (color < 0 ? style.color : COLOR_NAMES[color]), left, 147, 200,
                () -> style.color = next(COLORS, style.color));

        button("Sound: " + (style.sound ? style.soundType : "off"), left, 171, 200, () -> {
            // cycles through every sound, then off
            if (!style.sound) {
                style.sound = true;
                style.soundType = SOUNDS[0];
            } else if (style.soundType.equals(SOUNDS[SOUNDS.length - 1])) {
                style.sound = false;
            } else {
                style.soundType = next(SOUNDS, style.soundType);
            }
            if (style.sound) HitmarkerHud.playSound(style);
        });

        button("Mobs: " + onOff(config.mob.enabled), left, 195, 98,
                () -> config.mob.enabled = !config.mob.enabled);
        button("Players: " + onOff(config.player.enabled), left + 102, 195, 98,
                () -> config.player.enabled = !config.player.enabled);

        button("Done", left, 222, 200, null);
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
        graphics.centeredText(font, title, width / 2, 10, 0xFFFFFFFF);

        // preview with a fake crosshair
        int x = width / 2;
        int y = 46;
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