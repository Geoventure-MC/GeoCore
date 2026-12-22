package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.geoventure.geocore.compat.YouerOverrides;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Youer only: target goals reach a mod's {@code setTarget(LivingEntity)} again. See {@link YouerOverrides}. */
@Mixin(Mob.class)
public abstract class MixinYouerSetTarget {
    @Unique
    private boolean geocore$targetViaVanilla;

    @WrapMethod(method = "setTarget(Lnet/minecraft/world/entity/LivingEntity;)V")
    private void geocore$vanillaSetTarget(@Nullable LivingEntity target, Operation<Void> original) {
        boolean before = geocore$targetViaVanilla;
        geocore$targetViaVanilla = true;
        try {
            original.call(target);
        } finally {
            geocore$targetViaVanilla = before;
        }
    }

    @Inject(method = "setTarget(Lnet/minecraft/world/entity/LivingEntity;Lorg/bukkit/event/entity/EntityTargetEvent$TargetReason;)Z",
            at = @At("HEAD"), cancellable = true)
    private void geocore$overriddenSetTarget(CallbackInfoReturnable<Boolean> cir,
                                             @Local(argsOnly = true) @Nullable LivingEntity target) {
        if (geocore$targetViaVanilla || !YouerOverrides.setTarget(this)) return;
        Mob self = (Mob) (Object) this;
        geocore$targetViaVanilla = true;
        try {
            self.setTarget(target);
        } finally {
            geocore$targetViaVanilla = false;
        }
        cir.setReturnValue(self.getTarget() == target);
    }
}
//?}
