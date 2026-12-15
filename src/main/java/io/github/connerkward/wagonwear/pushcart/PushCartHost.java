package io.github.connerkward.wagonwear.pushcart;

import io.github.connerkward.wagonwear.WagonHost;
import io.github.connerkward.wagonwear.WagonWearConfig;
import net.minecraft.world.entity.Entity;

/** Wear host for the push cart: a broken cart is let go and stays put. */
public final class PushCartHost implements WagonHost {
    @Override public boolean enabled() { return true; }
    @Override public boolean matches(Entity e) { return e instanceof PushCartEntity; }
    @Override public double wearMultiplier() { return WagonWearConfig.PUSH_WEAR_MULTIPLIER.get(); }
    @Override public double cargoFraction(Entity e) { return ((PushCartEntity) e).fill(); }
    @Override public boolean drivenByPlayer(Entity e) { return ((PushCartEntity) e).isPulled(); }
    @Override public void holdStopped(Entity e) { ((PushCartEntity) e).holdStill(); }
}
