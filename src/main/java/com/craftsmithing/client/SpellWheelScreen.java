package com.craftsmithing.client;

import com.craftsmithing.item.GloveItem;
import com.craftsmithing.net.Packets;
import com.craftsmithing.spell.Spell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Hold R: the 4 spell slots around the middle of the screen; point at one and let go of R (or click) to pick it. */
public class SpellWheelScreen extends Screen {
    private static final int[][] DIR = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}; // slot 1 up, 2 right, 3 down, 4 left
    private int hovered = -1;

    public SpellWheelScreen() { super(Component.translatable("screen.craftsmithing.spell_wheel")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private ItemStack glove() { return minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        ItemStack s = glove();
        if (!(s.getItem() instanceof GloveItem)) { onClose(); return; }
        int cx = width / 2, cy = height / 2;
        double dx = mx - cx, dy = my - cy;
        hovered = dx * dx + dy * dy < 15 * 15 ? -1 : Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 1 : 3) : (dy > 0 ? 2 : 0);
        List<String> spells = GloveItem.spells(s);
        int sel = GloveItem.selected(s);
        for (int i = 0; i < GloveItem.SLOTS; i++) {
            int bx = cx + DIR[i][0] * 62 - 40, by = cy + DIR[i][1] * 38 - 12;
            Spell sp = Spell.ofSlot(spells.get(i));
            int bg = i == hovered ? 0xD07A2BC4 : i == sel ? 0xC04B1C78 : 0xB0201028;
            g.fill(bx, by, bx + 80, by + 24, bg);
            g.renderOutline(bx, by, 80, 24, i == hovered ? 0xFFE3B8FF : 0xFF5E0896);
            Component name = sp == null ? Component.translatable("screen.craftsmithing.empty_slot") : sp.displayName(Spell.conceptOfSlot(spells.get(i)));
            g.drawCenteredString(font, Component.literal((i + 1) + ""), bx + 8, by + 8, 0xFFB25CF0);
            g.drawCenteredString(font, name, bx + 44, by + 4, sp == null ? 0xFF8A7A99 : 0xFFFFFFFF);
            if (sp != null) g.drawCenteredString(font, Component.translatable("screen.craftsmithing.mana_short", sp.mana), bx + 44, by + 14, 0xFFB25CF0);
        }
        g.drawCenteredString(font, Component.translatable("screen.craftsmithing.spell_wheel_help"), cx, cy + 70, 0xFFE3B8FF);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    private void pick() {
        if (hovered >= 0) PacketDistributor.sendToServer(new Packets.SelectSpell(hovered));
        onClose();
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (SpellKeys.SWAP.matches(key, scan)) { pick(); return true; }
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) { pick(); return true; }
}
