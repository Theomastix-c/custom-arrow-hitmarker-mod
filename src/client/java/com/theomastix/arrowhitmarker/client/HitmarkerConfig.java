package com.theomastix.arrowhitmarker.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class HitmarkerConfig {
    public static class Style {
        public String design = "x";
        public String soundType = "arrow";
        public String color = "#FFFFFF";
        public int gap = 4;
        public int length = 5;
        public int durationMs = 300;
        public boolean sound = true;
        public float volume = 0.5F;
        public float pitch = 1.0F;
        public boolean enabled = true;

        public Style() {}

        public Style(String color) {
            this.color = color;
        }

        // a copy of this style with the target's overrides applied
        public Style with(Target target) {
            Style s = new Style();
            s.design = design;
            s.soundType = isSet(target.soundType) ? target.soundType : soundType;
            s.color = isSet(target.color) ? target.color : color;
            s.gap = gap;
            s.length = length;
            s.durationMs = durationMs;
            s.sound = sound;
            s.volume = volume;
            s.pitch = pitch;
            s.enabled = enabled;
            return s;
        }

        private static boolean isSet(String value) {
            return value != null && !value.isEmpty();
        }

        public int rgb() {
            try {
                return Integer.parseInt(color.replace("#", ""), 16) & 0xFFFFFF;
            } catch (NumberFormatException e) {
                return 0xFFFFFF;
            }
        }
    }

    public static class Target {
        public boolean enabled = true;
        public String color = "";
        public String soundType = "";
    }

    // things that are not mobs or players: off, the weapon's marker, or their own
    public static class Extra extends Target {
        public boolean custom = false;
        public Style style = new Style();

        public Style apply(Style weapon) {
            return custom ? style : weapon;
        }
    }

    public Style bow = new Style();
    public Style crossbow = new Style("#FFD700");
    public Style trident = new Style("#00FFFF");
    public Style snowball = offStyle("#FFFFFF");
    public Style iceball = offStyle("#00FFFF");
    public Target mob = new Target();
    public Target player = new Target();
    public Extra crystal = extra(false);
    public Extra targetBlock = extra(false);
    public Extra bullseye = bullseyeExtra();
    public Extra tnt = extra(false);
    public Extra bell = extra(false);
    public boolean killEnabled = false;
    public boolean captions = false;
    public String captionPosition = "middle";
    public Style kill = killStyle();

    private static Extra extra(boolean enabled) {
        Extra e = new Extra();
        e.enabled = enabled;
        return e;
    }

    private static Extra bullseyeExtra() {
        Extra e = extra(true);
        e.style.color = "#00FF00";
        e.style.soundType = "levelup";
        return e;
    }

    private static Style offStyle(String color) {
        Style s = new Style(color);
        s.enabled = false;
        return s;
    }

    private static Style killStyle() {
        Style s = new Style("#FF0000");
        s.gap = 6;
        s.length = 8;
        s.pitch = 0.7F;
        return s;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static HitmarkerConfig instance = new HitmarkerConfig();

    public static HitmarkerConfig get() {
        return instance;
    }

    public static String snapshot() {
        return GSON.toJson(instance);
    }

    public static void restore(String json) {
        instance = GSON.fromJson(json, HitmarkerConfig.class);
    }

    public static void reset() {
        instance = new HitmarkerConfig();
    }

    public static void save() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("arrowhitmarker.json");
        try {
            Files.writeString(path, GSON.toJson(instance));
        } catch (IOException e) {
            System.err.println("[arrowhitmarker] Could not save config: " + e.getMessage());
        }
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("arrowhitmarker.json");
        try {
            if (Files.exists(path)) {
                HitmarkerConfig loaded = GSON.fromJson(Files.readString(path), HitmarkerConfig.class);
                if (loaded == null) return;
                instance = loaded;
            }
            Files.writeString(path, GSON.toJson(instance));
        } catch (IOException | RuntimeException e) {
            System.err.println("[arrowhitmarker] Could not load config: " + e.getMessage());
        }
    }
}