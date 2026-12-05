package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.ForgeBlock;
import com.craftsmithing.forge.Metal;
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
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;

/**
 * Draws a built forge from its heart (where the blast furnace was): the user's unlit or burning model, then the metal
 * in the three moulds: pouring from the pipes, cooling from bright to dark, and finally solid.
 */
public class ForgeRenderer implements BlockEntityRenderer<ForgeBlock.Entity> {
    private static final ResourceLocation UNLIT = Craftsmithing.id("block/forge_unlit"), ACTIVE = Craftsmithing.id("block/forge_active");
    /** each mould in model pixels: x0, z0, x1, z1 of the metal, its floor and full heights, and the pipe's centre z above it */
    private static final float[][] MOULDS = {
            {-39, -23, -25, -9, 1, 15, -17},
            {-39, -6.8f, -25, 6.8f, 11, 12.5f, 0},
            {-39, 9.2f, -25, 22.8f, 11, 12.5f, 16}};
    private static final ResourceLocation MOULD_FACE = Craftsmithing.id("block/part_mould_face");

    public ForgeRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    @Override
    public void render(ForgeBlock.Entity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return;
        Direction facing = be.facing();
        if (facing == null) return;
        boolean lit = be.getBlockState().getValue(ForgeBlock.LIT);
        int outside = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(facing));
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        ps.translate(0, 0, 16);   // the model's middle is one block behind the blast furnace
        TextureAtlasSprite body = sprite(lit ? ACTIVE : UNLIT);
        ps.pushPose();
        ps.translate(0, 0.05f, 0);   // a hair up, so its bottom doesn't flicker against the ground under it
        // drawn from both sides: the converted faces wind the other way round from what Minecraft's culling expects
        VertexConsumer vc = body.wrap(buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)));
        (lit ? ForgeActiveRig.RIG : ForgeUnlitRig.RIG).render(ps, p -> vc, 1, outside, OverlayTexture.NO_OVERLAY, null, 0);
        ps.popPose();

        long now = be.getLevel().getGameTime();
        VertexConsumer metal = buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        pool(ps, metal, be);
        for (int i = 0; i < 3; i++) {
            ForgeBlock.Mould m = be.moulds[i];
            if (m.empty()) continue;
            float t = now - m.pouredAt + pt;
            float[] r = MOULDS[i];
            int pour = ForgeBlock.Entity.POUR, cool = ForgeBlock.Entity.cool(i);
            float fill = Math.min(1, t / pour);
            float h = r[4] + (r[5] - r[4]) * fill;
            boolean done = t >= pour + cool;
            if (m.part != null) { partMould(ps, buf, metal, m, r, t, pour, cool, outside, be.getLevel()); continue; }
            if (done) {
                quadUp(ps, metal, sprite(solid(m.metal)), r[0], r[1], r[2], r[3], h, 0xFFFFFFFF, outside);
            } else {
                float heat = t < pour ? 1 : 1 - (t - pour) / cool;   // 1 molten .. 0 cool
                int c = shade(m.metal.colour, 0.45f + 0.55f * heat);
                int glow = heat > 0.3f ? LightTexture.FULL_BRIGHT : outside;
                quadUp(ps, metal, sprite(ForgeScreen.MOLTEN), r[0], r[1], r[2], r[3], h, c, glow);
                if (t < pour) stream(ps, metal, sprite(ForgeScreen.MOLTEN), -29, r[6], h, 16, m.metal.colour);
            }
        }
        ps.popPose();
    }

    /** a part mould sitting in a casting bench: the clay plate, metal filling its hole, then the finished part lying in it */
    private static void partMould(PoseStack ps, MultiBufferSource buf, VertexConsumer vc, ForgeBlock.Mould m, float[] r, float t, int pour, int cool, int light,
                                  net.minecraft.world.level.Level level) {
        float cx = (r[0] + r[2]) / 2, cz = (r[1] + r[3]) / 2, half = Math.min(r[2] - r[0], r[3] - r[1]) / 2 - 0.5f, y = r[4] + 0.6f;
        quadUp(ps, vc, sprite(MOULD_FACE), cx - half, cz - half, cx + half, cz + half, y, 0xFFFFFFFF, light);
        if (t < pour + cool) {
            float fill = Math.min(1, t / pour), heat = t < pour ? 1 : 1 - (t - pour) / cool;
            float in = half * 0.6f * fill;
            int c = shade(m.metal.colour, 0.45f + 0.55f * heat);
            quadUp(ps, vc, sprite(ForgeScreen.MOLTEN), cx - in, cz - in, cx + in, cz + in, y + 0.05f, c, heat > 0.3f ? LightTexture.FULL_BRIGHT : light);
            if (t < pour) stream(ps, vc, sprite(ForgeScreen.MOLTEN), -29, r[6], y, 16, m.metal.colour);
            return;
        }
        ps.pushPose();
        ps.translate(cx, y + 0.3f, cz);
        ps.scale(16 * 0.7f, 16 * 0.7f, 16 * 0.7f);
        ps.mulPose(Axis.XP.rotationDegrees(90));
        Minecraft.getInstance().getItemRenderer().renderStatic(m.part.make(com.craftsmithing.part.PartMaterial.ofMetal(m.metal)),
                net.minecraft.world.item.ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, level, 0);
        ps.popPose();
    }

    /**
     * The molten metal inside the forge, seen through the windows: the metals stacked like in the forge's screen, from
     * the floor up to just below the windows when nearly empty and near their top when full.
     */
    private static void pool(PoseStack ps, VertexConsumer vc, ForgeBlock.Entity be) {
        if (be.tank.isEmpty()) return;
        TextureAtlasSprite s = sprite(ForgeScreen.MOLTEN);
        float frac = Math.min(1, be.total() / (float) ForgeBlock.Entity.CAPACITY);
        float floor = 0.5f, top = 17 + 13 * frac, y = floor;
        int total = Math.max(1, be.total());
        for (int i = 0; i < be.tank.size(); i++) {
            ForgeBlock.Entity.Stack m = be.tank.get(i);
            float h = i == be.tank.size() - 1 ? top - y : (top - floor) * m.amount / total;
            box(ps, vc, s, -23.5f, y, -23.5f, 23.5f, y + h, 23.5f, m.metal.colour, i == be.tank.size() - 1);
            y += h;
        }
    }

    /** the sides (and top, if asked) of a block of molten metal */
    private static void box(PoseStack ps, VertexConsumer vc, TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1, int c, boolean lid) {
        PoseStack.Pose p = ps.last();
        int L = LightTexture.FULL_BRIGHT;
        float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV0() + (s.getV1() - s.getV0()) * Math.min(1, (y1 - y0) / 16f);
        float[][] sides = {{x0, z0, x1, z0, 0, -1}, {x1, z1, x0, z1, 0, 1}, {x0, z1, x0, z0, -1, 0}, {x1, z0, x1, z1, 1, 0}};
        for (float[] q : sides) {
            vertex(p, vc, q[0], y1, q[1], u0, v0, c, L, q[4], 0, q[5]);
            vertex(p, vc, q[0], y0, q[1], u0, v1, c, L, q[4], 0, q[5]);
            vertex(p, vc, q[2], y0, q[3], u1, v1, c, L, q[4], 0, q[5]);
            vertex(p, vc, q[2], y1, q[3], u1, v0, c, L, q[4], 0, q[5]);
        }
        if (lid) quadUp(ps, vc, s, x0, z0, x1, z1, y1, c, L);
    }

    /** the texture of the metal once it has set */
    private static ResourceLocation solid(Metal m) {
        return switch (m) {
            case COPPER, IRON, GOLD -> ResourceLocation.withDefaultNamespace("block/" + m.id + "_block");
            default -> Craftsmithing.id("block/" + m.id + "_block");
        };
    }

    private static int shade(int argb, float f) {
        int r = (int) (((argb >> 16) & 255) * f), g = (int) (((argb >> 8) & 255) * f), b = (int) ((argb & 255) * f);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, int c, int light, float nx, float ny, float nz) {
        vc.addVertex(pose, x, y, z).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    /** a flat surface facing up at height y */
    private static void quadUp(PoseStack ps, VertexConsumer vc, TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y, int c, int light) {
        PoseStack.Pose p = ps.last();
        float u0 = s.getU0(), u1 = s.getU0() + (s.getU1() - s.getU0()) * Math.min(1, (x1 - x0) / 16f);
        float v0 = s.getV0(), v1 = s.getV0() + (s.getV1() - s.getV0()) * Math.min(1, (z1 - z0) / 16f);
        vertex(p, vc, x0, y, z0, u0, v0, c, light, 0, 1, 0);
        vertex(p, vc, x0, y, z1, u0, v1, c, light, 0, 1, 0);
        vertex(p, vc, x1, y, z1, u1, v1, c, light, 0, 1, 0);
        vertex(p, vc, x1, y, z0, u1, v0, c, light, 0, 1, 0);
    }

    /** a thin falling stream of molten metal, 2 px across, from the pipe down to the metal */
    private static void stream(PoseStack ps, VertexConsumer vc, TextureAtlasSprite s, float cx, float cz, float bottom, float top, int c) {
        PoseStack.Pose p = ps.last();
        float a = cx - 1, b = cx + 1, d = cz - 1, e = cz + 1;
        float u0 = s.getU0(), u1 = s.getU0() + (s.getU1() - s.getU0()) * 2 / 16f;
        float v0 = s.getV0(), v1 = s.getV0() + (s.getV1() - s.getV0()) * Math.min(1, (top - bottom) / 16f);
        int L = LightTexture.FULL_BRIGHT;
        float[][] sides = {{a, d, b, d, 0, -1}, {b, e, a, e, 0, 1}, {a, e, a, d, -1, 0}, {b, d, b, e, 1, 0}};
        for (float[] q : sides) {
            vertex(p, vc, q[0], top, q[1], u0, v0, c, L, q[4], 0, q[5]);
            vertex(p, vc, q[0], bottom, q[1], u0, v1, c, L, q[4], 0, q[5]);
            vertex(p, vc, q[2], bottom, q[3], u1, v1, c, L, q[4], 0, q[5]);
            vertex(p, vc, q[2], top, q[3], u1, v0, c, L, q[4], 0, q[5]);
        }
    }

    @Override public boolean shouldRenderOffScreen(ForgeBlock.Entity be) { return true; }
    @Override public int getViewDistance() { return 96; }

    @Override
    public AABB getRenderBoundingBox(ForgeBlock.Entity be) { return new AABB(be.getBlockPos()).inflate(3); }
}
