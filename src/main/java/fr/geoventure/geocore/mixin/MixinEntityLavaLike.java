package fr.geoventure.geocore.mixin;

//? if >=26.4 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fr.geoventure.geocore.Ids;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// 26.4 keys isInLava to the vanilla lava id, where 26.3 read #minecraft:lava. No loader hook or tag reaches the id
// and it is behaviour, not visibility, so no widener helps: lava-physics world fluids (geocore:lava_like) are added here.
@Mixin(Entity.class)
public abstract class MixinEntityLavaLike {
    @Unique private static final TagKey<Fluid> geocore$LAVA_LIKE = TagKey.create(Registries.FLUID, Ids.of("geocore", "lava_like"));

    @Shadow @Final protected EntityFluidInteraction fluidInteraction;

    @ModifyReturnValue(method = "isInLava()Z", at = @At("RETURN"))
    private boolean geocore$lavaLike(boolean inLava) {
        return inLava || fluidInteraction.isInFluid(geocore$LAVA_LIKE);
    }
}
*///?}
