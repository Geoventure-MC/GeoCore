package fr.geoventure.geocore.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Pont de compatibilite Mohist 1.20.1 pour GeoCore :
 * sous serveur hybride Mohist, {@code PlayerList.respawn(ServerPlayer, boolean)}
 * remplace l'appel vanilla {@code MinecraftServer.overworld()} par
 * {@code MinecraftServer.getLevel(Level.OVERWORLD)}. Ce plugin bascule alors de
 * {@code MixinPlayerListRespawns} vers {@code MixinPlayerListRespawnsMohist} afin
 * de conserver les hooks {@code Respawns.RULES}, {@code Respawns.FALLBACKS} et
 * {@code WorldAttributes.BED_SPAWN} au lieu de les desactiver.
 */
public final class MohistCompatPlugin implements IMixinConfigPlugin {

    static final String STANDARD_RESPAWN_MIXIN = "fr.geoventure.geocore.mixin.MixinPlayerListRespawns";
    static final String MOHIST_RESPAWN_MIXIN = "fr.geoventure.geocore.mixin.MixinPlayerListRespawnsMohist";

    /** Youer 26.3 : {@code PlayerList.respawn} passe par {@code findRespawnPositionAndUseSpawnBlock0}. */
    static final String SELECTION_MIXIN = "fr.geoventure.geocore.mixin.MixinRespawnSelection";
    static final String YOUER_SELECTION_MIXIN = "fr.geoventure.geocore.mixin.MixinRespawnSelectionYouer";

    private static final boolean MOHIST = detect("com/mohistmc/MohistMCStart.class", "com/mohistmc/MohistMC.class");
    private static final boolean YOUER = detect("com/mohistmc/youer/Metrics.class");

    private static boolean detect(String... classes) {
        ClassLoader[] loaders = new ClassLoader[] {
                Thread.currentThread().getContextClassLoader(),
                MohistCompatPlugin.class.getClassLoader(),
                ClassLoader.getSystemClassLoader()
        };
        for (ClassLoader cl : loaders) {
            if (cl == null) {
                continue;
            }
            for (String name : classes) {
                if (cl.getResource(name) != null) return true;
            }
        }
        return false;
    }

    static boolean selectMixin(boolean isMohist, String mixinClassName) {
        if (MOHIST_RESPAWN_MIXIN.equals(mixinClassName)) {
            return isMohist;
        }
        if (STANDARD_RESPAWN_MIXIN.equals(mixinClassName)) {
            return !isMohist;
        }
        return true;
    }

    static final String YOUER_SERVICES_MIXIN = "fr.geoventure.geocore.mixin.MixinYouerServicesHook";
    /** Every Youer-only mixin but the respawn selection is named {@code MixinYouer*}. */
    static final String YOUER_MIXINS = "fr.geoventure.geocore.mixin.MixinYouer";

    static boolean selectYouerMixin(boolean isYouer, String mixinClassName) {
        if (YOUER_SELECTION_MIXIN.equals(mixinClassName) || mixinClassName.startsWith(YOUER_MIXINS)) return isYouer;
        return !SELECTION_MIXIN.equals(mixinClassName) || !isYouer;
    }

    @Override
    public void onLoad(String mixinPackage) {
        if (YOUER) System.out.println("[GeoCore] Youer detecte : MixinRespawnSelectionYouer active.");
        if (MOHIST) {
            System.out.println("[GeoCore-MohistCompat] Mohist detecte : MixinPlayerListRespawnsMohist active a la place de MixinPlayerListRespawns.");
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return selectMixin(MOHIST, mixinClassName) && selectYouerMixin(YOUER, mixinClassName);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (YOUER_SERVICES_MIXIN.equals(mixinClassName)) YouerServices.addVanillaCall(targetClass);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
