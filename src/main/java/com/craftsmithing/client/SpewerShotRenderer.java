package com.craftsmithing.client;

import com.craftsmithing.entity.SpewerShot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A splash from a spewer: your liquid model, tumbling as it flies; blue for water, glowing orange for lava. */
public class SpewerShotRenderer extends EntityRenderer<SpewerShot> {
    private static final int WATER = 0x4F86F0, LAVA = 0xFF8A2A;

    public SpewerShotRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0; }

    @Override public ResourceLocation getTextureLocation(SpewerShot e) { return TextureAtlas.LOCATION_BLOCKS; }

    @Override
    public void render(SpewerShot e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float age = e.tickCount + pt;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot())));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pt, e.xRotO, e.getXRot())));
        ps.mulPose(Axis.ZP.rotationDegrees(age * 36)); // the spin from your animation (a full turn a second... made a bit livelier)
        ps.mulPose(Axis.XP.rotationDegrees(age * 36));
        float grow = Math.min(1f, 0.5f + age * 0.15f); // leaves the nozzle small and spreads out
        ps.scale(0.6f * grow, 0.6f * grow, 0.6f * grow);
        ps.translate(-0.5, -9.0 / 16, -0.5);
        PartsItemRenderer.draw(PartsItemRenderer.shotModel(), ps, buf.getBuffer(Sheets.translucentItemSheet()), e.lava() ? 0xF000F0 : light,
                OverlayTexture.NO_OVERLAY, e.lava() ? LAVA : WATER);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
