package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import fr.geoventure.geocore.data.DeathDrops;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Youer only: ServerPlayer.die follows Paper (PlayerDeathEvent, then drops) and never reaches dropAllDeathLoot, so
 * NeoForge's LivingDropsEvent is lost for players (graves, Curios). The drops left by the plugins are collected, and
 * the event is fired once the inventory is cleared, as on NeoForge. See MixinYouerDropCapture.
 */
@Mixin(ServerPlayer.class)
public abstract class MixinYouerPlayerDrops extends LivingEntity {
    @Unique private Collection<ItemEntity> geocore$drops;

    private MixinYouerPlayerDrops(EntityType<? extends LivingEntity> t, Level l) { super(t, l); }

    @Inject(method = "die", at = @At(value = "INVOKE", remap = false,
            target = "Lorg/bukkit/craftbukkit/event/CraftEventFactory;callPlayerDeathEvent"))
    private void geocore$collect(DamageSource source, CallbackInfo ci) {
        captureDrops(new DeathDrops());
    }

    @Inject(method = "die", at = @At(value = "INVOKE", remap = false, shift = At.Shift.AFTER,
            target = "Lorg/bukkit/craftbukkit/event/CraftEventFactory;callPlayerDeathEvent"))
    private void geocore$collected(DamageSource source, CallbackInfo ci) {
        geocore$drops = captureDrops(null);
    }

    @Inject(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setCamera(Lnet/minecraft/world/entity/Entity;)V"))
    private void geocore$fire(DamageSource source, CallbackInfo ci) {
        Collection<ItemEntity> drops = geocore$drops;
        geocore$drops = null;
        if (drops == null || isSpectator()) return;
        if (!CommonHooks.onLivingDrops(this, source, drops, lastHurtByPlayerMemoryTime > 0)) drops.forEach(e -> level().addFreshEntity(e));
    }
}
//?}
