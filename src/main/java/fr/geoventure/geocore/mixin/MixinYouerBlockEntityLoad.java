package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import java.util.ArrayList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Youer only: Paper's tickBlockEntities replaced NeoForge's, so the block entities queued by addFreshBlockEntities
 * never received onLoad and stayed in the list for ever (memory leak). Same order as NeoForge.
 */
@Mixin(Level.class)
public abstract class MixinYouerBlockEntityLoad {
    @Shadow @Final private ArrayList<BlockEntity> freshBlockEntities;
    @Shadow @Final private ArrayList<BlockEntity> pendingFreshBlockEntities;
    @Shadow protected boolean tickingBlockEntities;

    @Inject(method = "tickBlockEntities", at = @At("HEAD"))
    private void geocore$onLoad(CallbackInfo ci) {
        if (!pendingFreshBlockEntities.isEmpty()) {
            freshBlockEntities.addAll(pendingFreshBlockEntities);
            pendingFreshBlockEntities.clear();
        }
        if (freshBlockEntities.isEmpty()) return;
        tickingBlockEntities = true;
        freshBlockEntities.forEach(BlockEntity::onLoad);
        freshBlockEntities.clear();
    }
}
//?}
