package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import fr.geoventure.geocore.data.DeathDrops;
import java.util.function.Consumer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Youer only: every item a dead player leaves goes through the toss event, which resets the capture list. While
 * MixinYouerPlayerDrops is collecting, the item joins the list without a toss, like Inventory.dropAll on NeoForge.
 */
@Mixin(LivingEntity.class)
public abstract class MixinYouerDropCapture {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;ZZLjava/util/function/Consumer;)Lnet/minecraft/world/entity/item/ItemEntity;",
            remap = false, at = @At("HEAD"), cancellable = true)
    private void geocore$drop(ItemStack stack, boolean randomly, Prediction prediction, boolean thrower, boolean event, Consumer<?> callback,
                              CallbackInfoReturnable<ItemEntity> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self.captureDrops() instanceof DeathDrops drops)) return;
        ItemEntity item = stack.isEmpty() ? null : self.createItemStackToDrop(stack, true, false);
        if (item != null) drops.add(item);
        cir.setReturnValue(item);
    }
}
//?}
