package fr.geoventure.geocore.mixin;

import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The generator a creative tab builds its own entries from, which vanilla keeps private; see {@code Tabs.snapshot}. */
@Mixin(CreativeModeTab.class)
public interface CreativeModeTabAccess {

    @Accessor("displayItemsGenerator")
    CreativeModeTab.DisplayItemsGenerator geocore$displayItemsGenerator();
}
