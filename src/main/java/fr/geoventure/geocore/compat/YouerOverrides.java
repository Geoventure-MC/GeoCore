package fr.geoventure.geocore.compat;

//? if neoforge && >=26.3 {
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Youer gives {@code Entity.remove} and {@code Mob.setTarget} a Bukkit cause and calls only those longer methods; the
 * vanilla ones stay as plain relays, so a mod's override of them never runs. The Youer mixins send the longer call back
 * through the vanilla method when the entity's class overrides it.
 */
public final class YouerOverrides {
    private YouerOverrides() {}

    /** On every entity: whether the call in progress already went through the vanilla method. */
    public interface Marked {
        boolean geocore$viaVanilla();

        void geocore$viaVanilla(boolean value);
    }

    private static final ClassValue<Boolean> REMOVE = overridden("remove", Entity.RemovalReason.class);
    private static final ClassValue<Boolean> SET_TARGET = overridden("setTarget", LivingEntity.class);

    public static boolean remove(Object entity) {
        return REMOVE.get(entity.getClass());
    }

    public static boolean setTarget(Object mob) {
        return SET_TARGET.get(mob.getClass());
    }

    private static ClassValue<Boolean> overridden(String name, Class<?> argument) {
        return new ClassValue<>() {
            @Override
            protected Boolean computeValue(Class<?> type) {
                try {
                    return !type.getMethod(name, argument).getDeclaringClass().getName().startsWith("net.minecraft.");
                } catch (NoSuchMethodException e) {
                    return false;
                }
            }
        };
    }
}
//?}
