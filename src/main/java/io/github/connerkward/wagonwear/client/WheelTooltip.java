package io.github.connerkward.wagonwear.client;

import io.github.connerkward.wagonwear.WagonWearMod;
import io.github.connerkward.wagonwear.WheelWear;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client only: shows the wear a spare wheel carries. */
@EventBusSubscriber(modid = WagonWearMod.MODID, value = Dist.CLIENT)
public final class WheelTooltip {
    private WheelTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent ev) {
        float wear = WheelWear.get(ev.getItemStack());
        if (wear <= 0f) return;
        ev.getToolTip().add(Component.translatable("tooltip.tradewind_wagons.wheel_wear", Math.round(wear)).withStyle(wear >= 75f ? ChatFormatting.RED : ChatFormatting.YELLOW));
    }
}
