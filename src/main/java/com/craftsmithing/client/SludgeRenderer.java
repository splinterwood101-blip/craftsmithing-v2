package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.Sludge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the Sludge from blockbench/sludge.bbmodel: idle, moving and eating, with the hungry texture when it's hungry. */
public class SludgeRenderer extends EntityRenderer<Sludge> {
    static final ResourceLocation TEXTURE = Craftsmithing.id("textures/entity/sludge.png");
    static final ResourceLocation HUNGRY = Craftsmithing.id("textures/entity/sludge_hungry.png");

    public SludgeRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.5f; }

    @Override public ResourceLocation getTextureLocation(Sludge e) { return e.hungry() ? HUNGRY : TEXTURE; }

    @Override
    public void render(Sludge e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        if (e.deathTime > 0) { // melts into a puddle
            float k = Math.min(1f, (e.deathTime + pt) / 20f);
            ps.scale(1 + 0.3f * k, 1 - 0.85f * k, 1 + 0.3f * k);
        }
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = SludgeRig.RIG;
        float age = (e.tickCount + pt) / 20f;
        Rig.Anim anim; float t = age;
        if (e.eatAnim > 0) { anim = rig.anims.get("eating"); t = (Sludge.EAT_TICKS - e.eatAnim + pt) / 20f; }
        else if (e.walkAnimation.speed(pt) > 0.05f) anim = rig.anims.get("moving");
        else anim = rig.anims.get("idle");
        ResourceLocation tex = getTextureLocation(e);
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(tex)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
