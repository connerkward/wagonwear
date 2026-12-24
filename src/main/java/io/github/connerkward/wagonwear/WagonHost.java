package io.github.connerkward.wagonwear;

import net.minecraft.world.entity.Entity;

/** One supported wagon mod. Implementations live in isolated classes so a missing host never loads. */
public interface WagonHost {
    boolean enabled();

    boolean matches(Entity entity);

    /** True for hosts pulled by horses: when hoofwear is installed their distance comes from its pull signal, not our own measuring. */
    default boolean horseDrawn() { return false; }

    /** Per-host wheel wear multiplier. */
    default double wearMultiplier() { return 1.0; }

    /** Extra load factor in [0,1] on top of passengers (cargo), scaled by the config load cap. */
    default double cargoFraction(Entity wagon) { return 0.0; }

    /** Host-specific "a player drives this" beyond passengers (an Icy's cart's ridden horse). */
    default boolean drivenByPlayer(Entity wagon) { return false; }

    /** True when {@code horse} is hitched to this wagon, so its rider can be told why it will not move. */
    default boolean pulledBy(Entity wagon, Entity horse) { return false; }

    /** Called every tick while the wagon is broken down: keep it from moving. */
    void holdStopped(Entity wagon);
}
