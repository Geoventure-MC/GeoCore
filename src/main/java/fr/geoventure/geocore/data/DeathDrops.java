package fr.geoventure.geocore.data;

//? if neoforge && >=26.3 {
import java.util.ArrayList;
import net.minecraft.world.entity.item.ItemEntity;

/** Marks {@code Entity.captureDrops()} as collecting a player's death drops (see MixinYouerPlayerDrops). */
public final class DeathDrops extends ArrayList<ItemEntity> {}
//?}
