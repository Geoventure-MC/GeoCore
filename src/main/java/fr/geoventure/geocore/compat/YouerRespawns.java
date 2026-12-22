package fr.geoventure.geocore.compat;

//? if neoforge && >=26.3 {
import fr.geoventure.geocore.mixin.MixinYouerAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Youer, as every Bukkit server, respawns a player in the same object, where NeoForge builds a new one. Mod state that a
 * death or an End return should clear would then stay: attachments without {@code copyOnDeath} (every
 * {@link fr.geoventure.geocore.data.EntityData}, so radiation) and permanent attribute modifiers.
 */
public final class YouerRespawns {
    private YouerRespawns() {}

    /**
     * What {@code PlayerEvent.Clone} gives as the original: a stand-in that takes the attachments away from
     * {@code player}, which then has only what NeoForge and the mods' own handlers copy back, as a new player would.
     */
    public static ServerPlayer original(ServerPlayer player) {
        // A FakePlayer: a plain ServerPlayer would read the player's advancements from disk again.
        ServerPlayer original = new FakePlayer(player.level(), player.getGameProfile());
        original.snapTo(player.position(), player.getYRot(), player.getXRot());
        original.getInventory().replaceWith(player.getInventory());
        original.getPersistentData().merge(player.getPersistentData());
        var from = (MixinYouerAttachments) player;
        ((MixinYouerAttachments) original).geocore$attachments(from.geocore$attachments());
        from.geocore$attachments(null);
        dropModifiers(player);
        return original;
    }

    /** Only the mods' permanent modifiers: plugins expect theirs to outlive a death, and equipment's are transient. */
    private static void dropModifiers(ServerPlayer player) {
        var attributes = player.getAttributes();
        for (var packed : attributes.pack()) {
            var instance = attributes.getInstance(packed.attribute());
            if (instance == null) continue;
            for (var modifier : packed.modifiers()) {
                String namespace = modifier.id().getNamespace();
                if (!namespace.equals("minecraft") && ModList.get().isLoaded(namespace)) instance.removeModifier(modifier.id());
            }
        }
        // The effects of a player back from the End are still active; those of a dead one are removed right after this.
        for (var effect : player.getActiveEffects()) {
            effect.getEffect().value().addAttributeModifiers(attributes, effect.getAmplifier());
        }
    }
}
//?}
