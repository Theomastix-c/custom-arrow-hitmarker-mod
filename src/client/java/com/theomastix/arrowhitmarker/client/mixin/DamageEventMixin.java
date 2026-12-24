package com.theomastix.arrowhitmarker.client.mixin;

import com.theomastix.arrowhitmarker.client.HitmarkerHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class DamageEventMixin {
    @Unique
    private static final Logger LOGGER = LoggerFactory.getLogger("arrowhitmarker");

    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void onDamage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;

        boolean mine = packet.sourceCauseId() == player.getId();
        boolean arrow = packet.sourceType().is(DamageTypes.ARROW);
        boolean trident = packet.sourceType().is(DamageTypes.TRIDENT);

        if (mine && (arrow || trident) && packet.entityId() != player.getId()) {
            LOGGER.info("Hit! target={} projectile={}", packet.entityId(), packet.sourceDirectId());

            var level = Minecraft.getInstance().level;
            boolean targetIsPlayer = level != null
                    && level.getEntity(packet.entityId()) instanceof Player;

            // the server already dings for arrows on players, but not for tridents
            HitmarkerHud.trigger(trident || !targetIsPlayer);
        }
    }
}