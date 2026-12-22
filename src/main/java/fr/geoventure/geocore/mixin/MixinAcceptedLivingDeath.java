package fr.geoventure.geocore.mixin;

import fr.geoventure.geocore.world.Deaths;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla has no accepted-death callback; loader death events still permit later vetoes.
// Widening cannot insert the notification required before loot.
@Mixin(LivingEntity.class)
public abstract class MixinAcceptedLivingDeath {
    //? if >=26.2 {
    // Second point: Youer moves the killing blow into a Runnable run once EntityDeathEvent is accepted.
    @Inject(method = "die", at = {
            @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;handleKillingBlow()V", shift = At.Shift.AFTER),
            @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V", shift = At.Shift.AFTER)})
    //?} else {
    /*@Inject(method = "die", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;dead:Z",
            opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    *///?}
    private void geocore$acceptedDeath(DamageSource source, CallbackInfo ci) {
        Deaths.accepted((LivingEntity) (Object) this, source);
    }
}
