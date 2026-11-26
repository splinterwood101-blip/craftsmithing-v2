package com.craftsmithing.client;

import com.craftsmithing.net.Packets;
import net.minecraft.client.Minecraft;

/** What this game knows about your class (sent by the server). */
public final class ClientClass {
    public static String classId = "";

    public static void receive(Packets.ClassInfo p) {
        classId = p.classId();
        Minecraft mc = Minecraft.getInstance();
        if (p.open()) mc.setScreen(new ClassPickerScreen());
        else if (mc.screen instanceof ClassPickerScreen) mc.setScreen(null);
    }

    private ClientClass() {}
}
