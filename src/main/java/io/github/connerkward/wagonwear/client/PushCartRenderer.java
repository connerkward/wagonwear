package io.github.connerkward.wagonwear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.connerkward.wagonwear.WagonWearMod;
import io.github.connerkward.wagonwear.pushcart.PushCartEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the push cart with {@link PushCartModel}. Wheels roll with the distance the cart actually moved on screen. A
 * broken-down cart (see ClientBroken) loses its right wheel and its tail drops, matching the Trotting Wagons / Icy's look.
 */
public class PushCartRenderer extends EntityRenderer<PushCartEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WagonWearMod.MODID, "textures/entity/push_cart.png");
    private static final float WHEEL_RADIUS_BLOCKS = 7f / 16f;

    private final PushCartModel model;
    /** per-cart: last rendered x, z and the accumulated roll angle */
    private final Map<PushCartEntity, float[]> rolling = new WeakHashMap<>();

    public PushCartRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new PushCartModel(ctx.bakeLayer(PushCartModel.LAYER));
        this.shadowRadius = 0.7f;
    }

    @Override
    public void render(PushCartEntity cart, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        boolean broken = ClientBroken.is(cart.getId());
        float bodyYaw = Mth.rotLerp(partial, cart.yRotO, cart.getYRot());

        double x = Mth.lerp(partial, cart.xOld, cart.getX());
        double z = Mth.lerp(partial, cart.zOld, cart.getZ());
        float[] st = rolling.computeIfAbsent(cart, c -> new float[]{(float) x, (float) z, 0f});
        double dx = x - st[0], dz = z - st[1];
        // forward = (-sin yaw, cos yaw); roll positive when moving forward
        double forward = dx * -Mth.sin(bodyYaw * Mth.DEG_TO_RAD) + dz * Mth.cos(bodyYaw * Mth.DEG_TO_RAD);
        if (Math.abs(dx) + Math.abs(dz) < 4.0) st[2] += (float) (forward / WHEEL_RADIUS_BLOCKS); // ignore teleports
        st[0] = (float) x;
        st[1] = (float) z;

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180f - bodyYaw));
        if (broken) {
            // Crashed: roll onto the side whose wheel is gone until the bare axle end meets the ground, pivoting on the
            // surviving wheel's ground contact (local +x here), then sag the tail (model +z) a little.
            double pivot = WagonWearClient.pushCartHalfTrack();
            ps.translate(pivot, 0.0, 0.0);
            ps.mulPose(Axis.ZP.rotationDegrees(WagonWearClient.pushCartRollDegrees()));
            ps.translate(-pivot, 0.0, 0.0);
            ps.mulPose(Axis.XP.rotationDegrees(5f));
        }
        ps.scale(-1f, -1f, 1f);
        ps.translate(0.0, -1.501, 0.0);
        model.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, st[2], broken);
        ps.popPose();
        super.render(cart, yaw, partial, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(PushCartEntity cart) { return TEXTURE; }
}
