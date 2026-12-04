package com.craftsmithing.client;

import com.craftsmithing.station.StationPlan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

/**
 * The station blueprints' outline: see-through blocks wherever a block is still missing, and a red box round any block
 * that's in the way. It goes when the station is built, after five minutes, or when the player crouch-uses the blueprints.
 */
public final class StationGhost {
    /** the station picked in the blueprints' menu */
    public static StationPlan chosen = StationPlan.FORGE;
    private static StationPlan plan;
    private static BlockPos at;
    private static Direction facing;
    private static long until;
    private static boolean toldReady;

    public static void show(BlockPos pos, Direction dir) {
        plan = chosen; at = pos; facing = dir; toldReady = false;
        Level l = Minecraft.getInstance().level;
        until = (l == null ? 0 : l.getGameTime()) + 20 * 60 * 5;
        if (Minecraft.getInstance().player != null)
            Minecraft.getInstance().player.displayClientMessage(Component.translatable("message.craftsmithing.station.outline",
                    Component.translatable("station.craftsmithing." + plan.id)), true);
    }

    public static void hide() { at = null; }

    public static void openPicker() { Minecraft.getInstance().setScreen(new StationPickScreen()); }

    static void render(RenderLevelStageEvent e) {
        if (at == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || mc.player == null || level.getGameTime() > until || mc.player.blockPosition().distSqr(at) > 64 * 64
                || plan.built(level, at)) { at = null; return; }
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource bs = mc.renderBuffers().bufferSource();
        VertexConsumer see = new Faded(bs.getBuffer(Sheets.translucentItemSheet()), 110);
        MultiBufferSource ghost = t -> see;
        List<StationPlan.Spot> spots = plan.spots(level, at, facing);
        int missing = 0;
        for (StationPlan.Spot s : spots) {
            if (s.ok()) continue;
            missing++;
            BlockState now = level.getBlockState(s.pos());
            if (!(now.isAir() || now.canBeReplaced())) continue;
            ps.pushPose();
            ps.translate(s.pos().getX() - cam.x + 0.1, s.pos().getY() - cam.y + 0.1, s.pos().getZ() - cam.z + 0.1);
            ps.scale(0.8f, 0.8f, 0.8f);
            mc.getBlockRenderer().renderSingleBlock(s.shown(), ps, ghost, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
        bs.endBatch(Sheets.translucentItemSheet());
        VertexConsumer lines = bs.getBuffer(RenderType.lines());
        for (StationPlan.Spot s : spots) {
            BlockState now = level.getBlockState(s.pos());
            if (s.ok() || now.isAir() || now.canBeReplaced()) continue;
            ps.pushPose();
            ps.translate(-cam.x, -cam.y, -cam.z);
            LevelRenderer.renderLineBox(ps, lines, new AABB(s.pos()).deflate(0.002), 1f, 0.25f, 0.25f, 1f);
            ps.popPose();
        }
        bs.endBatch(RenderType.lines());
        if (missing == 0 && !toldReady) {
            toldReady = true;
            mc.player.displayClientMessage(Component.translatable("message.craftsmithing.station.ready",
                    Component.translatable("block.minecraft." + plan.keyBlock())), true);
        } else if (missing > 0) toldReady = false;
    }

    /** passes everything through, but see-through */
    private record Faded(VertexConsumer to, int alpha) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { to.setColor(r, g, b, alpha); return this; }
        @Override public VertexConsumer setUv(float u, float v) { to.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { to.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { to.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(x, y, z); return this; }
    }

    private StationGhost() {}
}
