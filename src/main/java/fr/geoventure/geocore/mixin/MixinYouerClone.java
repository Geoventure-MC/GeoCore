package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.geoventure.geocore.compat.YouerRespawns;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Youer only: {@code PlayerEvent.Clone} gets an original distinct from the player. See {@link YouerRespawns}. */
@Mixin(ServerPlayer.class)
public abstract class MixinYouerClone {

    @WrapOperation(method = "restoreFrom", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/event/EventHooks;onPlayerClone(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/player/Player;Z)V"))
    private void geocore$distinctOriginal(Player player, Player original, boolean wasDeath, Operation<Void> clone) {
        clone.call(player, player == original ? YouerRespawns.original((ServerPlayer) player) : original, wasDeath);
    }
}
//?}
