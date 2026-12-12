package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.LesserCactoid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the Lesser Cactoid from blockbench/lesser_cactoid.bbmodel. It sways all the time ("idel"); while it bites and
 * dies its face is swapped frame by frame for the attack and death textures (20 frames a second).
 */
public class LesserCactoidRenderer extends EntityRenderer<LesserCactoid> {
    static final ResourceLocation TEXTURE = Craftsmithing.id("textures/entity/lesser_cactoid.png");
    static final int ATTACK_FRAMES = 16, DEATH_FRAMES = 20;
    static final ResourceLocation[] ATTACK = frames("attack", ATTACK_FRAMES), DEATH = frames("death", DEATH_FRAMES);

    static ResourceLocation[] frames(String what, int n) {
        ResourceLocation[] out = new ResourceLocation[n];
        for (int i = 0; i < n; i++) out[i] = Craftsmithing.id("textures/entity/lesser_cactoid_" + what + "_" + i + ".png");
        return out;
    }

    public LesserCactoidRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.35f; }

    @Override public ResourceLocation getTextureLocation(LesserCactoid e) { return TEXTURE; }

    @Override
    public void render(LesserCactoid e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = LesserCactoidRig.RIG;
        Rig.Anim anim = rig.anims.get("idel");
        float t = (e.tickCount + pt) / 20f;
        ResourceLocation tex = TEXTURE;
        if (e.deathTime > 0) {
            anim = rig.anims.get("death"); t = (e.deathTime + pt) / 20f;
            tex = DEATH[Mth.clamp(e.deathTime, 0, DEATH_FRAMES - 1)];
        } else if (e.attackAnim > 0) {
            int ticks = LesserCactoid.ATTACK_TICKS - e.attackAnim;
            anim = rig.anims.get("attack"); t = (ticks + pt) / 20f;
            tex = ATTACK[Mth.clamp(ticks, 0, ATTACK_FRAMES - 1)];
        }
        ResourceLocation use = tex;
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(use)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
