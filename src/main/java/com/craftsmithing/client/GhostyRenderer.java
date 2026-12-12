package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.entity.Ghosty;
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
 * Draws the Ghosty from blockbench/ghosty.bbmodel, a little see-through. Bobs when still, leans when moving; while
 * giggling and diving it plays the tilts of its "attack" animation (the climb itself is real movement, so the
 * animation's 27-pixel lift is taken back out); dizzy spins with its X-eyed face; fades away as it dies.
 */
public class GhostyRenderer extends EntityRenderer<Ghosty> {
    static final ResourceLocation TEXTURE = Craftsmithing.id("textures/entity/ghosty.png");
    static final ResourceLocation DIZZY = Craftsmithing.id("textures/entity/ghosty_dizzy.png");
    static final float LIFT = 27, ALPHA = 190;

    public GhostyRenderer(EntityRendererProvider.Context ctx) { super(ctx); shadowRadius = 0.3f; }

    @Override public ResourceLocation getTextureLocation(Ghosty e) { return TEXTURE; }

    @Override
    public void render(Ghosty e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ps.pushPose();
        // modelled facing south (its face is on that side)
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        Rig rig = GhostyRig.RIG;
        float since = (e.tickCount - e.stateTick + pt) / 20f;
        ResourceLocation tex = TEXTURE;
        Rig.Anim anim; float t;
        int s = e.lastState < 0 ? e.state() : e.lastState;
        if (e.deathTime > 0) { anim = rig.anims.get("idle"); t = (e.tickCount + pt) / 20f; }
        else if (s == Ghosty.STUNNED) { anim = rig.anims.get("dizzy"); t = since; tex = DIZZY; }
        else if (s == Ghosty.GIGGLE) {
            anim = rig.anims.get("attack"); t = 0.75f + Math.min(since / (Ghosty.GIGGLE_TICKS / 20f), 1) * 0.75f;
            ps.translate(0, -LIFT, 0);
        } else if (s == Ghosty.DIVE) { anim = rig.anims.get("attack"); t = 1.75f; ps.translate(0, -LIFT, 0); }
        else if (s == Ghosty.RISE || s == Ghosty.RETREAT || e.getDeltaMovement().lengthSqr() > 0.004) { anim = rig.anims.get("moving"); t = (e.tickCount + pt) / 20f; }
        else { anim = rig.anims.get("idle"); t = (e.tickCount + pt) / 20f; }
        float fade = e.deathTime > 0 ? Math.max(0, 1 - (e.deathTime + pt) / 20f) : 1;
        int colour = ((int) (ALPHA * fade) << 24) | 0xFFFFFF;
        ResourceLocation use = tex;
        rig.render(ps, p -> buf.getBuffer(RenderType.entityTranslucent(use)), 1, light, LivingEntityRenderer.getOverlayCoords(e, 0), anim, t, colour);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }
}
