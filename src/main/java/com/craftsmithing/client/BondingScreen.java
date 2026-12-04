package com.craftsmithing.client;

import com.craftsmithing.bonding.Bonding;
import com.craftsmithing.net.Packets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Treat Time: three treats along the bottom of the screen (click one, or press 1-3). The minion shows the one it wants
 * over its head. A bar shows how long it'll wait. Escape stops.
 */
public class BondingScreen extends Screen {
    static final int BOX = 28, GAP = 10;
    /** set by ClientBonding from the server */
    Packets.BondState state;
    long shownAt;
    /** when the server closes it, don't tell the server again */
    boolean closedByServer;

    public BondingScreen(Packets.BondState s) { super(Component.translatable("screen.craftsmithing.bonding")); update(s); }

    void update(Packets.BondState s) {
        state = s;
        if (s.phase() == 1 && minecraft != null && minecraft.level != null) shownAt = minecraft.level.getGameTime();
        else if (s.phase() == 1) shownAt = -1;
    }

    private List<Item> treats() { return state.golem() ? Bonding.MATERIALS : Bonding.FOODS; }
    private int option(int i) { return i == 0 ? state.o0() : i == 1 ? state.o1() : state.o2(); }
    private int left() { return width / 2 - (3 * BOX + 2 * GAP) / 2; }
    private int top() { return height - 70; }

    private int owned(int i) {
        if (minecraft == null || minecraft.player == null) return 0;
        if (minecraft.player.getAbilities().instabuild) return 99;
        return Bonding.count(minecraft.player, treats().get(option(i)));
    }

    @Override
    public void tick() {
        if (shownAt < 0 && minecraft != null && minecraft.level != null) shownAt = minecraft.level.getGameTime();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int x0 = left(), y = top();
        boolean waiting = state.phase() == 1;
        g.drawCenteredString(font, Component.translatable(waiting ? "screen.craftsmithing.bonding.pick" : "screen.craftsmithing.bonding.wait"), width / 2, y - 26, 0xFFFFFF);
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * (BOX + GAP);
            int have = owned(i);
            boolean hover = waiting && have > 0 && mx >= x && mx < x + BOX && my >= y && my < y + BOX;
            int border = !waiting || have <= 0 ? 0xFF555555 : hover ? 0xFFFFFF55 : 0xFFDDDDDD;
            g.fill(x - 1, y - 1, x + BOX + 1, y + BOX + 1, border);
            g.fill(x, y, x + BOX, y + BOX, have > 0 ? 0xCC2A2A2A : 0xCC401515);
            ItemStack shown = new ItemStack(treats().get(option(i)));
            g.pose().pushPose();
            g.pose().translate(x + 2, y + 2, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.renderItem(shown, 0, 0);
            g.pose().popPose();
            String n = have >= 99 ? "∞" : String.valueOf(have);
            g.drawString(font, n, x + BOX - font.width(n) - 1, y + BOX - 9, have > 0 ? 0xFFFFFF : 0xFF5555);
            g.drawCenteredString(font, String.valueOf(i + 1), x + BOX / 2, y + BOX + 3, 0xAAAAAA);
            if (hover) g.renderTooltip(font, shown.getHoverName(), mx, my);
        }
        // how long it'll wait
        if (waiting && state.ticks() > 0 && minecraft != null && minecraft.level != null && shownAt >= 0) {
            float left = 1 - Math.min(1, (minecraft.level.getGameTime() - shownAt + pt) / state.ticks());
            int w = 3 * BOX + 2 * GAP, bx = x0, by = y + BOX + 14;
            g.fill(bx - 1, by - 1, bx + w + 1, by + 5, 0xFF000000);
            int col = left > 0.5f ? 0xFF55FF55 : left > 0.25f ? 0xFFFFFF55 : 0xFFFF5555;
            g.fill(bx, by, bx + Math.round(w * left), by + 4, col);
        }
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    private void pick(int i) {
        if (state.phase() != 1 || owned(i) <= 0) return;
        PacketDistributor.sendToServer(new Packets.BondPick(i));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x0 = left(), y = top();
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * (BOX + GAP);
            if (mx >= x && mx < x + BOX && my >= y && my < y + BOX) { pick(i); return true; }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_3) { pick(key - GLFW.GLFW_KEY_1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void removed() {
        if (!closedByServer) PacketDistributor.sendToServer(new Packets.StopBonding(true));
        ClientBonding.screen = null;
    }

    @Override public boolean isPauseScreen() { return false; }
}
