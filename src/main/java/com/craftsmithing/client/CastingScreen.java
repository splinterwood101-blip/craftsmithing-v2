package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.forge.Metal;
import com.craftsmithing.menu.CastingMenu;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PartType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Casting: the mould and blueprint on the left, the mould drawn big with a hole the shape of the part, the parts the
 * blueprint can make underneath (click one to cast it), and what comes out on the right.
 */
public class CastingScreen extends AbstractContainerScreen<CastingMenu> {
    private static final ResourceLocation FACE = Craftsmithing.id("textures/gui/part_mould_face.png");
    private static final int PX = 44, PY = 16, PS = 48;   // the big mould
    private static final int BX = 44, BY = 70, BS = 20;   // part buttons
    private int shown;

    public CastingScreen(CastingMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176; imageHeight = 186;
        inventoryLabelY = imageHeight - 94;
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        g.fill(x, y, x + 17, y + 17, 0xFFFFFFFF);
        g.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        g.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF); g.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        g.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555); g.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);
        slot(g, x + 17, y + 26); slot(g, x + 17, y + 54); slot(g, x + 143, y + 40);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) slot(g, x + 8 + c * 18, y + 104 + r * 18);
        for (int c = 0; c < 9; c++) slot(g, x + 8 + c * 18, y + 162);

        // the big mould, with the part's shape pressed into it
        List<PartType> parts = menu.parts();
        if (menu.hasMould()) {
            g.blit(FACE, x + PX, y + PY, PS, PS, 0, 0, 12, 12, 12, 12);
            if (!parts.isEmpty()) {
                PartType t = parts.get(Math.min(shown, parts.size() - 1));
                g.setColor(0.18f, 0.12f, 0.08f, 1f);
                g.pose().pushPose();
                g.pose().translate(x + PX + 8, y + PY + 8, 0);
                g.pose().scale(2f, 2f, 1f);
                g.renderFakeItem(t.make(PartMaterial.WOOD), 0, 0);
                g.pose().popPose();
                g.flush();
                g.setColor(1f, 1f, 1f, 1f);
            }
        } else {
            g.fill(x + PX, y + PY, x + PX + PS, y + PY + PS, 0x40000000);
            g.drawCenteredString(font, Component.translatable("screen.craftsmithing.casting.need_mould"), x + PX + PS / 2, y + PY + PS / 2 - 4, 0xFFFFFF);
        }

        // the parts to cast, in the metal that pours next
        Metal metal = menu.metal();
        PartMaterial mat = metal == null ? PartMaterial.IRON : PartMaterial.ofMetal(metal);
        for (int i = 0; i < parts.size(); i++) {
            int bx = x + BX + i * BS, by = y + BY;
            boolean hover = mx >= bx && mx < bx + 18 && my >= by && my < by + 18;
            boolean afford = metal != null && menu.amount() >= parts.get(i).ingots() * Metal.INGOT && menu.hasMould();
            g.fill(bx, by, bx + 18, by + 18, hover ? 0xFFFFFFA0 : afford ? 0xFF6E6E6E : 0xFF4A3030);
            g.fill(bx + 1, by + 1, bx + 17, by + 17, 0xFF8B8B8B);
            g.renderItem(parts.get(i).make(mat), bx + 1, by + 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        Metal metal = menu.metal();
        Component next = metal == null ? Component.translatable("screen.craftsmithing.casting.empty")
                : Component.translatable("screen.craftsmithing.casting.next", Component.translatable("metal.craftsmithing." + metal.id), menu.amount() / Metal.INGOT);
        g.drawWordWrap(font, next, 98, 16, 74, metal == null ? 0x803030 : metal.colour & 0xFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        List<PartType> parts = menu.parts();
        for (int i = 0; i < parts.size(); i++) {
            int bx = leftPos + BX + i * BS, by = topPos + BY;
            if (mx >= bx && mx < bx + 18 && my >= by && my < by + 18) {
                shown = i;
                g.renderComponentTooltip(font, List.of(Component.translatable("part.craftsmithing." + parts.get(i).id),
                        Component.translatable("tooltip.craftsmithing.casting.cost", parts.get(i).ingots())), mx, my);
            }
        }
        renderTooltip(g, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        List<PartType> parts = menu.parts();
        for (int i = 0; i < parts.size(); i++) {
            int bx = leftPos + BX + i * BS, by = topPos + BY;
            if (mx >= bx && mx < bx + 18 && my >= by && my < by + 18 && minecraft != null && minecraft.gameMode != null) {
                shown = i;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
