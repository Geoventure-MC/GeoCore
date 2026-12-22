package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import fr.geoventure.geocore.compat.YouerOverrides;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Youer only: the flag of {@link YouerOverrides.Marked}. */
@Mixin(Entity.class)
public abstract class MixinYouerMarked implements YouerOverrides.Marked {
    @Unique
    private boolean geocore$viaVanilla;

    @Override
    public boolean geocore$viaVanilla() {
        return geocore$viaVanilla;
    }

    @Override
    public void geocore$viaVanilla(boolean value) {
        geocore$viaVanilla = value;
    }
}
//?}
