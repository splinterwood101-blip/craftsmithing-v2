package com.craftsmithing.client;

import com.craftsmithing.menu.QuiverMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The open quiver: drawn like a vanilla hopper (one row of 5 slots). */
public class QuiverScreen extends AbstractContainerScreen<QuiverMenu> {
    private static final ResourceLocation HOPPER = ResourceLocation.withDefaultNamespace("textures/gui/container/hopper.png");

    public QuiverScreen(QuiverMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageHeight = 133;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) { g.blit(HOPPER, leftPos, topPos, 0, 0, imageWidth, imageHeight); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
