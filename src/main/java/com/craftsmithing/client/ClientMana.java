package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.net.Packets;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The mana bar above the hunger bar: the purple fade from mana_bar.png, emptying from the right. */
public final class ClientMana {
    private static final ResourceLocation BAR = Craftsmithing.id("textures/gui/mana_bar.png");
    public static float mana = 100, max = 100;

    private ClientMana() {}

    public static void receive(Packets.ManaSync p) { mana = p.mana(); max = p.max(); }

    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        int x = g.guiWidth() / 2 + 10, y = g.guiHeight() - mc.gui.rightHeight + 2;
        g.blit(BAR, x, y, 0, 0, 81, 5, 128, 16);                                   // empty bar
        int fill = Math.round(81 * Math.max(0, Math.min(mana, max)) / 100f);
        if (fill > 0) g.blit(BAR, x, y, 0, 6, fill, 5, 128, 16);                  // full part
        if (max < 100) {                                                         // what lack of sleep took away
            int cap = Math.round(81 * max / 100f);
            g.fill(x + cap, y + 1, x + 80, y + 4, 0xAA3A0010);
        }
        mc.gui.rightHeight += 7;
    }
}
