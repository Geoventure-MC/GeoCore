package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.geoventure.geocore.compat.YouerOverrides;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Youer only: {@code discard}, {@code kill} and the rest reach a mod's {@code remove(RemovalReason)} again. See {@link YouerOverrides}. */
@Mixin({Entity.class, LivingEntity.class})
public abstract class MixinYouerRemove {

    @WrapMethod(method = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V")
    private void geocore$vanillaRemove(Entity.RemovalReason reason, Operation<Void> original) {
        var marked = (YouerOverrides.Marked) this;
        boolean before = marked.geocore$viaVanilla();
        marked.geocore$viaVanilla(true);
        try {
            original.call(reason);
        } finally {
            marked.geocore$viaVanilla(before);
        }
    }

    @Inject(method = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;Lorg/bukkit/event/entity/EntityRemoveEvent$Cause;)V",
            at = @At("HEAD"), cancellable = true)
    private void geocore$overriddenRemove(CallbackInfo ci, @Local(argsOnly = true) Entity.RemovalReason reason) {
        var marked = (YouerOverrides.Marked) this;
        if (marked.geocore$viaVanilla() || !YouerOverrides.remove(this)) return;
        ci.cancel();
        marked.geocore$viaVanilla(true);
        try {
            ((Entity) (Object) this).remove(reason);
        } finally {
            marked.geocore$viaVanilla(false);
        }
    }
}
//?}
