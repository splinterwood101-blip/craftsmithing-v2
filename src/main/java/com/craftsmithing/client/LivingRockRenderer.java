package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.LivingRock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the Living Rock from blockbench/living_rock.bbmodel with its walking, attack and death animations. */
public class LivingRockRenderer extends EntityRenderer<LivingRock> {
    static final ResourceLocation TEXTURE = Craftsmithing.id("textures/entity/living_rock.png");

    public LivingRockRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.45f; }

    @Override public ResourceLocation getTextureLocation(LivingRock e) { return TEXTURE; }

    @Override
    public void render(LivingRock e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        // modelled facing north (its eye is on that side): turned round to face the way it walks
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = LivingRockRig.RIG;
        Rig.Anim anim = null; float t = (e.tickCount + pt) / 20f;
        if (e.deathTime > 0) { anim = rig.anims.get("death"); t = (e.deathTime + pt) / 20f; }
        else if (e.attackAnim > 0) { anim = rig.anims.get("attack"); t = (LivingRock.ATTACK_TICKS - e.attackAnim + pt) / 20f; }
        else if (e.walkAnimation.speed(pt) > 0.05f) anim = rig.anims.get("walking");
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
