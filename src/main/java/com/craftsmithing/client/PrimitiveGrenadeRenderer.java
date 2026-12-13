package com.craftsmithing.client;

import com.craftsmithing.entity.PrimitiveGrenade;
import com.craftsmithing.part.SwordParts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** A thrown grenade: its base plus the cap left after the lever pops off, tumbling while it flies. */
public class PrimitiveGrenadeRenderer extends EntityRenderer<PrimitiveGrenade> {
    public PrimitiveGrenadeRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.15f; }

    @Override public ResourceLocation getTextureLocation(PrimitiveGrenade e) { return TextureAtlas.LOCATION_BLOCKS; }

    @Override
    public void render(PrimitiveGrenade e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        SwordParts p = e.parts();
        ps.pushPose();
        ps.translate(0, 0.2, 0);
        if (!e.resting()) { ps.mulPose(Axis.YP.rotationDegrees(-yaw)); ps.mulPose(Axis.XP.rotationDegrees((e.tickCount + pt) * 35)); }
        ps.scale(0.5f, 0.5f, 0.5f);
        ps.translate(-0.5, -9.5 / 16, -0.5);
        VertexConsumer vc = buf.getBuffer(Sheets.cutoutBlockSheet());
        PartsItemRenderer.draw(PartsItemRenderer.model("grenade_base", p.bladeMat()), ps, vc, light, OverlayTexture.NO_OVERLAY, 0xFFFFFF);
        PartsItemRenderer.draw(PartsItemRenderer.model("grenade_cap", p.hiltMat()), ps, vc, light, OverlayTexture.NO_OVERLAY, 0xFFFFFF);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
