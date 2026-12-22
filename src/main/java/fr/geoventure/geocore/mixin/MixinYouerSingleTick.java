package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Youer only. Its lag compensation runs every block entity and every mob effect again for each tick the server missed,
 * up to five more times, with no setting to turn it off: machines then spend and produce several ticks' worth in one
 * tick, and a server that is already late gets up to six times the machine work. No missed tick is ever replayed here,
 * as on NeoForge and Mohist. Youer's tick rate readings are untouched.
 */
@Pseudo
@Mixin(targets = "com.mohistmc.youer.util.tps.TPSCalculator", remap = false)
public abstract class MixinYouerSingleTick {

    @Inject(method = "applicableMissedTicks", at = @At("HEAD"), cancellable = true, remap = false)
    private void geocore$none(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(0);
    }
}
//?}
