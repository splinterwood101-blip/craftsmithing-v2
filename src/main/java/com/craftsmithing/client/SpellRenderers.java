package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.SpellStationBlock;
import com.craftsmithing.entity.SpellBlast;
import com.craftsmithing.entity.SpellBolt;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** Draws the spells in flight (bolt.bbmodel, blast_wave.bbmodel) and the animated spell station. */
public final class SpellRenderers {
    private SpellRenderers() {}

    static ResourceLocation tex(String what, String concept) { return Craftsmithing.id("textures/entity/spell_" + what + "_" + concept + ".png"); }

    /** the bolt: spins (its "bolt" animation, looped) while it flies, glowing */
    public static class Bolt extends EntityRenderer<SpellBolt> {
        public Bolt(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override public ResourceLocation getTextureLocation(SpellBolt e) { return tex("bolt", e.concept()); }

        @Override
        public void render(SpellBolt e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            Rig rig = SpellBoltRig.RIG;
            Rig.Anim a = rig.anims.get("bolt");
            ps.pushPose();
            ps.translate(0, 0.15, 0);
            ps.mulPose(Axis.YP.rotationDegrees(180 + e.getYRot())); // modelled facing north
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            ps.translate(0, -8, -1); // it was modelled 8 pixels up: bring it to the middle
            float t = (e.tickCount + pt) / 20f;
            rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e))), 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, a, a == null ? 0 : t % a.length());
            ps.popPose();
            super.render(e, yaw, pt, ps, buf, light);
        }
    }

    /** the blast: the wave grows out in front of the caster over its "wave_expand" animation */
    public static class Blast extends EntityRenderer<SpellBlast> {
        public Blast(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override public ResourceLocation getTextureLocation(SpellBlast e) { return tex("blast", e.concept()); }

        @Override
        public void render(SpellBlast e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
            Rig rig = SpellBlastRig.RIG;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot())); // modelled facing north
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            ps.translate(0, -4, 0);
            rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e))), 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    rig.anims.get("wave_expand"), (e.tickCount + pt) / 20f);
            ps.popPose();
        }
    }

    /** the spell station: the book bobs ("idel"); when a player comes within 3 blocks it opens and stays open */
    public static class Station implements BlockEntityRenderer<SpellStationBlock.Entity> {
        private static final ResourceLocation TEX = Craftsmithing.id("textures/block/spell_station.png");

        public Station(BlockEntityRendererProvider.Context ctx) {}

        @Override
        public void render(SpellStationBlock.Entity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            Rig rig = SpellStationRig.RIG;
            long now = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
            Player near = be.getLevel() == null ? null : be.getLevel().getNearestPlayer(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 0.5, be.getBlockPos().getZ() + 0.5, 3, false);
            if (near == null) be.openedAt = -1;
            else if (be.openedAt < 0) be.openedAt = now;
            Rig.Anim anim; float t;
            if (be.openedAt >= 0) { anim = rig.anims.get("open_when_player_is_close"); t = (now - be.openedAt + pt) / 20f; }
            else { anim = rig.anims.get("idel"); t = (now + pt) / 20f; }
            ps.pushPose();
            ps.translate(0.5, 0, 0.5);
            if (be.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING))
                ps.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), 1, light, overlay, anim, t);
            ps.popPose();
        }
    }
}
