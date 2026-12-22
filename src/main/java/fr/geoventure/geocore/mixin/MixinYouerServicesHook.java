package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import net.minecraft.server.Main;
import org.spongepowered.asm.mixin.Mixin;

/** Empty on purpose: gives {@code MohistCompatPlugin} access to Main on Youer; see {@code YouerServices}. */
@Mixin(value = Main.class, priority = 1)
public abstract class MixinYouerServicesHook {
}
//?}
