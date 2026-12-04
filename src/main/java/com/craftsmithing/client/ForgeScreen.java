package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.block.ForgeBlock;
import com.craftsmithing.forge.Metal;
import com.craftsmithing.menu.ForgeMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.ArrayList;
import java.util.List;

/** The tier 1 forge's screen (the first Craftsmithing's forge screen): items to melt, lava, and the tank of molten metal. */
public class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
    private static final ResourceLocation TEX = Craftsmithing.id("textures/gui/forge.png");
    static final ResourceLocation MOLTEN = Craftsmithing.id("block/molten_metal");
    private static final int TX = 116, TY = 19, TW = 49, TH = 81;

    public ForgeScreen(ForgeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176; imageHeight = 200;
        titleLabelY = 4; inventoryLabelY = 106;
    }

    private List<ForgeBlock.Entity.Stack> tank() {
        return minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof ForgeBlock.Entity be ? be.tank : List.of();
    }

    private static int cap() { return ForgeBlock.Entity.CAPACITY; }

    /** every metal shows at least 4 px tall so even one ingot can be seen and clicked */
    private static int layerH(int amount) { return Math.max(4, Math.round((float) TH * amount / cap())); }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.blit(TEX, x, y, 0, 0, imageWidth, imageHeight);
        if (menu.burn() > 0) {
            g.blit(TEX, x + 9, y + 80, 176, 32, 29, 22);   // the firebox left of the lava slot glows; the right side keeps the flame gauge
            int h = (int) Math.ceil(14.0 * menu.burn() / menu.burnMax());
            g.blit(TEX, x + 62, y + 84 + 14 - h, 176, 14 - h, 14, h);
        }
        if (menu.progress() > 0) g.blit(TEX, x + 89, y + 45, 176, 14, (int) Math.ceil(22.0 * menu.progress() / 100), 15);
        int bottom = y + TY + TH;
        for (ForgeBlock.Entity.Stack m : tank()) {
            int top = Math.max(y + TY, bottom - layerH(m.amount));
            molten(g, x + TX, top, x + TX + TW, bottom, m.metal.colour);
            g.fill(x + TX, top, x + TX + TW, top + 1, brighten(m.metal.colour));
            bottom = top;
        }
        for (int k = 1; k < 9; k++) {
            int ty = y + TY + TH - Math.round(k * TH / 9f);
            int w = k % 3 == 0 ? 7 : 4;
            g.fill(x + TX + TW - w, ty, x + TX + TW, ty + 1, 0xFFBEBEC6);
        }
    }

    /** molten metal: the moving lava-like texture in the metal's colour, tiled up from the bottom */
    static void molten(GuiGraphics g, int x0, int y0, int x1, int y1, int argb) {
        if (y1 <= y0 || x1 <= x0) return;
        TextureAtlasSprite sp = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(MOLTEN);
        float r = ((argb >> 16) & 255) / 255f, gr = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        g.enableScissor(x0, y0, x1, y1);
        for (int ty = y1 - 16; ty > y0 - 16; ty -= 16)
            for (int tx = x0; tx < x1; tx += 16) g.blit(tx, ty, 0, 16, 16, sp, r, gr, b, 1f);
        g.disableScissor();
    }

    private static int brighten(int c) {
        int r = Math.min(255, ((c >> 16) & 255) + 50), gr = Math.min(255, ((c >> 8) & 255) + 50), b = Math.min(255, (c & 255) + 50);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** the layer under the mouse (0 = bottom), or -1 */
    private int layerAt(double lx, double ly) {
        if (lx < TX || lx >= TX + TW || ly < TY || ly >= TY + TH) return -1;
        List<ForgeBlock.Entity.Stack> t = tank();
        int bottom = TY + TH;
        for (int i = 0; i < t.size(); i++) {
            int top = Math.max(TY, bottom - layerH(t.get(i).amount));
            if (ly >= top && ly < bottom) return i;
            bottom = top;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i = layerAt(mouseX - leftPos, mouseY - topPos);
        if (button == 0 && i >= 0 && tank().size() > 1 && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BUCKET_FILL_LAVA, 1.2f, 0.4f));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        super.render(g, mouseX, mouseY, pt);
        renderTooltip(g, mouseX, mouseY);
        int lx = mouseX - leftPos, ly = mouseY - topPos;
        if (lx >= TX && lx < TX + TW && ly >= TY && ly < TY + TH) {
            List<ForgeBlock.Entity.Stack> t = tank();
            List<Component> lines = new ArrayList<>();
            if (t.isEmpty()) lines.add(Component.translatable("tooltip.craftsmithing.forge.tank_empty", cap() / Metal.INGOT));
            int total = 0;
            for (int i = t.size() - 1; i >= 0; i--) {
                ForgeBlock.Entity.Stack m = t.get(i);
                total += m.amount;
                boolean next = i == 0;
                lines.add(Component.translatable("tooltip.craftsmithing.forge.layer", Component.translatable("metal.craftsmithing." + m.metal.id), fmt(m.amount))
                        .append(next && t.size() > 1 ? Component.translatable("tooltip.craftsmithing.forge.pours_next") : Component.empty())
                        .withStyle(s -> s.withColor(next ? 0xFFD060 : 0xFFFFFF)));
            }
            if (!t.isEmpty()) lines.add(Component.translatable("tooltip.craftsmithing.forge.total", fmt(total), cap() / Metal.INGOT).withStyle(s -> s.withColor(0xA8A8A8)));
            if (t.size() > 1) lines.add(Component.translatable("tooltip.craftsmithing.forge.click_layer").withStyle(s -> s.withColor(0x8FD17A)));
            if (!t.isEmpty()) lines.add(Component.translatable("tooltip.craftsmithing.forge.how_to_pour").withStyle(s -> s.withColor(0x8FD17A)));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (lx >= 60 && lx < 78 && ly >= 82 && ly < 100) {
            int left = menu.burn() * 100 / menu.burnMax(), secs = menu.burn() / 20;
            g.renderComponentTooltip(font, menu.burn() <= 0 ? List.of(Component.translatable("tooltip.craftsmithing.forge.no_heat"))
                    : List.of(Component.translatable("tooltip.craftsmithing.forge.heat", left, secs / 60, String.format("%02d", secs % 60))), mouseX, mouseY);
        } else if (lx >= 38 && lx < 56 && ly >= 82 && ly < 100 && menu.getSlot(ForgeBlock.Entity.FUEL).getItem().isEmpty()) {
            g.renderComponentTooltip(font, List.of(Component.translatable("tooltip.craftsmithing.forge.lava")), mouseX, mouseY);
        }
    }

    private static String fmt(int mb) {
        int ingots = mb / Metal.INGOT, rest = mb % Metal.INGOT;
        return ingots + (ingots == 1 ? " ingot" : " ingots") + (rest > 0 ? " + " + (rest / Metal.NUGGET) + " nuggets" : "");
    }
}
