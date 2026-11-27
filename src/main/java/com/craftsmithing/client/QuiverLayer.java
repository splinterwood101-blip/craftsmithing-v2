package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.compat.Quivers;
import com.craftsmithing.item.QuiverItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the quiver slung across the player's back (from blockbench/quiver_worn_full.bbmodel, see QuiverMesh),
 * with arrows sticking out of it when it has any in it. It follows the body when the player sneaks or turns.
 */
public class QuiverLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation BODY = Craftsmithing.id("textures/entity/quiver_worn.png");
    private static final ResourceLocation ARROWS = Craftsmithing.id("textures/entity/quiver_worn_arrows.png");

    public QuiverLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        ItemStack q = Quivers.worn(player);
        if (q.isEmpty()) return;
        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) ps.translate(0, 0, 1 / 16f); // sit on top of a chestplate
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        mesh(ps, buf.getBuffer(RenderType.entityCutoutNoCull(BODY)), QuiverMesh.BODY, light);
        if (QuiverItem.arrowCount(q) > 0) mesh(ps, buf.getBuffer(RenderType.entityCutoutNoCull(ARROWS)), QuiverMesh.ARROWS, light);
        ps.popPose();
    }

    /** data: x, y, z, u, v, nx, ny, nz for each corner, four corners per face */
    private static void mesh(PoseStack ps, VertexConsumer vc, float[] data, int light) {
        PoseStack.Pose pose = ps.last();
        for (int i = 0; i < data.length; i += 8)
            vc.addVertex(pose, data[i], data[i + 1], data[i + 2]).setColor(-1).setUv(data[i + 3], data[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, data[i + 5], data[i + 6], data[i + 7]);
    }
}
