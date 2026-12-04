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
    public static ResourceLocation happy(PartMaterial m) { return Craftsmithing.id("textures/entity/lesser_golem_" + m.id + "_happy.png"); }
    /** Treat Time animations, by BoundingStationBlock.Entity phase */
    static final String[] BOND = {null, "wanting_item", "eating", "happy", "wrong"};

    @Override
    public ResourceLocation getTextureLocation(LesserGolem e) { return texture(e.torso()); }

    @Override
    public void render(LesserGolem e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        // modelled facing north (-z; its eyes and core are on that side), so it's turned round to face the way it walks
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        // powered down it sits with its legs out: lowered so it sits on the workshop instead of hovering
        if (!e.powered() && e.deathTime == 0) ps.translate(0, -9 / 16f, 0);
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = LesserGolemRig.RIG;
        float age = (e.tickCount + pt) / 20f;
        Rig.Anim anim; float t = age;
        if (e.deathTime > 0) { anim = rig.anims.get("death"); t = (e.deathTime + pt) / 20f; }
        else if (!e.powered()) anim = rig.anims.get("powerd_down/on the station");
        else if (e.bond() > 0 && e.bond() < BOND.length) { anim = rig.anims.get(BOND[e.bond()]); t = (e.bondTicks + pt) / 20f; }
        else if (e.attackAnim > 0) { anim = rig.anims.get(ATTACKS[e.attackKind]); t = (LesserGolem.ATTACK_TICKS[e.attackKind] - e.attackAnim + pt) / 20f; }
        else if (e.isInSittingPose()) anim = rig.anims.get("sitting");
        else if (e.walkAnimation.speed(pt) > 0.05f) anim = rig.anims.get("walking");
        else anim = rig.anims.get(e.guarding() ? "idle" : "idle_2");
        PartMaterial core = e.core();
        PartMaterial[] mats = {e.lower(), e.torso(), e.arms(), e.legs(), core == null ? PartMaterial.WOOD : core};
        // part 4 is the core: left out while there isn't one
        boolean glad = e.bond() == 2 || e.bond() == 3;
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(glad ? happy(mats[p]) : texture(mats[p]))), core == null ? 4 : 5, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
