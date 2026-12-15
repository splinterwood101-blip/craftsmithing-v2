package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.item.CraftedBowItem;
import com.craftsmithing.item.CraftedPickaxeItem;
import com.craftsmithing.part.BowStats;
import com.craftsmithing.part.StringMaterial;
import com.craftsmithing.item.CraftedSwordItem;
import com.craftsmithing.part.PickaxeStats;
import com.craftsmithing.menu.CombinationStationMenu;
import com.craftsmithing.part.SwordParts;
import com.craftsmithing.part.SwordStats;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The combination station menu: deepslate, three part slots, and a stats panel for the sword you're about to make. */
public class CombinationStationScreen extends AbstractContainerScreen<CombinationStationMenu> {
    private static final ResourceLocation BG = Craftsmithing.id("textures/gui/combination_station.png");
    private static final int TEXT = 0xE6E6EC, STATS_X = 116, STATS_Y = 18;

    public CombinationStationScreen(CombinationStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        titleLabelX = 8; titleLabelY = 5; inventoryLabelY = 72;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, true);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, true);
        String[] side = menu.spewerMode() ? new String[]{"screen.craftsmithing.fan", "screen.craftsmithing.body", "screen.craftsmithing.tank"}
                : menu.caneMode() ? new String[]{"screen.craftsmithing.grip", "screen.craftsmithing.upper_rod", "screen.craftsmithing.rod"}
                : menu.sledgeMode() ? new String[]{"screen.craftsmithing.head", "screen.craftsmithing.upper_rod", "screen.craftsmithing.rod"}
                : menu.grenadeMode() ? new String[]{"screen.craftsmithing.base", "screen.craftsmithing.trigger", "screen.craftsmithing.filling"}
                : menu.staffMode() ? new String[]{"screen.craftsmithing.holder", "screen.craftsmithing.focus", "screen.craftsmithing.grip"}
                : menu.bowMode() ? new String[]{"screen.craftsmithing.limbs", "screen.craftsmithing.string", "screen.craftsmithing.grip"}
                : menu.toolMode() ? new String[]{"screen.craftsmithing.head", "screen.craftsmithing.binding", "screen.craftsmithing.rod"}
                : new String[]{"screen.craftsmithing.blade", "screen.craftsmithing.hilt", "screen.craftsmithing.grip"};
        for (int i = 0; i < 3; i++) {
            Component c = Component.translatable(side[i]);
            g.drawString(font, c, 34 - font.width(c), 22 + i * 18, 0xC8C8D0, true);
        }
        ItemStack out = menu.resultStack();
        // the stats panel is small, so its text is drawn at 60% size
        g.pose().pushPose();
        g.pose().translate(STATS_X, STATS_Y, 0);
        g.pose().scale(0.6f, 0.6f, 1);
        if (out.isEmpty()) {
            int y = 0;
            for (var line : font.split(Component.translatable("screen.craftsmithing.add_parts"), 84)) { g.drawString(font, line, 0, y, 0x9A9AA4, false); y += 10; }
        } else if (out.getItem() instanceof com.craftsmithing.item.PrimitiveGrenadeItem) {
            SwordParts p = com.craftsmithing.item.PrimitiveGrenadeItem.parts(out);
            int y = 0;
            g.drawString(font, Component.literal(out.getCount() + "x ").append(out.getHoverName()), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.damage", String.format("%.1f", com.craftsmithing.item.PrimitiveGrenadeItem.damage(p))), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.radius", String.format("%.1f", com.craftsmithing.item.PrimitiveGrenadeItem.radius(p))), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("damage_type.craftsmithing.tooltip", Component.translatable("damage_type.craftsmithing.blast")), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.grenade_base", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.grenade_trigger", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false);
        } else if (out.getItem() instanceof com.craftsmithing.item.SpewerItem) {
            SwordParts p = com.craftsmithing.item.SpewerItem.parts(out);
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.spewer_capacity", com.craftsmithing.item.SpewerItem.CAPACITY), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.spewer_rate", String.format("%.1f", 20f / com.craftsmithing.item.SpewerItem.interval(p.bladeMat()))), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", out.getMaxDamage() - 1), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable(com.craftsmithing.item.SpewerItem.lavaProof(p) ? "tooltip.craftsmithing.spewer_lava" : "tooltip.craftsmithing.spewer_water_only"), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.spewer_fan", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.spewer_body", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.spewer_tank", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        } else if (out.getItem() instanceof com.craftsmithing.item.SummonStaffItem) {
            SwordParts p = com.craftsmithing.item.SummonStaffItem.parts(out);
            var s = com.craftsmithing.item.SummonStaffItem.stats(out);
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.summon_time", String.format("%.1f", s.summonTicks() / 20f)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.minion_bonus", Math.round(s.minionDamageBonus() * 100)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.damage", s.damage()), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", s.durability()), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.focus_holder", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.focus", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.grip", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        } else if (out.getItem() instanceof CraftedBowItem) {
            SwordParts p = CraftedBowItem.parts(out);
            BowStats s = p.bowStats();
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.power", String.format("%.2f", s.power())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.draw", String.format("%.1f", s.drawTicks() / 20f)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", s.durability()), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.limbs", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.string", StringMaterial.displayName(p.hilt())), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.grip", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        } else if (out.getItem() instanceof com.craftsmithing.item.GloveItem) {
            SwordParts p = com.craftsmithing.item.GloveItem.parts(out);
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xE3B8FF, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.cast_speed", String.format("%.1f", com.craftsmithing.item.GloveItem.castTicks(out) / 20f)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.spell_power", (int) com.craftsmithing.item.GloveItem.damage(out, com.craftsmithing.spell.Spell.BOLT), (int) com.craftsmithing.item.GloveItem.damage(out, com.craftsmithing.spell.Spell.BLAST)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", out.getMaxDamage() - 1), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.glove_core", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.glove_frame", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.glove_cover", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        } else if (out.getItem() instanceof com.craftsmithing.item.RepairHammerItem) {
            SwordParts p = com.craftsmithing.item.RepairHammerItem.parts(out);
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.mend", Math.round(com.craftsmithing.item.RepairHammerItem.HEAL / 2)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.mend_cost", com.craftsmithing.item.RepairHammerItem.healCost(p.bladeMat())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", out.getMaxDamage() - 1), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.head", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.binding", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.rod", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        } else if (out.getItem() instanceof CraftedPickaxeItem) {
            SwordParts p = CraftedPickaxeItem.parts(out);
            PickaxeStats s = p.toolStats(((CraftedPickaxeItem) out.getItem()).kind);
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.mining", s.miningSpeed(), s.tier().displayName()), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.damage", s.damage()), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", s.durability()), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.head", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.binding", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.rod", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        } else {
            SwordParts p = CraftedSwordItem.parts(out);
            SwordStats s = p.stats();
            int y = 0;
            g.drawString(font, out.getHoverName(), 0, y, 0xFFE48A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.damage", s.damage()), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.speed", s.speed()), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.durability", s.durability()), 0, y, 0xF0F0F0, false); y += 12;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.blade", p.bladeMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.hilt", p.hiltMat().displayName()), 0, y, 0xCFD8C0, false); y += 10;
            g.drawString(font, Component.translatable("tooltip.craftsmithing.grip", p.gripMat().displayName()), 0, y, 0xCFD8C0, false);
        }
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
