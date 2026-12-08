package com.craftsmithing.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.fml.ModList;

/**
 * Plays the harvester tools' attack animations, if Player Animation Library is installed (otherwise the tools just
 * swing like vanilla ones). Everything that touches the library is in PalAnims, so the game never loads it without.
 */
public final class ToolAnims {
    public static final String PAL = "player_animation_library";
    private static Boolean present;

    public static boolean available() {
        if (present == null) present = ModList.get().isLoaded(PAL);
        return present;
    }

    public static void play(int entity, String anim) {
        if (!available() || Minecraft.getInstance().level == null) return;
        if (Minecraft.getInstance().level.getEntity(entity) instanceof AbstractClientPlayer p) PalAnims.play(p, anim);
    }

    private ToolAnims() {}
}
