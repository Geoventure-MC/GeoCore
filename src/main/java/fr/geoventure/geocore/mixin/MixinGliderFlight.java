package fr.geoventure.geocore.mixin;

import fr.geoventure.geocore.world.Gliders;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Gliders}: elytra flight granted by something other than an elytra in the chest slot (NeoForge and Forge).
 *
 * <p>Why a mixin. Rung 1, vanilla: 26.1's {@code LivingEntity.canGlide} accepts only items carrying the
 * {@code glider} component in their own equippable slot and wears that item; below 26.1 the check is the chest item's
 * {@code canElytraFly}. Neither can be answered for an elytra stored inside another item (a chestplate). Rung 2,
 * loaders: Fabric has {@code EntityElytraEvents.CUSTOM} and uses it (no mixin there); NeoForge 26.1 has no elytra hook
 * at all, and NeoForge 1.21.1 / Forge 1.20.1 offer only the item-side {@code IItemExtension.canElytraFly} and
 * {@code elytraFlightTick}, which a mod can implement for its own items but not for a vanilla or another mod's
 * chestplate. Rung 3, wideners: visibility is not the problem. The smallest mixin answers the one question at the one
 * place vanilla asks it (the same two points fabric-api's own elytra mixin injects at on 26.1); flight physics,
 * firework boosts and stop conditions stay vanilla's.
 *
 * <p>26.1: {@code canGlide} (after the ground/passenger/levitation checks, where it loops over the slots) and
 * {@code updateFallFlying}'s damage point (where vanilla would pick a glider to wear; with only a {@link Gliders}
 * source there is none, and {@code Util.getRandom} of an empty list would throw). Below 26.1: the chest item's
 * {@code canElytraFly}/{@code elytraFlightTick} in {@code updateFallFlying}; the start checks are in
 * {@link MixinGliderStart} and {@link MixinGliderClientStart}. Listed on NeoForge and Forge only.
 */
@Mixin(LivingEntity.class)
public abstract class MixinGliderFlight {
    //? if neoforge && >=26.2 {
    private static final String CAN_GLIDE = "canGlide(Z)Z";
    //?} else {
    /*private static final String CAN_GLIDE = "canGlide";
    *///?}

    //? if >=1.21.11 {
    @org.spongepowered.asm.mixin.injection.Inject(method = CAN_GLIDE, cancellable = true, at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/EquipmentSlot;VALUES:Ljava/util/List;",
            opcode = org.objectweb.asm.Opcodes.GETSTATIC))
    private void geocore$canGlide(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (Gliders.canGlide((LivingEntity) (Object) this)) cir.setReturnValue(true);
    }

    //? if neoforge && >=26.2 {
    // NeoForge 26.2+: on a NeoForge connection canGlide(true) answers from the gliding_flight attribute and returns
    // before the slot loop above, so a Gliders source is reported there as that attribute being on.
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = CAN_GLIDE, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double geocore$glidingFlight(double vanilla) {
        return vanilla > 0 || !Gliders.canGlide((LivingEntity) (Object) this) ? vanilla : 1.0D;
    }

    // ... and updateFallFlying skips the wear (no Util.getRandom) when no worn item glides: the source wears there.
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Ljava/util/List;isEmpty()Z"))
    private boolean geocore$wearSource(boolean empty) {
        if (empty) {
            Gliders.Source source = Gliders.source((LivingEntity) (Object) this);
            if (source != null) source.wear((LivingEntity) (Object) this);
        }
        return empty;
    }
    //?}

    @org.spongepowered.asm.mixin.injection.Inject(method = "updateFallFlying", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/Util;getRandom(Ljava/util/List;Lnet/minecraft/util/RandomSource;)Ljava/lang/Object;"))
    private void geocore$wear(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (Gliders.wearNow((LivingEntity) (Object) this)) ci.cancel();
    }
    //?} elif !fabric {
    /*@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean geocore$canFly(boolean vanilla) {
        return vanilla || Gliders.canGlide((LivingEntity) (Object) this);
    }

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;elytraFlightTick(Lnet/minecraft/world/entity/LivingEntity;I)Z"))
    private boolean geocore$flightTick(net.minecraft.world.item.ItemStack chest, LivingEntity entity, int flightTicks,
                                     com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original) {
        if (chest.canElytraFly(entity)) return original.call(chest, entity, flightTicks);
        return Gliders.flightTick(entity, flightTicks);
    }
    *///?}
}
