package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link MixinStoredBlockItemFix} for Youer: chunks, entities and players go through Paper's DataConverter there, never
 * through vanilla's data fixer. Its map types are not on our compile path, hence the reflection.
 */
@Pseudo
@Mixin(targets = "ca.spottedleaf.dataconverter.minecraft.converters.itemstack.ConverterItemStackToDataComponents", remap = false)
public abstract class MixinYouerStoredBlockItem {
    @Unique private static final ThreadLocal<Map<String, CompoundTag>> geocore$kept = new ThreadLocal<>();

    @Inject(method = "convertItem", at = @At("HEAD"), remap = false)
    private static void geocore$setAside(@Coerce Object item, CallbackInfoReturnable<Object> cir) {
        geocore$kept.remove();
        CompoundTag root = geocore$nbt(item);
        if (root == null || !(root.get("tag") instanceof CompoundTag tag)) return;
        Map<String, CompoundTag> kept = new HashMap<>();
        for (String key : new String[] {"BlockEntityTag", "EntityTag"}) {
            if (tag.get(key) instanceof CompoundTag data && !data.contains("id")) {
                kept.put(key, data.copy());
                tag.remove(key);
            }
        }
        if (!kept.isEmpty()) geocore$kept.set(kept);
    }

    @Inject(method = "convertItem", at = @At("RETURN"), remap = false)
    private static void geocore$putBack(@Coerce Object item, CallbackInfoReturnable<Object> cir) {
        Map<String, CompoundTag> kept = geocore$kept.get();
        if (kept == null) return;
        geocore$kept.remove();
        CompoundTag out = geocore$nbt(cir.getReturnValue());
        CompoundTag target;
        if (out == null) { // left as it was
            CompoundTag root = geocore$nbt(item);
            if (root == null) return;
            target = geocore$child(root, "tag");
        } else {
            target = geocore$child(geocore$child(out, "components"), "minecraft:custom_data");
        }
        kept.forEach(target::put);
    }

    @Unique
    private static CompoundTag geocore$child(CompoundTag parent, String key) {
        if (parent.get(key) instanceof CompoundTag child) return child;
        CompoundTag child = new CompoundTag();
        parent.put(key, child);
        return child;
    }

    @Unique
    private static CompoundTag geocore$nbt(Object map) {
        if (map == null) return null;
        try {
            var getter = map.getClass().getMethod("getTag");
            getter.setAccessible(true);
            return getter.invoke(map) instanceof CompoundTag tag ? tag : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
//?}
