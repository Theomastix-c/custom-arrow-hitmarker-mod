package com.theomastix.arrowhitmarker.client.mixin;

import com.theomastix.arrowhitmarker.client.CrystalTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public class BellMixin {
    // the IDE can't tell this code gets merged into Level, so its "always false" is wrong
    @SuppressWarnings({"ConstantConditions", "ConstantValue"})
    // the server sends a block event when a bell rings
    @Inject(method = "blockEvent", at = @At("HEAD"))
    private void onBlockEvent(BlockPos pos, Block block, int type, int data, CallbackInfo ci) {
        if ((Object) this instanceof ClientLevel && block == Blocks.BELL && type == 1) {
            CrystalTracker.onBell(pos);
        }
    }
}