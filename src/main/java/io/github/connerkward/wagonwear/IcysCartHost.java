package io.github.connerkward.wagonwear;

import icy.betterhorses.net.entity.HorseCartEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.Vec3;

/** Icy's Better Horses cart / draft wagon. The cart is glued to its bound horse, so a broken cart roots that horse. */
final class IcysCartHost implements WagonHost {
    @Override public boolean horseDrawn() { return true; }

    @Override public boolean enabled() { return WagonWearConfig.HOST_ICYS_CART.get(); }

    @Override public boolean matches(Entity entity) {
        return entity instanceof HorseCartEntity cart && !cart.isPlaced();
    }

    @Override public boolean drivenByPlayer(Entity wagon) {
        AbstractHorse horse = ((HorseCartEntity) wagon).boundHorse();
        return horse != null && WagonWearEvents.playerOnHorse(horse);
    }

    @Override public boolean pulledBy(Entity wagon, Entity horse) {
        return ((HorseCartEntity) wagon).boundHorse() == horse;
    }

    @Override public void holdStopped(Entity wagon) {
        AbstractHorse horse = ((HorseCartEntity) wagon).boundHorse();
        if (horse == null) return;
        horse.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 9, false, false, false));
        Vec3 v = horse.getDeltaMovement();
        horse.setDeltaMovement(0.0, v.y, 0.0);
    }
}
