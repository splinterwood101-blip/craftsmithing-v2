package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.menu.SkillStationMenu;
import com.craftsmithing.menu.SpellStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/** The spell station and skill station screens: a background, hints on the empty slots, and a line of help. */
public final class PsycoScreens {
    private PsycoScreens() {}

    abstract static class Base<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
        private final ResourceLocation bg;
        Base(M menu, Inventory inv, Component title, String tex) {
            super(menu, inv, title);
            bg = Craftsmithing.id("textures/gui/" + tex + ".png");
            inventoryLabelY = 72;
        }
        @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) { g.blit(bg, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166); }
        @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
            g.drawString(font, title, titleLabelX, titleLabelY, 0xEBD2FF, true);
            g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xEBD2FF, true);
            Component help = help();
            if (help != null) {
                g.pose().pushPose(); g.pose().scale(0.6f, 0.6f, 1);
                g.drawString(font, help, (int) (8 / 0.6f), (int) (62 / 0.6f), 0xB9A3CC, false);
                g.pose().popPose();
            }
        }
        abstract Component hint(int slot);
        Component help() { return null; }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            Slot s = hoveredSlot;
            if (s != null && !s.hasItem() && menu.getCarried().isEmpty() && s.container != minecraft.player.getInventory()) {
                Component h = hint(s.index);
                if (h != null) g.renderTooltip(font, h, mx, my);
            }
            renderTooltip(g, mx, my);
        }
    }

    public static class Spell extends Base<SpellStationMenu> {
        public Spell(SpellStationMenu m, Inventory inv, Component t) { super(m, inv, t, "spell_station"); }
        @Override Component hint(int slot) {
            return slot == SpellStationMenu.BASE ? Component.translatable("screen.craftsmithing.slot.spell_base")
                    : slot == SpellStationMenu.CONCEPT ? Component.translatable("screen.craftsmithing.slot.concept") : null;
        }
    }

    public static class Skill extends Base<SkillStationMenu> {
        public Skill(SkillStationMenu m, Inventory inv, Component t) { super(m, inv, t, "skill_station"); }
        @Override Component hint(int slot) {
            return slot == SkillStationMenu.TOOL ? Component.translatable("screen.craftsmithing.slot.casting_tool")
                    : slot < SkillStationMenu.INV_START ? Component.translatable("screen.craftsmithing.slot.spell", slot) : null;
        }
        @Override Component help() { return Component.translatable("screen.craftsmithing.skill_help", SkillStationMenu.REMOVE_XP); }
    }
}
