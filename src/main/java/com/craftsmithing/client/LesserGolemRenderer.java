package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.LesserGolem;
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
 * Draws the lesser golem from blockbench/lesser_golem.bbmodel. Lower body, torso (with the head), arms, legs and the
 * core each show their own material; with no core the chest slot is empty and it hangs in its powered-down pose.
 * Party golems idle with idle_2, guards with idle, so you can tell them apart.
 */
public class LesserGolemRenderer extends EntityRenderer<LesserGolem> {
    private static final String[] ATTACKS = {"attacking", "attacking_2", "attack_3"};

    public LesserGolemRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.5f; }

    public static ResourceLocation texture(PartMaterial m) { return Craftsmithing.id("textures/entity/lesser_golem_" + m.id + ".png"); }

    @Override
    public ResourceLocation getTextureLocation(LesserGolem e) { return texture(e.torso()); }

    @Override
    public void render(LesserGolem e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot))); // modelled facing south (+z)
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = LesserGolemRig.RIG;
        float age = (e.tickCount + pt) / 20f;
        Rig.Anim anim; float t = age;
        if (e.deathTime > 0) { anim = rig.anims.get("death"); t = (e.deathTime + pt) / 20f; }
        else if (!e.powered()) anim = rig.anims.get("powerd_down/on the station");
        else if (e.attackAnim > 0) { anim = rig.anims.get(ATTACKS[e.attackKind]); t = (LesserGolem.ATTACK_TICKS[e.attackKind] - e.attackAnim + pt) / 20f; }
        else if (e.isInSittingPose()) anim = rig.anims.get("resting");
        else if (e.walkAnimation.speed(pt) > 0.05f) anim = rig.anims.get("walking");
        else anim = rig.anims.get(e.guarding() ? "idle" : "idle_2");
        PartMaterial core = e.core();
        PartMaterial[] mats = {e.lower(), e.torso(), e.arms(), e.legs(), core == null ? PartMaterial.WOOD : core};
        // part 4 is the core: left out while there isn't one
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(texture(mats[p]))), core == null ? 4 : 5, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
