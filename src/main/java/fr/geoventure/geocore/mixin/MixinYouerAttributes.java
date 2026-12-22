package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Youer only. Its Purpur part ends the constructor of every vanilla mob by writing purpur.yml's health, scale and damage
 * over its attributes. A mod's mob that extends one gets the vanilla mob's numbers instead of its own, and the
 * constructor fails when it declares no such attribute (a cow without attack damage). Mod mobs keep what they declare.
 */
@Mixin(LivingEntity.class)
public abstract class MixinYouerAttributes {

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;initAttributes()V"))
    private void geocore$ownAttributes(LivingEntity self, Operation<Void> original) {
        if (self.getClass().getName().startsWith("net.minecraft.")) original.call(self);
    }
}
//?}
