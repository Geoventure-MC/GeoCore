package fr.geoventure.geocore.harness;

import fr.geoventure.geocore.GeoCore;
import fr.geoventure.geocore.client.ClientTicks;
import fr.geoventure.geocore.platform.Platform;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Development: {@code -Dgeocore.mixinAudit=true} applies every mixin after the first client tick, so a mixin whose
 * target loads late (a GameTest class, a rarely opened screen) fails at startup instead of in play.
 */
final class MixinAudit {

    private static boolean done;

    private MixinAudit() {}

    static void installIfRequested() {
        if (!Boolean.getBoolean("geocore.mixinAudit") || !Platform.isDevelopment()) return;
        ClientTicks.onEndTick(() -> {
            if (done) return;
            done = true;
            GeoCore.LOG.info("[mixin audit] applying every mixin");
            MixinEnvironment.getCurrentEnvironment().audit();
            GeoCore.LOG.info("[mixin audit] finished");
        });
    }
}
