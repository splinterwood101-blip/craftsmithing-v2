package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.TerraTortoise;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the Terra Tortoise from blockbench/terra_tortoise.bbmodel: walking, eating, happy, shedding, and hiding (scared face). */
public class TerraTortoiseRenderer extends EntityRenderer<TerraTortoise> {
    static final ResourceLocation TEXTURE = Craftsmithing.id("textures/entity/terra_tortoise.png");
    static final ResourceLocation SCARED = Craftsmithing.id("textures/entity/terra_tortoise_scared.png");

    public TerraTortoiseRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.6f; }

    @Override public ResourceLocation getTextureLocation(TerraTortoise e) { return e.hiding() ? SCARED : TEXTURE; }

    @Override
    public void render(TerraTortoise e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        if (e.deathTime > 0) { // rolls onto its back
            float k = Math.min(1f, (e.deathTime + pt) / 15f);
            ps.translate(0, k * 0.7, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(k * 180));
        }
        if (e.isBaby()) ps.scale(0.5f, 0.5f, 0.5f);
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = TerraTortoiseRig.RIG;
        float age = (e.tickCount + pt) / 20f;
        Rig.Anim anim = null; float t = age;
        if (e.hiding()) { anim = rig.anims.get("shell"); t = (e.hiddenFor + pt) / 20f + 0.2f; } // starts just as the legs begin to tuck in
        else if (e.shakeAnim > 0) anim = rig.anims.get("shaking_off_loose_shell_pice");
        else if (e.happyAnim > 0) anim = rig.anims.get("happy getting pet, ");
        else if (e.eatAnim > 0) anim = rig.anims.get("eating_fruit");
        else if (e.walkAnimation.speed(pt) > 0.03f) anim = rig.anims.get("walking");
        ResourceLocation tex = getTextureLocation(e);
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(tex)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
