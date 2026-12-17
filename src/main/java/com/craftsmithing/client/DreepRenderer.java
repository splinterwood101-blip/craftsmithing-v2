package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.Dreep;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/** Draws the Dreep from blockbench/dreep.bbmodel in its colour: walking, biting and shaking off its wool. Babies are half size. */
public class DreepRenderer extends EntityRenderer<Dreep> {
    static final ResourceLocation[] TEXTURES = new ResourceLocation[DyeColor.values().length];
    static { for (DyeColor c : DyeColor.values()) TEXTURES[c.getId()] = Craftsmithing.id("textures/entity/dreep_" + c.getName() + ".png"); }

    public DreepRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.5f; }

    @Override public ResourceLocation getTextureLocation(Dreep e) { return TEXTURES[e.colour().getId()]; }

    @Override
    public void render(Dreep e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        if (e.deathTime > 0) { // tips over like other animals
            float k = Math.min(1f, Mth.sqrt((e.deathTime + pt - 1) / 20f * 1.6f));
            ps.mulPose(Axis.ZP.rotationDegrees(k * 90));
        }
        if (e.isBaby()) ps.scale(0.5f, 0.5f, 0.5f);
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = DreepRig.RIG;
        float age = (e.tickCount + pt) / 20f;
        Rig.Anim anim = null; float t = age;
        if (e.biteAnim > 0) { anim = rig.anims.get("bight"); t = (Dreep.BITE_TICKS - e.biteAnim + pt) / 20f; }
        else if (e.shakeAnim > 0) anim = rig.anims.get("shack_off_dreep_wool");
        else if (e.walkAnimation.speed(pt) > 0.05f) anim = rig.anims.get("walking");
        ResourceLocation tex = getTextureLocation(e);
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(tex)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
