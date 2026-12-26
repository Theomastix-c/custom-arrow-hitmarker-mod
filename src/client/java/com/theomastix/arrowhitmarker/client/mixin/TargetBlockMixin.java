package com.theomastix.arrowhitmarker.client.mixin;

import com.theomastix.arrowhitmarker.client.CrystalTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class TargetBlockMixin {
    // runs when the server says a block changed
    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"))
    private void onBlockUpdate(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        // the old block is still in place here
        var old = ((ClientLevel) (Object) this).getBlockState(pos);
        if (old.is(Blocks.TNT) && !state.is(Blocks.TNT)) CrystalTracker.onTnt(pos);

        if (!state.is(Blocks.TARGET)) return;

        int power = state.getValue(BlockStateProperties.POWER);
        if (power > 0) CrystalTracker.onTargetBlock(pos, power);
    }
}