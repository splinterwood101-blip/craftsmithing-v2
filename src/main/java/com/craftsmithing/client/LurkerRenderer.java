package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.Lurker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the Lurker from blockbench/lurker.bbmodel: idle, walking, the "spoting" hop and the head-down "charging" run. */
public class LurkerRenderer extends EntityRenderer<Lurker> {
    static final ResourceLocation TEXTURE = Craftsmithing.id("textures/entity/lurker.png");

    public LurkerRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.5f; }

    @Override public ResourceLocation getTextureLocation(Lurker e) { return TEXTURE; }

    @Override
    public void render(Lurker e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        // modelled facing north (its face is on that side)
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        if (e.deathTime > 0) ps.mulPose(Axis.ZP.rotationDegrees(Math.min(1, (e.deathTime + pt - 1) / 20f * 1.6f) * 90)); // topples like vanilla mobs
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = LurkerRig.RIG;
        int s = e.lastState < 0 ? e.state() : e.lastState;
        float age = (e.tickCount + pt) / 20f, since = (e.tickCount - e.stateTick + pt) / 20f;
        Rig.Anim anim; float t = age;
        if (s == Lurker.SPOT) { anim = rig.anims.get("spoting"); t = since; }
        else if (s == Lurker.CHARGE) anim = rig.anims.get("charging");
        else if (e.walkAnimation.speed(pt) > 0.05f) anim = rig.anims.get("walking");
        else anim = rig.anims.get("idle");
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
