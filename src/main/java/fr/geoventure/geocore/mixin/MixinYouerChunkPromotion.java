package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import fr.geoventure.geocore.world.ChunkPromotions;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link MixinChunkMapPromotion} for Youer, whose Moonrise chunk system never calls
 * {@code ChunkMap.onFullChunkStatusChange}. Its {@code NewChunkHolder} reports every step up and down to this empty
 * platform hook instead, on the main thread, a step up after the loader's chunk-load event.
 */
@Pseudo
@Mixin(targets = "ca.spottedleaf.moonrise.paper.PaperHooks", remap = false)
public abstract class MixinYouerChunkPromotion {

    @Inject(method = "onFullChunkStatusChange", at = @At("TAIL"), remap = false)
    private void geocore$chunkStatusChanged(LevelChunk chunk, FullChunkStatus from, FullChunkStatus to, CallbackInfo ci) {
        if (chunk.getLevel() instanceof ServerLevel level) ChunkPromotions.statusChanged(level, chunk.getPos(), to);
    }
}
//?}
