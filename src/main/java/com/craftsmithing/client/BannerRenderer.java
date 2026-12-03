package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.ClassBannerBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

import java.util.Map;

/** Draws the class banners, their cloth swaying ("idle"). Modelled facing north; wall banners are pushed back against the wall. */
public class BannerRenderer implements BlockEntityRenderer<ClassBannerBlock.Entity> {
    private static final Map<String, Rig> RIGS = Map.ofEntries(
            Map.entry("warrior_banner", WarriorBannerRig.RIG), Map.entry("warrior_wall_banner", WarriorWallBannerRig.RIG),
            Map.entry("ranger_banner", RangerBannerRig.RIG), Map.entry("ranger_wall_banner", RangerWallBannerRig.RIG),
            Map.entry("psyco_banner", PsycoBannerRig.RIG), Map.entry("psyco_wall_banner", PsycoWallBannerRig.RIG),
            Map.entry("summoner_banner", SummonerBannerRig.RIG), Map.entry("summoner_wall_banner", SummonerWallBannerRig.RIG),
            Map.entry("builder_banner", BuilderBannerRig.RIG), Map.entry("builder_wall_banner", BuilderWallBannerRig.RIG),
            Map.entry("scavenger_banner", ScavengerBannerRig.RIG), Map.entry("scavenger_wall_banner", ScavengerWallBannerRig.RIG));

    public BannerRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(ClassBannerBlock.Entity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof ClassBannerBlock b)) return;
        Rig rig = RIGS.get(b.modelName());
        if (rig == null) return;
        float t = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() + pt + (be.getBlockPos().asLong() & 15)) / 20f;
        Rig.Anim a = rig.anims.get("idle");
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        if (b.wall) ps.translate(0, 0, 6); // back against the wall
        var tex = Craftsmithing.id("textures/block/" + b.modelName() + ".png");
        rig.render(ps, p -> buf.getBuffer(RenderType.entityCutoutNoCull(tex)), 1, light, overlay, a, a == null ? 0 : t % a.length());
        ps.popPose();
    }
}
