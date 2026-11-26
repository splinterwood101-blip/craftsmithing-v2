package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.item.CraftedSwordItem;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SwordParts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a finished sword from its three part models (models/item/part/sword_<part>_<material>.json). The parts were all
 * modelled in one Blockbench file, so they already sit in the right place relative to each other.
 */
public class CraftedSwordRenderer extends BlockEntityWithoutLevelRenderer {
    public CraftedSwordRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    public static ModelResourceLocation model(String part, PartMaterial m) {
        return ModelResourceLocation.standalone(Craftsmithing.id("item/part/" + part + "_" + m.id));
    }

    /** every part model a sword can use; loaded alongside the normal models */
    public static List<ModelResourceLocation> allModels() {
        List<ModelResourceLocation> out = new ArrayList<>();
        for (PartMaterial m : PartMaterial.values()) for (String p : new String[]{"sword_blade", "sword_hilt", "sword_grip"}) out.add(model(p, m));
        return out;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        SwordParts p = CraftedSwordItem.parts(stack);
        VertexConsumer vc = ItemRenderer.getFoilBufferDirect(buf, Sheets.cutoutBlockSheet(), true, stack.hasFoil());
        draw(model("sword_grip", p.gripMat()), ps, vc, light, overlay);
        draw(model("sword_hilt", p.hiltMat()), ps, vc, light, overlay);
        draw(model("sword_blade", p.bladeMat()), ps, vc, light, overlay);
    }

    private static void draw(ModelResourceLocation id, PoseStack ps, VertexConsumer vc, int light, int overlay) {
        BakedModel m = Minecraft.getInstance().getModelManager().getModel(id);
        RandomSource r = RandomSource.create(42L);
        PoseStack.Pose pose = ps.last();
        for (Direction d : Direction.values()) for (BakedQuad q : m.getQuads(null, d, r)) vc.putBulkData(pose, q, 1f, 1f, 1f, 1f, light, overlay);
        for (BakedQuad q : m.getQuads(null, null, r)) vc.putBulkData(pose, q, 1f, 1f, 1f, 1f, light, overlay);
    }
}
