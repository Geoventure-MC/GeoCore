package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.spongepowered.asm.mixin.Mixin;

/** Youer only: a mod's tree has no Bukkit TreeType, and CraftTreeType.fromFeature throws while the sapling grows. */
@Mixin(TreeGrower.class)
public abstract class MixinYouerTreeType {
    @WrapMethod(method = "setTreeType", remap = false)
    private void geocore$unknownTree(Holder<Feature> feature, Operation<Void> original) {
        try {
            original.call(feature);
        } catch (IllegalArgumentException unknown) {
            try {
                var f = SaplingBlock.class.getField("treeType");
                f.set(null, f.getType().getEnumConstants()[0]); // TREE: StructureGrowEvent needs a type
            } catch (ReflectiveOperationException ignored) { }
        }
    }
}
//?}
