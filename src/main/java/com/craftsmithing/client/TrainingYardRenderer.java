package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.TrainingYardBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;

/** Draws the training dummy from its post, playing the user's animations for whatever it's doing. */
public class TrainingYardRenderer implements BlockEntityRenderer<TrainingYardBlock.Entity> {
    public TrainingYardRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(TrainingYardBlock.Entity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null || be.facing() == null) return;
        Direction facing = be.facing();
        long now = be.getLevel().getGameTime();
        float since = (now - be.stateAt + pt) / 20f;
        Rig rig = TrainingYardRig.RIG;
        Rig.Anim anim = null;
        float time = since;
        switch (be.state) {
            case TrainingYardBlock.Entity.REST -> { anim = rig.anims.get("training_idel"); time = (now + pt) / 20f; }
            case TrainingYardBlock.Entity.WINDUP, TrainingYardBlock.Entity.MISSED -> anim = rig.anims.get(switch (be.attack) {
                case TrainingYardBlock.Entity.PLUS -> "attack_right";
                case TrainingYardBlock.Entity.MINUS -> "attack_left";
                default -> "hit_middle"; });
            case TrainingYardBlock.Entity.BLOCKED -> anim = rig.anims.get("interupted,");
            case TrainingYardBlock.Entity.TIRED -> anim = rig.anims.get("you_faild");
            default -> {}
        }
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above(2));
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Craftsmithing.id("block/training_yard"));
        VertexConsumer vc = sprite.wrap(buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)));
        rig.render(ps, p -> vc, 1, lit, OverlayTexture.NO_OVERLAY, anim, time);
        ps.popPose();
    }

    @Override public boolean shouldRenderOffScreen(TrainingYardBlock.Entity be) { return true; }

    @Override
    public AABB getRenderBoundingBox(TrainingYardBlock.Entity be) { return new AABB(be.getBlockPos()).inflate(2, 3, 2); }
}
