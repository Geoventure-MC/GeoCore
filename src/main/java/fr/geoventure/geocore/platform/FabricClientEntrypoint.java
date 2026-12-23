package fr.geoventure.geocore.platform;

//? if fabric {
/*import net.fabricmc.api.ClientModInitializer;

/^*
 * GeoCore's Fabric client entrypoint. Fabric runs client entrypoints in no particular order, so a mod's clientbound
 * payload handlers may be registered after another mod already installed its own; GeoCore installs whatever is
 * still missing once the client has started, before any connection exists.
 ^/
public final class FabricClientEntrypoint implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        //? if <1.21 {
        /^net.fabricmc.loader.api.FabricLoader loader = net.fabricmc.loader.api.FabricLoader.getInstance();
        // Chunk models (Disguises, connected textures) need a Fabric renderer under Sodium 0.5, which only Indium adds.
        // Indium is client-only, so this is checked here rather than in fabric.mod.json, which servers also read.
        if (!loader.isDevelopmentEnvironment() && !loader.isModLoaded("indium")) {
            throw new IllegalStateException("GeoCore on Minecraft 1.20.1 Fabric requires Indium (and Sodium): "
                    + "https://modrinth.com/mod/indium");
        }^/
        //?}
        fr.geoventure.geocore.world.RecipeTables.initClient();
        fr.geoventure.geocore.client.WornModels.install();
        fr.geoventure.geocore.data.DataFiles.initClient();
        fr.geoventure.geocore.profiler.ProfilerCommands.initClient();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(
                client -> fr.geoventure.geocore.net.GeoCoreNetwork.flushClientRegistrations());
    }
}
*///?}
