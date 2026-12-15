package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.item.CraftedBowItem;
import com.craftsmithing.item.CraftedPickaxeItem;
import com.craftsmithing.item.CraftedSwordItem;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.StringMaterial;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a finished sword, pickaxe or bow from its part models (models/item/part/...). Each tool's parts were modelled
 * together in one Blockbench file, so they already sit in the right place relative to each other.
 * A bow also has four looks (resting, then three pull stages) for its limbs and string, plus an arrow on the string
 * while it's drawn; the grip never moves.
 */
public class PartsItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final String[] SWORD = {"sword_blade", "sword_hilt", "sword_grip"}, PICKAXE = {"pickaxe_head", "tool_binding", "tool_rod"},
            HAMMER = {"hammer_head", "hammer_binding", "hammer_rod"};
    public static final int STAGES = 4;

    public PartsItemRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    public static ModelResourceLocation model(String part, PartMaterial m) {
        return ModelResourceLocation.standalone(Craftsmithing.id("item/part/" + part + "_" + m.id));
    }

    private static ModelResourceLocation id(String path) { return ModelResourceLocation.standalone(Craftsmithing.id("item/part/" + path)); }

    /** every part model the finished tools can use; loaded alongside the normal models */
    public static List<ModelResourceLocation> allModels() {
        List<ModelResourceLocation> out = new ArrayList<>();
        for (PartMaterial m : PartMaterial.values()) {
            for (String[] set : new String[][]{SWORD, HAMMER}) for (String p : set) out.add(model(p, m));
            for (com.craftsmithing.item.ToolKind k : com.craftsmithing.item.ToolKind.values()) for (String p : k.models()) out.add(model(p, m));
            out.add(id("bow_rod_" + m.id));
            for (String g : new String[]{"grenade_base", "grenade_trigger", "grenade_cap", "cane_grip", "cane_upper", "cane_rod", "spewer_fan", "spewer_body", "spewer_tank"}) out.add(model(g, m));
            for (int st = 0; st < STAGES; st++) out.add(id("bow_limbs_" + m.id + "_" + st));
        }
        out.add(id("spewer_shot"));
        for (int st = 0; st < STAGES; st++) out.add(id("bow_string_" + st));
        for (int st = 1; st < STAGES; st++) out.add(id("bow_arrow_" + st));
        return out;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        VertexConsumer vc = ItemRenderer.getFoilBufferDirect(buf, Sheets.cutoutBlockSheet(), true, stack.hasFoil());
        if (stack.getItem() instanceof com.craftsmithing.item.SummonStaffItem) { staff(stack, ps, buf, light); return; }
        if (stack.getItem() instanceof com.craftsmithing.item.GloveItem) { glove(stack, ps, buf, light); return; }
        if (stack.getItem() instanceof com.craftsmithing.item.SpewerItem) {
            SwordParts c = com.craftsmithing.item.SpewerItem.parts(stack);
            draw(model("spewer_fan", c.bladeMat()), ps, vc, light, overlay, 0xFFFFFF);
            draw(model("spewer_body", c.hiltMat()), ps, vc, light, overlay, 0xFFFFFF);
            draw(model("spewer_tank", c.gripMat()), ps, vc, light, overlay, 0xFFFFFF);
            return;
        }
        if (stack.getItem() instanceof com.craftsmithing.item.CaneItem) {
            SwordParts c = com.craftsmithing.item.CaneItem.parts(stack);
            draw(model("cane_grip", c.bladeMat()), ps, vc, light, overlay, 0xFFFFFF);
            draw(model("cane_upper", c.hiltMat()), ps, vc, light, overlay, 0xFFFFFF);
            draw(model("cane_rod", c.gripMat()), ps, vc, light, overlay, 0xFFFFFF);
            return;
        }
        if (stack.getItem() instanceof com.craftsmithing.item.PrimitiveGrenadeItem) {
            SwordParts g = com.craftsmithing.item.PrimitiveGrenadeItem.parts(stack);
            draw(model("grenade_base", g.bladeMat()), ps, vc, light, overlay, 0xFFFFFF);
            draw(model("grenade_trigger", g.hiltMat()), ps, vc, light, overlay, 0xFFFFFF);
            return;
        }
        if (stack.getItem() instanceof CraftedBowItem) {
            SwordParts p = CraftedBowItem.parts(stack);
            int st = stage(stack, p.bowStats().drawTicks());
            int c = StringMaterial.colour(p.hilt());
            draw(id("bow_rod_" + p.gripMat().id), ps, vc, light, overlay, 0xFFFFFF);
            draw(id("bow_limbs_" + p.bladeMat().id + "_" + st), ps, vc, light, overlay, 0xFFFFFF);
            draw(id("bow_string_" + st), ps, vc, light, overlay, c);
            if (st > 0) draw(id("bow_arrow_" + st), ps, vc, light, overlay, 0xFFFFFF); // the arrow on the string while drawing
            return;
        }
        boolean pick = stack.getItem() instanceof CraftedPickaxeItem, hammer = stack.getItem() instanceof com.craftsmithing.item.RepairHammerItem;
        SwordParts p = hammer ? com.craftsmithing.item.RepairHammerItem.parts(stack) : pick ? CraftedPickaxeItem.parts(stack) : CraftedSwordItem.parts(stack);
        String[] names = hammer ? HAMMER : pick ? ((CraftedPickaxeItem) stack.getItem()).kind.models() : SWORD;
        draw(model(names[2], p.gripMat()), ps, vc, light, overlay, 0xFFFFFF);
        draw(model(names[1], p.hiltMat()), ps, vc, light, overlay, 0xFFFFFF);
        draw(model(names[0], p.bladeMat()), ps, vc, light, overlay, 0xFFFFFF);
    }

    /**
     * The summon staff is a Blockbench animated model (SummonStaffRig): holder, focus and grip each in their own
     * material. While you hold right-click it plays "start up" once, then the loop, the way it was animated.
     */
    private static void staff(ItemStack stack, PoseStack ps, MultiBufferSource buf, int light) {
        SwordParts p = com.craftsmithing.item.SummonStaffItem.parts(stack);
        Rig rig = SummonStaffRig.RIG;
        Rig.Anim anim = null;
        float t = 0;
        Player user = user(stack);
        if (user != null) {
            t = (stack.getUseDuration(user) - user.getUseItemRemainingTicks() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) / 20f;
            Rig.Anim start = rig.anims.get("summoning_minion start up"), loop = rig.anims.get("summoning_loop_for_more_or_grater");
            if (start != null && t < start.length()) anim = start;
            else if (loop != null) { anim = loop; t -= start == null ? 0 : start.length(); }
        }
        ps.pushPose();
        ps.translate(0.5, 0.51, 0.5); // where GeckoLib puts item models, which is how it was laid out in Blockbench
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        PartMaterial[] mats = {p.bladeMat(), p.hiltMat(), p.gripMat()};
        rig.render(ps, i -> buf.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(
                Craftsmithing.id("textures/entity/summon_staff_" + mats[i].id + ".png"))), 3, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, anim, t);
        ps.popPose();
    }

    /**
     * The psyco-netic glove (PsycoGloveRig): core, frame and cover each in their own material. While it's recharging
     * after a cast, its core spins ("casting spell").
     */
    private static void glove(ItemStack stack, PoseStack ps, MultiBufferSource buf, int light) {
        SwordParts p = com.craftsmithing.item.GloveItem.parts(stack);
        Rig rig = PsycoGloveRig.RIG;
        Rig.Anim anim = null;
        float t = 0;
        Player pl = Minecraft.getInstance().player;
        if (pl != null && (pl.getMainHandItem() == stack || pl.getOffhandItem() == stack) && pl.getCooldowns().isOnCooldown(stack.getItem())) {
            anim = rig.anims.get("casting spell");
            t = (pl.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) / 20f;
        }
        ps.pushPose();
        ps.translate(0.5, 0.51, 0.5); // where GeckoLib puts item models, as it was laid out in Blockbench
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        PartMaterial[] mats = {p.bladeMat(), p.hiltMat(), p.gripMat()};
        rig.render(ps, i -> buf.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(
                Craftsmithing.id("textures/entity/psyco_glove_" + mats[i].id + ".png"))), 3, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, anim, t);
        ps.popPose();
    }

    private static Player user(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (Player p : mc.level.players()) if (p.isUsingItem() && p.getUseItem() == stack) return p;
        if (mc.player != null && mc.player.isUsingItem() && ItemStack.matches(mc.player.getUseItem(), stack)) return mc.player;
        return null;
    }

    /**
     * 0 = resting; 1, 2, 3 = pulled a little, half, all the way (vanilla switches at 0.65 and 0.9 of a full draw).
     * The renderer isn't told who holds the bow, so it looks for the player who is drawing this very stack.
     */
    private static int stage(ItemStack stack, int drawTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        Player user = null;
        for (Player p : mc.level.players()) if (p.isUsingItem() && p.getUseItem() == stack) { user = p; break; }
        if (user == null && mc.player != null && mc.player.isUsingItem() && ItemStack.matches(mc.player.getUseItem(), stack)) user = mc.player;
        if (user == null) return 0;
        float pull = (stack.getUseDuration(user) - user.getUseItemRemainingTicks()) / (float) drawTicks;
        return pull < 0.65f ? 1 : pull < 0.9f ? 2 : 3;
    }

    public static ModelResourceLocation shotModel() { return id("spewer_shot"); }

    static void draw(ModelResourceLocation id, PoseStack ps, VertexConsumer vc, int light, int overlay, int rgb) {
        BakedModel m = Minecraft.getInstance().getModelManager().getModel(id);
        RandomSource r = RandomSource.create(42L);
        PoseStack.Pose pose = ps.last();
        float cr = ((rgb >> 16) & 255) / 255f, cg = ((rgb >> 8) & 255) / 255f, cb = (rgb & 255) / 255f;
        for (Direction d : Direction.values()) for (BakedQuad q : m.getQuads(null, d, r)) vc.putBulkData(pose, q, cr, cg, cb, 1f, light, overlay);
        for (BakedQuad q : m.getQuads(null, null, r)) vc.putBulkData(pose, q, cr, cg, cb, 1f, light, overlay);
    }
}
