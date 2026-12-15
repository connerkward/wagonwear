package io.github.connerkward.wagonwear;

import io.github.connerkward.hoofwear.api.FarrierService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Farrier Station service (registered with hoofwear): worn spare wheel + iron ingots -> repaired wheel, at zero XP. */
final class WheelRepairService implements FarrierService {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(WagonWearMod.MODID, "wheel_repair");

    @Override public ResourceLocation id() { return ID; }

    @Override public boolean acceptsLeft(ItemStack stack) { return stack.is(WagonWearEvents.WHEELS); }

    @Override public boolean acceptsRight(ItemStack stack) { return stack.is(Items.IRON_INGOT); }

    @Override public Result tryService(ItemStack left, ItemStack right) {
        if (!left.is(WagonWearEvents.WHEELS) || !right.is(Items.IRON_INGOT)) return null;
        float wear = WheelWear.get(left);
        if (wear <= 0.05f) return null;
        double per = WagonWearConfig.IRON_WEAR_PER_INGOT.get();
        int used = Math.min(right.getCount(), Math.max(1, (int) Math.ceil(wear / per)));
        return new Result(WheelWear.withWear(left, (float) Math.max(0.0, wear - used * per)), used);
    }
}
