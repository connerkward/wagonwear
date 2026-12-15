package io.github.connerkward.wagonwear;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Wear carried by a spare wheel item (tag tradewind_wagons:wheels) as the {@code tradewind_wagons:wear} data component: absent = fresh,
 * up to 100. A wheel taken off a still-working wagon keeps the wagon's wear, can be repaired at a Farrier Station (needs hoofwear)
 * and fitted again. Absent at 0 so fresh wheels keep stacking.
 */
public final class WheelWear {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, WagonWearMod.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> WEAR = COMPONENTS.registerComponentType("wear",
            b -> b.persistent(Codec.floatRange(0f, WearModel.MAX_WEAR)).networkSynchronized(ByteBufCodecs.FLOAT));

    private WheelWear() {}

    static void register(IEventBus modBus) { COMPONENTS.register(modBus); }

    public static float get(ItemStack wheel) {
        Float w = wheel.get(WEAR);
        return w == null ? 0f : w;
    }

    /** One wheel of the same item with the given wear (component removed at ~0). */
    public static ItemStack withWear(ItemStack wheel, float wear) {
        ItemStack out = wheel.copyWithCount(1);
        if (wear <= 0.05f) out.remove(WEAR); else out.set(WEAR, Math.min(WearModel.MAX_WEAR, wear));
        return out;
    }
}
