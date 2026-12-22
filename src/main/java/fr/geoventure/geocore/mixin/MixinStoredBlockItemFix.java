package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.mojang.serialization.Dynamic;
import java.util.HashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World upgrade from 1.20.1: a BlockEntityTag or EntityTag without "id" (modded block items keeping their contents) becomes
 * a component vanilla cannot read back, and the contents are lost. It stays in custom_data instead, where mods read it.
 */
@Mixin(targets = "net.minecraft.util.datafix.fixes.ItemStackComponentizationFix$ItemStackData")
public abstract class MixinStoredBlockItemFix {
    @Shadow private Dynamic<?> tag;
    @Unique private Map<String, Dynamic<?>> geocore$kept;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void geocore$setAside(String item, int count, Dynamic<?> remainder, CallbackInfo ci) {
        for (String key : new String[] {"BlockEntityTag", "EntityTag"}) {
            Dynamic<?> data = tag.get(key).result().orElse(null);
            if (data == null || data.get("id").asString().result().isPresent()) continue;
            if (geocore$kept == null) geocore$kept = new HashMap<>();
            geocore$kept.put(key, data);
            tag = tag.remove(key);
        }
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void geocore$putBack(CallbackInfoReturnable<Dynamic<?>> cir) {
        if (geocore$kept != null) geocore$kept.forEach((key, data) -> tag = tag.set(key, data));
    }
}
//?}
