package com.craftsmithing.client;

import com.craftsmithing.net.Packets;
import com.craftsmithing.playerclass.PlayerClass;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * "Choose your class": shown the first time you join a world. Six class cards along the top; the one you click shows
 * its starter items, what it's good at and what it struggles with. With picking=false it's just the class card
 * (opened from the inventory button) and can be closed.
 */
public class ClassPickerScreen extends Screen {
    private final boolean picking;
    private int sel;
    private Button choose;

    public ClassPickerScreen() { this(true, 0); }

    public ClassPickerScreen(boolean picking, int sel) {
        super(Component.translatable(picking ? "screen.craftsmithing.choose_class" : "screen.craftsmithing.your_class"));
        this.picking = picking;
        this.sel = sel;
    }

    private int panelW() { return Math.min(width - 20, 460); }
    private int left() { return (width - panelW()) / 2; }
    private int top() { return Math.max(6, (height - 236) / 2); }
    private int cardW() { return (panelW() - 16 - 5 * 4) / 6; }

    @Override
    protected void init() {
        if (picking) {
            for (int i = 0; i < 6; i++) {
                int idx = i;
                addRenderableWidget(Button.builder(Component.empty(), b -> sel = idx)
                        .bounds(left() + 8 + i * (cardW() + 4), top() + 30, cardW(), 34).build()).setAlpha(0f);
            }
            choose = addRenderableWidget(Button.builder(Component.empty(), b -> {
                PacketDistributor.sendToServer(new Packets.ChooseClass(PlayerClass.values()[sel].id));
                onClose();
            }).bounds(width / 2 - 70, top() + 206, 140, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(width / 2 - 50, top() + 206, 100, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int l = left(), t = top(), w = panelW();
        PlayerClass[] all = PlayerClass.values();
        PlayerClass c = all[sel];
        if (choose != null) choose.setMessage(Component.translatable("screen.craftsmithing.choose", c.title));
        g.drawCenteredString(font, title.copy().withStyle(s -> s.withBold(true)), width / 2, t + 8, 0xFFD77A);
        if (picking) {
            for (int i = 0; i < 6; i++) {
                int x = l + 8 + i * (cardW() + 4), y = t + 30;
                boolean on = i == sel, hover = mx >= x && mx < x + cardW() && my >= y && my < y + 34;
                if (on) g.fill(x - 2, y - 2, x + cardW() + 2, y + 36, 0xFFFFD77A);
                g.fill(x, y, x + cardW(), y + 34, on ? 0xFFE4DCCB : hover ? 0xFFD6D6D6 : 0xFFC6C6C6);
                g.fill(x + cardW() / 2 - 9, y + 3, x + cardW() / 2 + 9, y + 21, 0xFF000000 | all[i].colour);
                g.renderItem(all[i].starterItems().get(0), x + cardW() / 2 - 8, y + 4);
                g.drawCenteredString(font, Component.literal(all[i].title), x + cardW() / 2, y + 24, 0xFF303030);
            }
        } else {
            g.drawCenteredString(font, Component.literal(c.title).withStyle(s -> s.withColor(c.colour)), width / 2, t + 40, 0xFFFFFF);
        }
        int bw = (w - 16 - 16) / 3, by = t + 72, bh = 128;
        box(g, l + 8, by, bw, bh, Component.translatable("screen.craftsmithing.starter_items"), 0xFFD77A, null, c.starterItems());
        box(g, l + 16 + bw, by, bw, bh, Component.translatable("screen.craftsmithing.good_at"), 0x8FE36B, c.goods, null);
        box(g, l + 24 + 2 * bw, by, bw, bh, Component.translatable("screen.craftsmithing.struggles"), 0xFF7B6B, c.bads, null);
        if (picking) g.drawCenteredString(font, Component.translatable("screen.craftsmithing.pick_once"), width / 2, t + 228, 0xFFCDBF9F);
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, Component head, int colour, List<String> lines, List<ItemStack> items) {
        g.fill(x, y, x + w, y + h, 0xC0000000);
        g.renderOutline(x, y, w, h, 0xFF120D08);
        g.drawString(font, head, x + 5, y + 5, colour);
        int ty = y + 18;
        if (items != null) for (ItemStack s : items) {
            g.renderItem(s, x + 5, ty - 2);
            for (FormattedCharSequence line : font.split(s.getHoverName(), w - 30)) { g.drawString(font, line, x + 24, ty + 2, 0xFFF1E6CF); ty += 10; }
            ty += 10;
        }
        if (lines != null) for (String s : lines) {
            List<FormattedCharSequence> wrapped = font.split(Component.literal("• " + s), w - 10);
            for (FormattedCharSequence line : wrapped) { if (ty < y + h - 8) g.drawString(font, line, x + 5, ty, 0xFFF1E6CF); ty += 9; }
            ty += 2;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int l = left(), t = top();
        g.fill(l - 4, t - 4, l + panelW() + 4, t + 240, 0xFF120D08);
        // dark wooden planks, like the guild hall
        for (int y = t; y < t + 236; y += 8)
            g.fill(l, y, l + panelW(), Math.min(y + 7, t + 236), ((y - t) / 8) % 2 == 0 ? 0xFF362A1E : 0xFF3A2D20);
    }

    @Override public boolean shouldCloseOnEsc() { return !picking; }
    @Override public boolean isPauseScreen() { return false; }
}
