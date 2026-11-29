package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.StationBlock;
import com.craftsmithing.menu.ClassStationMenu;
import com.craftsmithing.part.PartType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * A class station menu, with the parts list in the middle like a stonecutter.
 * Melee station: oak planks and stone. Tool station: stone bricks with oak-framed slots.
 */
public class ClassStationScreen extends AbstractContainerScreen<ClassStationMenu> {
    private final ResourceLocation BG;
    private static final int LIST_X = 48, LIST_Y = 14, CELL = 18, COLS = 4;
    private static final int TEXT = 0xFFF1D6;

    public ClassStationScreen(ClassStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        BG = Craftsmithing.id(switch (menu.kind) {
            case TOOL -> "textures/gui/tool_station.png";
            case RANGED -> "textures/gui/ranged_station.png";
            case SUMMON -> "textures/gui/summon_station.png";
            case ALTAR -> "textures/gui/summoning_altar.png";
            case BUILDER -> "textures/gui/builder_station.png";
            default -> "textures/gui/melee_station.png";
        });
        titleLabelX = 8; titleLabelY = 5; inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        if (menu.kind == StationBlock.Kind.ALTAR) AltarBindScreen.AltarTabs.add(this::addRenderableWidget, leftPos, topPos, false);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166);
        List<PartType> opts = menu.options();
        for (int i = 0; i < opts.size(); i++) {
            int x = leftPos + LIST_X + (i % COLS) * CELL, y = topPos + LIST_Y + (i / COLS) * CELL;
            boolean on = i == menu.selected(), hover = mx >= x && mx < x + CELL && my >= y && my < y + CELL;
            boolean can = menu.canMake(i);
            g.fill(x, y, x + CELL, y + CELL, on ? 0xFF4A3018 : 0xFF6B4A28);
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, on ? 0xFFE4C48C : hover ? 0xFFC8A46A : 0xFFAF8A55);
            g.renderItem(menu.preview(i), x + 1, y + 1);
            if (!can) g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x80303030);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, true);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, true);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        List<PartType> opts = menu.options();
        for (int i = 0; i < opts.size(); i++) {
            int x = leftPos + LIST_X + (i % COLS) * CELL, y = topPos + LIST_Y + (i / COLS) * CELL;
            if (mx >= x && mx < x + CELL && my >= y && my < y + CELL)
                g.renderTooltip(font, List.of(Component.translatable("part.craftsmithing." + opts.get(i).id),
                        Component.translatable("tooltip.craftsmithing.cost", opts.get(i).cost).withStyle(net.minecraft.ChatFormatting.GRAY)),
                        java.util.Optional.empty(), mx, my);
        }
        renderTooltip(g, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        List<PartType> opts = menu.options();
        for (int i = 0; i < opts.size(); i++) {
            int x = leftPos + LIST_X + (i % COLS) * CELL, y = topPos + LIST_Y + (i / COLS) * CELL;
            if (mx >= x && mx < x + CELL && my >= y && my < y + CELL && menu.clickMenuButton(minecraft.player, i)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.0f));
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
