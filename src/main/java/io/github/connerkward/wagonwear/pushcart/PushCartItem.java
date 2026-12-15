package io.github.connerkward.wagonwear.pushcart;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Right-click a block to set the cart down on it. */
public class PushCartItem extends Item {
    public PushCartItem(Properties props) { super(props); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
        PushCartEntity cart = new PushCartEntity(PushCartRegistry.PUSH_CART.get(), level);
        cart.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, ctx.getRotation(), 0f);
        if (!level.noCollision(cart, cart.getBoundingBox())) return InteractionResult.FAIL;
        level.addFreshEntity(cart);
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }
}
