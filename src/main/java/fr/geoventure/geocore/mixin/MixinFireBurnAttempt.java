package fr.geoventure.geocore.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import fr.geoventure.geocore.world.Fires;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Fires#onBurnAttempt}: vanilla's burn-out roll, renamed {@code tryCatchFire} by Forge 1.20.1. Paper and Youer append the source position: the first one is the burnt block. */
@Mixin(FireBlock.class)
public abstract class MixinFireBurnAttempt {
    //? if forge {
    /*@Inject(method = "tryCatchFire", at = @At("HEAD"), remap = false)
    *///?} else {
    @Inject(method = "checkBurnOut", at = @At("HEAD"))
    //?}
    private void geocore$burnAttempt(CallbackInfo ci, @Local(argsOnly = true) Level level,
                                   @Local(argsOnly = true, ordinal = 0) BlockPos pos) {
        if (level instanceof ServerLevel server) Fires.burnAttempted(server, pos);
    }
}
