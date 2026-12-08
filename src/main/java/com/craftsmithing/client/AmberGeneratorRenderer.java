package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.AmberGeneratorBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Draws the resource generator from its gap, and the block growing in the gap: small, growing, then glowing when ripe. */
public class AmberGeneratorRenderer implements BlockEntityRenderer<AmberGeneratorBlock.Entity> {
    public AmberGeneratorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(AmberGeneratorBlock.Entity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null || be.facing() == null) return;
        Direction facing = be.facing();
        int lit = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos());
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Craftsmithing.id("block/resource_generator"));
        VertexConsumer vc = sprite.wrap(buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)));
        ResourceGeneratorRig.RIG.render(ps, p -> vc, 1, lit, OverlayTexture.NO_OVERLAY, null, 0);
        ps.popPose();

        if (be.growing.isEmpty() || be.phase == AmberGeneratorBlock.Entity.NONE || be.phase == AmberGeneratorBlock.Entity.POP) return;
        BlockState grown = com.craftsmithing.harvest.Harvesting.shown(BuiltInRegistries.ITEM.get(ResourceLocation.parse(be.growing)));
        float t = be.getLevel().getGameTime() - be.phaseAt + pt;
        float size, bob = 0, shake = 0;
        int glow = lit;
        switch (be.phase) {
            case AmberGeneratorBlock.Entity.GROW -> size = 0.15f + 0.5f * Math.min(1, t / be.growLen);
            case AmberGeneratorBlock.Entity.RIPE -> {
                size = 0.65f + 0.03f * (float) Math.sin(t / 2);
                bob = 0.03f * (float) Math.sin(t / 3);
                glow = LightTexture.FULL_BRIGHT;   // ripe: it glows
                if (t < be.peakLen()) size += 0.05f; // the perfect moment: it swells a little
            }
            default -> { // crumbling away
                size = 0.65f * Math.max(0, 1 - t / AmberGeneratorBlock.Entity.CRUMBLE_LEN);
                shake = 0.02f;
            }
        }
        if (size <= 0.01f) return;
        ps.pushPose();
        float sx = shake == 0 ? 0 : (float) (Math.random() - 0.5) * shake;
        ps.translate(0.5 + sx, 9 / 16.0 + bob, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(be.phase == AmberGeneratorBlock.Entity.RIPE ? t * 2 : 0));
        ps.scale(size, size, size);
        ps.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(grown, ps, buf, glow, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    @Override public boolean shouldRenderOffScreen(AmberGeneratorBlock.Entity be) { return true; }

    @Override
    public AABB getRenderBoundingBox(AmberGeneratorBlock.Entity be) { return new AABB(be.getBlockPos()).inflate(2, 3, 2); }
}
