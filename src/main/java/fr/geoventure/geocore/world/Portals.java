package fr.geoventure.geocore.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.portal.PortalShape;

/** Portal-frame validation and loader vetoes share one creation path. */
public final class Portals {
    private Portals() {
    }

    public static boolean tryCreate(ServerLevel level, BlockPos pos, Direction.Axis axis) {
        var portal = PortalShape.findEmptyPortalShape(level, pos, axis);
        //? if neoforge {
        portal = net.neoforged.neoforge.event.EventHooks.onTrySpawnPortal(level, pos, portal);
        //?} elif forge {
        /*portal = net.minecraftforge.event.ForgeEventFactory.onTrySpawnPortal(level, pos, portal);
         *///?}
        //? if >=1.21.11 {
        portal.ifPresent(shape -> fill(shape, level));
        //?} else {
        /*portal.ifPresent(PortalShape::createPortalBlocks);
         *///?}
        return portal.isPresent();
    }

    //? if >=1.21.11 {
    /** Youer replaces {@code createPortalBlocks(LevelAccessor)} with {@code (LevelAccessor, Entity)}. */
    private static void fill(PortalShape shape, ServerLevel level) {
        try {
            shape.createPortalBlocks(level);
        } catch (NoSuchMethodError hybrid) {
            try {
                PortalShape.class.getMethod("createPortalBlocks", net.minecraft.world.level.LevelAccessor.class,
                        net.minecraft.world.entity.Entity.class).invoke(shape, level, null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("No portal filling method on this server", e);
            }
        }
    }
    //?}
}
