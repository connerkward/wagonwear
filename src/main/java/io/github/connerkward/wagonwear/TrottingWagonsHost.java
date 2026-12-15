package io.github.connerkward.wagonwear;

import java.lang.reflect.Field;
import net.favouriteless.trotting_wagons.common.entities.base.AbstractWagon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Trotting Wagons 1.0.4. Its drive state (speedLevel/currentSpeed) is private, so a broken wagon is held via reflection. */
final class TrottingWagonsHost implements WagonHost {
    private static final Field SPEED_LEVEL = field("speedLevel");
    private static final Field CURRENT_SPEED = field("currentSpeed");

    private static Field field(String name) {
        try {
            Field f = AbstractWagon.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            WagonWearMod.LOGGER.warn("Trotting Wagons field '{}' not found; broken wagons cannot be held stopped: {}", name, e.toString());
            return null;
        }
    }

    @Override public boolean horseDrawn() { return true; }

    @Override public boolean enabled() { return WagonWearConfig.HOST_TROTTING_WAGONS.get(); }

    @Override public boolean matches(Entity entity) { return entity instanceof AbstractWagon; }

    @Override public void holdStopped(Entity wagon) {
        try {
            if (SPEED_LEVEL != null) SPEED_LEVEL.setInt(wagon, 0);
            if (CURRENT_SPEED != null) CURRENT_SPEED.setDouble(wagon, 0.0);
        } catch (IllegalAccessException e) {
            // setAccessible succeeded at class init, so this cannot happen; surface it if it ever does.
            throw new IllegalStateException(e);
        }
        Vec3 v = wagon.getDeltaMovement();
        wagon.setDeltaMovement(0.0, v.y, 0.0);
    }
}
