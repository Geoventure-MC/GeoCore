package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Youer only. Its {@code dropExperience} lost vanilla's condition, so every death gave experience: with no player
 * involved, with the {@code mob_drops} rule off, and a second time beside a sculk catalyst that had taken it.
 */
@Mixin(LivingEntity.class)
public abstract class MixinYouerExperience {
    @Shadow
    protected int lastHurtByPlayerMemoryTime;

    @Shadow
    public abstract boolean wasExperienceConsumed();

    @Shadow
    protected abstract boolean isAlwaysExperienceDropper();

    @Shadow
    public abstract boolean shouldDropExperience();

    @Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
    private void geocore$vanillaCondition(CallbackInfo ci, @Local(argsOnly = true) ServerLevel level) {
        if (wasExperienceConsumed() || !isAlwaysExperienceDropper() && (lastHurtByPlayerMemoryTime <= 0
                || !shouldDropExperience() || !level.getGameRules().get(GameRules.MOB_DROPS))) ci.cancel();
    }
}
//?}
