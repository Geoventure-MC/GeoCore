package fr.geoventure.probe.platform.neoforge;

//? if neoforge {
import fr.geoventure.geocore.gametest.GameTests;
import fr.geoventure.geocore.platform.ModEntries;
import fr.geoventure.geocore.platform.Platform;
import fr.geoventure.probe.ProbeClient;
import fr.geoventure.probe.ProbeEntry;
import fr.geoventure.probe.ProbeGameTests;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@Mod(ProbeEntry.MOD_ID)
public final class ProbeNeoForge {

    public ProbeNeoForge(IEventBus bus) {
        ModEntries.start(new ProbeEntry());
        if (Platform.isClient()) ProbeClient.init();
        bus.addListener((RegisterGameTestsEvent event) -> GameTests.register(event, ProbeGameTests.TESTS));
    }
}
//?}
