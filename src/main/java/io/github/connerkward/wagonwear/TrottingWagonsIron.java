package io.github.connerkward.wagonwear;

import java.lang.reflect.Field;
import net.favouriteless.trotting_wagons.common.entities.base.AbstractWagon;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * MAP, not suppress: Trotting Wagons' native HP pool stays (combat still uses it) and its iron-ingot repair doubles as the wheel
 * service. Right-clicking a wagon with an iron ingot
 *  - while the wagon is damaged: Trotting Wagons heals and consumes the ingot as usual; this class also takes
 *    {@code service.ironWearPerIngot} off the wheel wear in the same click (we do not touch the ingot);
 *  - while the wagon is at full HP (Trotting Wagons would ignore the click) and its wheels are worn: this class consumes the ingot
 *    and takes the same wear off.
 * HP and wear stay separate pools: wear never lowers HP and never destroys the wagon. Registered only when Trotting Wagons is loaded.
 */
final class TrottingWagonsIron {
    private static final Field MAX_HEALTH = field("maxHealth");

    private TrottingWagonsIron() {}

    private static Field field(String name) {
        try {
            Field f = AbstractWagon.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            WagonWearMod.LOGGER.warn("Trotting Wagons field '{}' not found; the iron ingot will not double as a wheel service: {}", name, e.toString());
            return null;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract ev) {
        if (MAX_HEALTH == null || ev.getLevel().isClientSide || !(ev.getTarget() instanceof AbstractWagon wagon)) return;
        Player player = ev.getEntity();
        ItemStack stack = player.getItemInHand(ev.getHand());
        if (!stack.is(Items.IRON_INGOT) || player.isSecondaryUseActive() || !WagonWearEvents.isTracked(wagon)) return;
        float wear = WagonCondition.wear(wagon);
        if (wear <= 0f && !WagonCondition.broken(wagon)) return;
        boolean damaged;
        try {
            damaged = wagon.getHealth() < MAX_HEALTH.getInt(wagon);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        float after = (float) Math.max(0.0, wear - WagonWearConfig.IRON_WEAR_PER_INGOT.get());
        boolean wasBroken = WagonCondition.broken(wagon);
        WagonCondition.set(wagon, after, false);
        if (!damaged) {
            // Trotting Wagons would ignore this click, so the ingot is spent here on the wheels alone.
            if (!player.getAbilities().instabuild) stack.shrink(1);
            ev.setCanceled(true);
            ev.setCancellationResult(InteractionResult.SUCCESS);
        }
        if (wasBroken) WagonWearNet.broadcast(wagon, false);
        if (WagonWearConfig.MESSAGES.get())
            player.displayClientMessage(Component.translatable("message.tradewind_wagons.condition", WearModel.conditionPercent(after)), true);
    }
}
