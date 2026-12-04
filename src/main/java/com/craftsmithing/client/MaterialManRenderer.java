package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.MaterialMan;
import com.craftsmithing.part.PartMaterial;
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
 * Draws Material Man from blockbench/material_man.bbmodel with its animations (idle, walking, attacking, sitting,
 * death). His head shows the mind's material, his body the foundation's, and his arms and legs the limbs'.
 */
public class MaterialManRenderer extends EntityRenderer<MaterialMan> {
    public MaterialManRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.4f; }

    public static ResourceLocation texture(PartMaterial m) { return Craftsmithing.id("textures/entity/material_man_" + m.id + ".png"); }
    public static ResourceLocation happy(PartMaterial m) { return Craftsmithing.id("textures/entity/material_man_" + m.id + "_happy.png"); }
    /** Treat Time animations, by BoundingStationBlock.Entity phase */
    static final String[] BOND = {null, "wanting_food", "eating_food", "happy", "wrong"};

    @Override
    public ResourceLocation getTextureLocation(MaterialMan e) { return texture(e.foundation()); }

    @Override
    public void render(MaterialMan e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        // he was modelled facing south (+z), the way a mob faces at 0 rotation, so only the body's turn is applied
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = MaterialManRig.RIG;
        float age = (e.tickCount + pt) / 20f;
        Rig.Anim anim; float t;
        if (e.deathTime > 0) { anim = rig.anims.get("death_animation"); t = (e.deathTime + pt) / 20f; }
        else if (e.bond() > 0 && e.bond() < BOND.length) { anim = rig.anims.get(BOND[e.bond()]); t = (e.bondTicks + pt) / 20f; }
        else if (e.attackAnim > 0) { anim = rig.anims.get("attacking"); t = (20 - e.attackAnim + pt) / 20f; }
        else if (e.isInSittingPose()) { anim = rig.anims.get("sitting"); t = age; }
        else if (e.walkAnimation.speed(pt) > 0.05f) { anim = rig.anims.get("walking"); t = age; }
        else { anim = rig.anims.get("idle"); t = age; }
        PartMaterial[] mats = {e.mind(), e.foundation(), e.limbs()};
        boolean glad = e.bond() == 2 || e.bond() == 3;
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(glad ? happy(mats[p]) : texture(mats[p]))), 3, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
