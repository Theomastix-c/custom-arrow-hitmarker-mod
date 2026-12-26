package com.theomastix.arrowhitmarker.client;

import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class HitmarkerCommands {
    public static boolean openScreenRequested = false;

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, _) -> {
            var root = ClientCommands.literal("hitmarker").executes(_ -> {
                openScreenRequested = true; // opened on the next tick, after chat closes
                return 1;
            });

            String[] onOff = {"on", "off"};
            Map<String, Supplier<HitmarkerConfig.Style>> weapons = Map.of(
                    "bow", () -> HitmarkerConfig.get().bow,
                    "crossbow", () -> HitmarkerConfig.get().crossbow,
                    "trident", () -> HitmarkerConfig.get().trident,
                    "snowball", () -> HitmarkerConfig.get().snowball,
                    "iceball", () -> HitmarkerConfig.get().iceball);
            weapons.forEach((name, style) -> {
                var node = weapon(name, style);
                for (String value : onOff) {
                    node.then(ClientCommands.literal(value).executes(ctx -> {
                        style.get().enabled = value.equals("on");
                        save();
                        ctx.getSource().sendFeedback(
                                Component.literal("Hitmarker " + name + ": " + value));
                        return 1;
                    }));
                }
                root.then(node);
            });

            root.then(option("mobs", onOff,
                    v -> HitmarkerConfig.get().mob.enabled = v.equals("on")));
            root.then(option("players", onOff,
                    v -> HitmarkerConfig.get().player.enabled = v.equals("on")));




            root.then(extra("crystals", () -> HitmarkerConfig.get().crystal));
            root.then(extra("targetblock", () -> HitmarkerConfig.get().targetBlock));
            root.then(extra("bullseye", () -> HitmarkerConfig.get().bullseye));
            root.then(extra("tnt", () -> HitmarkerConfig.get().tnt));
            root.then(extra("bell", () -> HitmarkerConfig.get().bell));

            root.then(option("captions", onOff,
                    v -> HitmarkerConfig.get().captions = v.equals("on")));

            root.then(option("captionposition", HitmarkerHud.CAPTION_POSITIONS,
                    v -> HitmarkerConfig.get().captionPosition = v));

            var kill = weapon("kill", () -> HitmarkerConfig.get().kill);
            for (String value : onOff) {
                kill.then(ClientCommands.literal(value).executes(ctx -> {
                    HitmarkerConfig.get().killEnabled = value.equals("on");
                    save();
                    ctx.getSource().sendFeedback(Component.literal("Kill marker: " + value));
                    return 1;
                }));
            }
            root.then(kill);

            dispatcher.register(root);
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> extra(
            String name, Supplier<HitmarkerConfig.Extra> extra) {
        return option(name, new String[]{"off", "weapon", "custom"}, v -> {
            extra.get().enabled = !v.equals("off");
            extra.get().custom = v.equals("custom");
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> weapon(
            String name, Supplier<HitmarkerConfig.Style> style) {
        String[] sounds = Stream.concat(Arrays.stream(HitmarkerHud.SOUNDS), Stream.of("off"))
                .toArray(String[]::new);

        return ClientCommands.literal(name)
                .then(option("design", HitmarkerHud.DESIGNS, v -> style.get().design = v))
                .then(option("color", new String[]{"white", "red", "gold", "aqua", "green", "pink", "purple"},
                        v -> style.get().color = switch (v) {
                            case "red" -> "#FF0000";
                            case "gold" -> "#FFD700";
                            case "aqua" -> "#00FFFF";
                            case "green" -> "#00FF00";
                            case "pink" -> "#FF55FF";
                            case "purple" -> "#AA00FF";
                            default -> "#FFFFFF";
                        }))
                .then(option("size", new String[]{"small", "medium", "large"}, v -> {
                    style.get().gap = v.equals("small") ? 3 : v.equals("large") ? 6 : 4;
                    style.get().length = v.equals("small") ? 3 : v.equals("large") ? 8 : 5;
                }))
                .then(option("sound", sounds, v -> {
                    style.get().sound = !v.equals("off");
                    if (style.get().sound) {
                        style.get().soundType = v;
                        HitmarkerHud.playSound(style.get());
                    }
                }))
                .then(ClientCommands.literal("volume")
                        .then(ClientCommands.argument("percent", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> {
                                    int percent = IntegerArgumentType.getInteger(ctx, "percent");
                                    style.get().volume = percent / 100F;
                                    save();
                                    HitmarkerHud.playSound(style.get());
                                    ctx.getSource().sendFeedback(
                                            Component.literal("Hitmarker volume: " + percent + "%"));
                                    return 1;
                                }))
                        .then(ClientCommands.literal("reset").executes(ctx -> {
                            style.get().volume = defaults(name).volume;
                            save();
                            HitmarkerHud.playSound(style.get());
                            ctx.getSource().sendFeedback(Component.literal("Hitmarker volume reset"));
                            return 1;
                        })))
                .then(ClientCommands.literal("pitch")
                        .then(ClientCommands.argument("value", FloatArgumentType.floatArg(0.5F, 2.0F))
                                .executes(ctx -> {
                                    float pitch = FloatArgumentType.getFloat(ctx, "value");
                                    style.get().pitch = pitch;
                                    save();
                                    HitmarkerHud.playSound(style.get());
                                    ctx.getSource().sendFeedback(
                                            Component.literal("Hitmarker pitch: " + pitch));
                                    return 1;
                                }))
                        .then(ClientCommands.literal("reset").executes(ctx -> {
                            style.get().pitch = defaults(name).pitch;
                            save();
                            HitmarkerHud.playSound(style.get());
                            ctx.getSource().sendFeedback(Component.literal("Hitmarker pitch reset"));
                            return 1;
                        })));
    }

    private static HitmarkerConfig.Style defaults(String name) {
        var config = new HitmarkerConfig();
        return name.equals("kill") ? config.kill : config.bow;
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> option(
            String name, String[] values, Consumer<String> apply) {
        var node = ClientCommands.literal(name);
        for (String value : values) {
            node.then(ClientCommands.literal(value).executes(ctx -> {
                apply.accept(value);
                save();
                ctx.getSource().sendFeedback(Component.literal("Hitmarker " + name + ": " + value));
                return 1;
            }));
        }
        return node;
    }

    private static void save() {
        try {
            var path = FabricLoader.getInstance().getConfigDir().resolve("arrowhitmarker.json");
            var gson = new GsonBuilder().setPrettyPrinting().create();
            Files.writeString(path, gson.toJson(HitmarkerConfig.get()));
        } catch (IOException e) {
            System.err.println("[arrowhitmarker] Could not save config: " + e.getMessage());
        }
    }
}