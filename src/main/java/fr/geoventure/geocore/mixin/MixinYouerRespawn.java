package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.neoforged.neoforge.attachment.AttachmentSync;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Youer only. Every respawn there runs Bukkit's {@code respawn} with a reason, which lost two NeoForge calls that the
 * unused three-argument one kept: the attachment sync and {@code PlayerEvent.PlayerRespawnEvent}. Same place as there.
 */
@Mixin(PlayerList.class)
public abstract class MixinYouerRespawn {

    @Inject(method = "respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;Lorg/bukkit/event/player/PlayerRespawnEvent$RespawnReason;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setHealth(F)V", shift = At.Shift.AFTER))
    private void geocore$respawned(CallbackInfoReturnable<ServerPlayer> cir, @Local(argsOnly = true) ServerPlayer player,
                                   @Local(argsOnly = true) boolean keepAll) {
        AttachmentSync.syncInitialPlayerAttachments(player);
        EventHooks.firePlayerRespawnEvent(player, keepAll);
    }
}
//?}
