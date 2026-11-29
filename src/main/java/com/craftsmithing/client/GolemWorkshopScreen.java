package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.menu.GolemWorkshopMenu;
import com.craftsmithing.part.GolemStats;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The golem workshop: four part slots, a Build button, and the new golem's stats (before its core). */
public class GolemWorkshopScreen extends AbstractContainerScreen<GolemWorkshopMenu> {
    private static final ResourceLocation BG = Craftsmithing.id("textures/gui/golem_workshop.png");
    private static final int TEXT = 0xFFF6B0, STATS_X = 116, STATS_Y = 16;
    private Button build;

    public GolemWorkshopScreen(GolemWorkshopMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        titleLabelX = 8; titleLabelY = 5; inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        build = addRenderableWidget(Button.builder(Component.translatable("screen.craftsmithing.build"),
                b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0)).bounds(leftPos + 62, topPos + 31, 46, 20).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        build.active = menu.preview() != null;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) { g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166); }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, true);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, true);
        g.pose().pushPose();
        g.pose().translate(STATS_X, STATS_Y, 0);
        g.pose().scale(0.6f, 0.6f, 1);
        GolemStats s = menu.preview();
        int y = 0;
        if (s == null) {
            for (var line : font.split(Component.translatable("screen.craftsmithing.workshop_help"), 88)) { g.drawString(font, line, 0, y, 0xC8C49A, false); y += 10; }
        } else {
            g.drawString(font, Component.translatable("entity.craftsmithing.lesser_golem"), 0, y, 0xFFF06A, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.health", fmt(s.health())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.armor", fmt(s.armor())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.damage", fmt(s.damage())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.attack_every", fmt(s.attackTicks() / 20f)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.walk_speed", fmt(s.speed() * 10)), 0, y, 0xF0F0F0, false); y += 12;
            for (var line : font.split(Component.translatable("screen.craftsmithing.core_note"), 88)) { g.drawString(font, line, 0, y, 0xC8C49A, false); y += 10; }
        }
        g.pose().popPose();
    }

    private static String fmt(float f) { return f == Math.round(f) ? String.valueOf(Math.round(f)) : String.format("%.1f", f); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        Slot s = hoveredSlot;
        if (s != null && s.index < 4 && !s.hasItem() && menu.getCarried().isEmpty())
            g.renderTooltip(font, Component.translatable(GolemWorkshopMenu.HINTS[s.index]), mx, my);
        renderTooltip(g, mx, my);
    }
}
