package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Youer only: {@code ItemStack.getItemMeta()} of a mod's block item that carries any component. Bukkit builds a throwaway
 * block entity to learn which components the block takes over, but only knows vanilla's: a mod's gave null, and the call
 * threw in whichever plugin made it. A bell takes none over, so every component stays on the item as it was.
 */
@Pseudo
@Mixin(targets = "org.bukkit.craftbukkit.inventory.CraftMetaBlockState", remap = false)
public abstract class MixinYouerBlockItemMeta {

    @WrapOperation(method = "updateBlockState",
            at = @At(value = "INVOKE", target = "Ljava/util/Objects;requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object geocore$moddedBlockEntity(Object blockEntity, Operation<Object> original) {
        return blockEntity != null ? original.call(blockEntity)
                : new BellBlockEntity(BlockPos.ZERO, Blocks.BELL.defaultBlockState());
    }
}
//?}
