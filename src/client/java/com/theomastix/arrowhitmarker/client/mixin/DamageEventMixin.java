package com.theomastix.arrowhitmarker.client.mixin;

import com.theomastix.arrowhitmarker.client.CrystalTracker;
import com.theomastix.arrowhitmarker.client.HitmarkerConfig;
import com.theomastix.arrowhitmarker.client.HitmarkerHud;
import com.theomastix.arrowhitmarker.client.ShotTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class DamageEventMixin {
    // block the vanilla player-hit ding so our own player settings apply
    @Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
    private void onGameEvent(ClientboundGameEventPacket packet, CallbackInfo ci) {
        if (packet.getEvent() == ClientboundGameEventPacket.PLAY_ARROW_HIT_SOUND) {
            ci.cancel();
        }
    }

    @Inject(method = "handleAddEntity", at = @At("TAIL"))
    private void onSpawn(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;

        ShotTracker.onSpawn(packet.getId(), packet.getData(), player);
        CrystalTracker.record(packet.getId());
    }

    // HEAD, so the crystal still exists when we look it up
    @Inject(method = "handleRemoveEntities", at = @At("HEAD"))
    private void onRemove(ClientboundRemoveEntitiesPacket packet, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        // this first runs on the network thread; wait for the main thread
        if (!client.isSameThread() || client.level == null) return;

        for (int id : packet.entityIds()) {
            if (client.level.getEntity(id) instanceof EndCrystal crystal) {
                CrystalTracker.onRemove(crystal);
            }
        }
    }

    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void onDamage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        var level = Minecraft.getInstance().level;
        if (player == null || level == null) return;

        boolean mine = packet.sourceCauseId() == player.getId();
        boolean arrow = packet.sourceType().is(DamageTypes.ARROW);
        boolean trident = packet.sourceType().is(DamageTypes.TRIDENT);

        String kind = ShotTracker.kind(packet.sourceDirectId());
        if (kind == null && arrow) kind = "bow";
        if (kind == null && trident) kind = "trident";

        if (mine && kind != null && packet.entityId() != player.getId()) {
            var config = HitmarkerConfig.get();
            var entity = level.getEntity(packet.entityId());
            String name = entity == null ? "target" : entity.getName().getString();
            var target = entity instanceof Player
                    ? config.player : config.mob;
            if (!target.enabled) return;

            var style = ShotTracker.styleFor(config, kind);
            if (!style.enabled) return; // also skips the kill marker

            if (config.killEnabled) {
                com.theomastix.arrowhitmarker.client.KillTracker.watch(packet.entityId(), style.with(target), name);
            } else {
                HitmarkerHud.trigger(style.with(target), true, "Hit " + name);
            }
        }
    }
}