package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import fr.geoventure.geocore.world.CompatChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives a {@link CompatChunkGenerator} the level seed. An override of {@code createState} is enough on NeoForge, but
 * Youer appends a parameter to that method: the override would silently never run.
 */
@Mixin(ChunkGenerator.class)
public abstract class MixinChunkGeneratorSeed {
    @Inject(method = "createState", at = @At("HEAD"))
    private void geocore$levelSeed(CallbackInfoReturnable<?> cir, @Local(argsOnly = true) long levelSeed) {
        if ((Object) this instanceof CompatChunkGenerator generator) generator.useSeed(levelSeed);
    }
}
//?}
