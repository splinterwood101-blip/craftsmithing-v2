package com.craftsmithing.client;

import com.craftsmithing.net.Packets;
import net.minecraft.client.Minecraft;

/** Opens, updates and closes the Treat Time screen as the server says. */
public final class ClientBonding {
    static BondingScreen screen;

    public static void receive(Packets.BondState s) {
        Minecraft mc = Minecraft.getInstance();
        if (s.phase() == 0) {
            if (screen != null && mc.screen == screen) { screen.closedByServer = true; mc.setScreen(null); }
            screen = null;
            return;
        }
        if (screen != null && mc.screen == screen) { screen.update(s); return; }
        screen = new BondingScreen(s);
        mc.setScreen(screen);
    }

    private ClientBonding() {}
}
