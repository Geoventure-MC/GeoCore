package fr.geoventure.geocore.data;

//? if neoforge && >=26.3 {
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Block entities whose mod is gone: vanilla skips them and their contents are lost at the first chunk load. A mod that
 * takes over an old namespace gets their data here, on the server thread, once the chunk is up. Works on NeoForge and on
 * Youer, which never posts ChunkDataEvent.Load.
 */
public final class RetiredBlockEntities {
    /** Gets the raw data as saved by the old version; the block itself is already converted (or air). */
    @FunctionalInterface
    public interface Handler {
        void accept(ServerLevel level, BlockPos pos, CompoundTag data);
    }

    private record Found(ServerLevel level, BlockPos pos, CompoundTag data, Handler handler) {}

    private static final Map<String, Handler> HANDLERS = new ConcurrentHashMap<>();
    // Chunks are read off the server thread on Youer.
    private static final Queue<Found> FOUND = new ConcurrentLinkedQueue<>();

    private static final String WAIT = "geocore:wait";
    private static boolean listening;

    private RetiredBlockEntities() {}

    /** At mod construction. */
    public static synchronized void register(String namespace, Handler handler) {
        HANDLERS.put(namespace, handler);
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick());
            NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> FOUND.clear());
        }
    }

    /** Called while a chunk is read, from any thread. */
    public static void collect(ServerLevel level, List<CompoundTag> blockEntities) {
        if (HANDLERS.isEmpty()) return;
        for (CompoundTag tag : blockEntities) {
            String id = tag.getStringOr("id", "");
            int colon = id.indexOf(':');
            Handler handler = colon < 0 ? null : HANDLERS.get(id.substring(0, colon));
            if (handler != null) FOUND.add(new Found(level,
                    new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0)), tag.copy(), handler));
        }
    }

    private static void tick() {
        for (int left = FOUND.size(); left > 0; left--) {
            Found f = FOUND.poll();
            if (f == null) return;
            LevelChunk chunk = f.level().getChunkSource().getChunkNow(f.pos().getX() >> 4, f.pos().getZ() >> 4);
            // Not fully loaded yet: wait. A chunk dropped before that was not saved, so it is collected again next time.
            if (chunk == null) {
                if (f.level().getChunkSource().hasChunk(f.pos().getX() >> 4, f.pos().getZ() >> 4)) FOUND.add(f);
                else if (f.data().getIntOr(WAIT, 0) < 600) {
                    f.data().putInt(WAIT, f.data().getIntOr(WAIT, 0) + 1);
                    FOUND.add(f);
                }
                continue;
            }
            f.data().remove(WAIT);
            chunk.markUnsaved(); // or the old data would be read, and handed out, again at every load
            f.handler().accept(f.level(), f.pos(), f.data());
        }
    }
}
//?}
