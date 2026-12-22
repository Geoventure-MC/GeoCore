package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.geoventure.geocore.world.Respawns;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

/**
 * {@link MixinRespawnSelection} for Youer (selected by {@code MohistCompatPlugin}): {@code PlayerList.respawn} calls
 * {@code findRespawnPositionAndUseSpawnBlock0} there, and the point still goes through Bukkit's PlayerRespawnEvent.
 */
@Mixin(ServerPlayer.class)
public abstract class MixinRespawnSelectionYouer {
    private static final String SELECT = "findRespawnPositionAndUseSpawnBlock0";

    /** A rule replaces the saved bed or anchor: without a config the lookup goes to {@code createDefault}. */
    @WrapOperation(method = SELECT, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;getRespawnConfig()Lnet/minecraft/server/level/ServerPlayer$RespawnConfig;"))
    private ServerPlayer.RespawnConfig geocore$ruleFirst(ServerPlayer player, Operation<ServerPlayer.RespawnConfig> original) {
        return Respawns.RULES.invoker().destination(player) == null ? original.call(player) : null;
    }

    @WrapOperation(method = SELECT, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/TeleportTransition;createDefault(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/portal/TeleportTransition$PostTeleportTransition;)Lnet/minecraft/world/level/portal/TeleportTransition;"))
    private TeleportTransition geocore$rule(ServerPlayer player, TeleportTransition.PostTeleportTransition after,
                                            Operation<TeleportTransition> original) {
        return Respawns.RULES.invoker().destination(player) instanceof Respawns.WorldSpawn world
                ? geocore$at(player, world, false, after) : original.call(player, after);
    }

    @WrapOperation(method = SELECT, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/TeleportTransition;missingRespawnBlock(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/portal/TeleportTransition$PostTeleportTransition;)Lnet/minecraft/world/level/portal/TeleportTransition;"))
    private TeleportTransition geocore$missingSpawn(ServerPlayer player, TeleportTransition.PostTeleportTransition after,
                                                    Operation<TeleportTransition> original) {
        return Respawns.FALLBACKS.invoker().destination(player) instanceof Respawns.WorldSpawn world
                ? geocore$at(player, world, true, after) : original.call(player, after);
    }

    private static TeleportTransition geocore$at(ServerPlayer player, Respawns.WorldSpawn world, boolean missing,
                                                 TeleportTransition.PostTeleportTransition after) {
        var level = world.level();
        var spawn = level.getRespawnData();
        return new TeleportTransition(level, Vec3.atBottomCenterOf(player.adjustSpawnLocation(level, spawn.pos())),
                Vec3.ZERO, spawn.yaw(), spawn.pitch(), missing, false, Set.of(), after);
    }
}
//?}
