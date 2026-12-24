package com.theomastix.arrowhitmarker.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class ArrowhitmarkerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HitmarkerConfig.load();
		HitmarkerHud.register();

		// reload settings every time you join a world
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> HitmarkerConfig.load());
	}
}