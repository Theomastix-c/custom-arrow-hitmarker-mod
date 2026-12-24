package com.theomastix.arrowhitmarker.client;

import net.fabricmc.api.ClientModInitializer;

public class ArrowhitmarkerClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HitmarkerConfig.load();
		HitmarkerHud.register();
	}
}