package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.BoundingStationBlock;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** Draws the bounding mat from the minion's seat, and the treat the minion wants floating over its head. */
public class BoundingStationRenderer implements BlockEntityRenderer<BoundingStationBlock.Entity> {
    public BoundingStationRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(BoundingStationBlock.Entity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null || be.facing() == null) return;
        Direction facing = be.facing();
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos());
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        ps.translate(16, 0, 0); // this is the minion's seat (model x -1): the model's middle is one block over
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Craftsmithing.id("block/bounding_mat"));
        VertexConsumer vc = sprite.wrap(buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)));
        BoundingMatRig.RIG.render(ps, p -> vc, 1, lit, OverlayTexture.NO_OVERLAY, null, 0);
        ps.popPose();

        // the treat it wants, over its head
        if (be.phase == BoundingStationBlock.Entity.WANT && !be.wanted.isEmpty()) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(be.wanted));
            float t = be.getLevel().getGameTime() + pt;
            ps.pushPose();
            ps.translate(0.5, 2.1 + Math.sin(t / 6f) * 0.06, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(t * 4));
            ps.scale(0.6f, 0.6f, 0.6f);
            Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(item), ItemDisplayContext.FIXED, LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above(2)),
                    OverlayTexture.NO_OVERLAY, ps, buf, be.getLevel(), 0);
            ps.popPose();
        }
    }

    @Override public boolean shouldRenderOffScreen(BoundingStationBlock.Entity be) { return true; }

    @Override
    public AABB getRenderBoundingBox(BoundingStationBlock.Entity be) { return new AABB(be.getBlockPos()).inflate(2, 3, 2); }
}
