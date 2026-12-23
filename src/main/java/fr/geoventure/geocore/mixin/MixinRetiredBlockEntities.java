package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import fr.geoventure.geocore.data.RetiredBlockEntities;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands the block entities of retired mods to {@link RetiredBlockEntities} before vanilla skips them. */
@Mixin(SerializableChunkData.class)
public abstract class MixinRetiredBlockEntities {
    @Inject(method = "postLoadChunk", at = @At("HEAD"))
    private static void geocore$collect(ServerLevel level, List<CompoundTag> entities, List<CompoundTag> blockEntities,
            CallbackInfoReturnable<LevelChunk.PostLoadProcessor> cir) {
        RetiredBlockEntities.collect(level, blockEntities);
    }
}
//?}
