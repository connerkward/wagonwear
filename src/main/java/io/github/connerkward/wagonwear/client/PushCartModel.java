package io.github.connerkward.wagonwear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import io.github.connerkward.wagonwear.WagonWearMod;

/**
 * The push cart: plank bed with three low walls, an iron axle, a pull handle with a cross-grip, and two spoked wheels
 * (8-segment rim + 4 spokes + hub). Model space is the usual entity space (1 px = 1/16 block, y down, ground at y = 24);
 * the handle points to -z, which is the entity's front. Texture zones are described in tools/gen_pushcart_art.py.
 */
public final class PushCartModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WagonWearMod.MODID, "push_cart"), "main");

    private static final int OAK = 0, DARK = 32, IRON = 64, SPRUCE = 96;
    private static final float WHEEL_Y = 17f;   // axle height: ground at 24, wheel radius 7
    private static final float WHEEL_X = 10.5f; // wheel centre, outside the bed walls

    private final ModelPart root;
    private final ModelPart wheelL, wheelR;

    public PushCartModel(ModelPart root) {
        this.root = root;
        this.wheelL = root.getChild("wheel_l");
        this.wheelR = root.getChild("wheel_r");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("bed", CubeListBuilder.create().texOffs(0, OAK)
                .addBox(-8f, 13f, -13f, 16f, 2f, 26f), PartPose.ZERO);
        root.addOrReplaceChild("wall_l", CubeListBuilder.create().texOffs(0, OAK)
                .addBox(-8f, 7f, -13f, 1f, 6f, 26f), PartPose.ZERO);
        root.addOrReplaceChild("wall_r", CubeListBuilder.create().texOffs(0, OAK)
                .addBox(7f, 7f, -13f, 1f, 6f, 26f), PartPose.ZERO);
        root.addOrReplaceChild("tailboard", CubeListBuilder.create().texOffs(0, OAK)
                .addBox(-7f, 7f, 12f, 14f, 6f, 1f), PartPose.ZERO);
        root.addOrReplaceChild("front_rail", CubeListBuilder.create().texOffs(0, OAK)
                .addBox(-7f, 10f, -13f, 14f, 3f, 1f), PartPose.ZERO);
        root.addOrReplaceChild("axle", CubeListBuilder.create().texOffs(0, IRON)
                .addBox(-WHEEL_X - 1f, WHEEL_Y - 1f, -1f, 2f * WHEEL_X + 2f, 2f, 2f), PartPose.ZERO);
        root.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(0, SPRUCE)
                .addBox(-1f, 10f, -27f, 2f, 2f, 15f), PartPose.ZERO);
        root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(0, SPRUCE)
                .addBox(-6f, 9.5f, -28.5f, 12f, 3f, 2f), PartPose.ZERO);
        root.addOrReplaceChild("band_front", CubeListBuilder.create().texOffs(0, IRON)
                .addBox(-8.2f, 6.8f, -13.2f, 16.4f, 1.2f, 1.4f), PartPose.ZERO);
        root.addOrReplaceChild("band_back", CubeListBuilder.create().texOffs(0, IRON)
                .addBox(-8.2f, 6.8f, 11.8f, 16.4f, 1.2f, 1.4f), PartPose.ZERO);

        addWheel(root, "wheel_l", -WHEEL_X);
        addWheel(root, "wheel_r", WHEEL_X);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void addWheel(PartDefinition root, String name, float x) {
        PartDefinition wheel = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, IRON)
                .addBox(-1.5f, -2f, -2f, 3f, 4f, 4f), PartPose.offset(x, WHEEL_Y, 0f)); // hub
        for (int k = 0; k < 8; k++) { // rim: 8 flat segments around radius ~6.7
            wheel.addOrReplaceChild("rim" + k, CubeListBuilder.create().texOffs(0, DARK)
                    .addBox(-1f, -7.6f, -2.8f, 2f, 1.9f, 5.6f), PartPose.rotation((float) (k * Math.PI / 4.0), 0f, 0f));
        }
        for (int k = 0; k < 4; k++) { // spokes
            wheel.addOrReplaceChild("spoke" + k, CubeListBuilder.create().texOffs(0, DARK)
                    .addBox(-0.5f, -6.2f, -0.6f, 1f, 12.4f, 1.2f), PartPose.rotation((float) (k * Math.PI / 4.0), 0f, 0f));
        }
    }

    /** @param roll wheel rotation in radians about the axle; @param lostRightWheel hide the right wheel (broken down) */
    public void render(PoseStack ps, VertexConsumer vc, int light, int overlay, float roll, boolean lostRightWheel) {
        wheelL.xRot = roll;
        wheelR.xRot = roll;
        wheelR.visible = !lostRightWheel;
        root.render(ps, vc, light, overlay);
    }
}
