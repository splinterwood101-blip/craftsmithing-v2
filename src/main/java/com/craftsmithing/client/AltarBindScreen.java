package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.item.SummonStaffItem;
import com.craftsmithing.menu.AltarBindMenu;
import com.craftsmithing.net.Packets;
import com.craftsmithing.part.MinionParts;
import com.craftsmithing.part.SummonStats;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** The summoning altar's bind tab: staff + mind + foundation + limbs, with Material Man's stats shown before you bind. */
public class AltarBindScreen extends AbstractContainerScreen<AltarBindMenu> {
    private static final ResourceLocation BG = Craftsmithing.id("textures/gui/summoning_altar_bind.png");
    private static final int TEXT = 0xD8FFFE, STATS_X = 116, STATS_Y = 16;
    private static final String[] HINTS = {"screen.craftsmithing.slot.staff", "screen.craftsmithing.slot.mind",
            "screen.craftsmithing.slot.foundation", "screen.craftsmithing.slot.limbs"};

    public AltarBindScreen(AltarBindMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        titleLabelX = 8; titleLabelY = 5; inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        AltarTabs.add(this::addRenderableWidget, leftPos, topPos, true);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) { g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 176, 166); }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, true);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, true);
        ItemStack out = menu.resultStack();
        g.pose().pushPose();
        g.pose().translate(STATS_X, STATS_Y, 0);
        g.pose().scale(0.6f, 0.6f, 1);
        MinionParts m = out.isEmpty() ? null : SummonStaffItem.minion(out);
        if (m == null) {
            int y = 0;
            for (var line : font.split(Component.translatable("screen.craftsmithing.bind_help"), 88)) { g.drawString(font, line, 0, y, 0x8FCFCD, false); y += 10; }
        } else {
            SummonStats.Minion s = m.stats(SummonStaffItem.stats(out).minionDamageBonus());
            int y = 0;
            g.drawString(font, Component.translatable("entity.craftsmithing.material_man"), 0, y, 0x7FFFFB, false); y += 12;
            g.drawString(font, Component.translatable("screen.craftsmithing.health", fmt(s.health())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.armor", fmt(s.armor())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.damage", fmt(s.damage())), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.attack_every", fmt(s.attackTicks() / 20f)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.walk_speed", fmt(s.speed() * 10)), 0, y, 0xF0F0F0, false); y += 10;
            g.drawString(font, Component.translatable("screen.craftsmithing.respawn", s.respawnTicks() / 20), 0, y, 0xF0F0F0, false);
        }
        g.pose().popPose();
    }

    private static String fmt(float f) { return f == Math.round(f) ? String.valueOf(Math.round(f)) : String.format("%.1f", f); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        Slot s = hoveredSlot;
        if (s != null && s.index < 4 && !s.hasItem() && menu.getCarried().isEmpty())
            g.renderTooltip(font, Component.translatable(HINTS[s.index]), mx, my);
        renderTooltip(g, mx, my);
    }

    /** the two tabs above the altar's menus */
    static final class AltarTabs {
        static void add(java.util.function.Consumer<Button> add, int left, int top, boolean bindOpen) {
            Button parts = Button.builder(Component.translatable("screen.craftsmithing.tab.parts"),
                    b -> PacketDistributor.sendToServer(new Packets.AltarTab(false))).bounds(left + 4, top - 16, 56, 15).build();
            Button bind = Button.builder(Component.translatable("screen.craftsmithing.tab.bind"),
                    b -> PacketDistributor.sendToServer(new Packets.AltarTab(true))).bounds(left + 62, top - 16, 56, 15).build();
            parts.active = bindOpen; bind.active = !bindOpen;
            add.accept(parts); add.accept(bind);
        }
    }
}
