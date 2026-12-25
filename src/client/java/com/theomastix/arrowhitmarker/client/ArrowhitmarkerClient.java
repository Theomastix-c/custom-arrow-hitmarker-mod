package com.theomastix.arrowhitmarker.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;

public class ArrowhitmarkerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HitmarkerConfig.load();
		HitmarkerHud.register();
		KillTracker.register();
		CrystalTracker.register();
		HitmarkerCommands.register();

		// unbound by default; players set it in Options > Controls
		KeyMapping openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.arrowhitmarker.settings",
				InputConstants.UNKNOWN.getValue(),
				KeyMapping.Category.MISC));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			boolean open = HitmarkerCommands.openScreenRequested;
			while (openKey.consumeClick()) open = true;

			if (open) {
				HitmarkerCommands.openScreenRequested = false;
				client.gui.setScreen(new HitmarkerConfigScreen(client.gui.screen()));
			}
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> HitmarkerConfig.load());
	}
}