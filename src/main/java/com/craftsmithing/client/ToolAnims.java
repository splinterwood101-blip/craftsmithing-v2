package com.craftsmithing.client;

import com.craftsmithing.item.CraftedPickaxeItem;
import com.craftsmithing.item.ToolCombos;
import com.craftsmithing.item.ToolKind;
import com.craftsmithing.net.Packets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Plays the harvester tools' attack animations, if Player Animation Library is installed (otherwise the tools just
 * swing like vanilla ones). Everything that touches the library is in PalAnims, so the game never loads it without.
 */
public final class ToolAnims {
    public static final String PAL = "player_animation_library";
    private static Boolean present;
    private static ToolKind lastKind;
    private static int lastIndex;
    private static long lastAt;
    /** no new swing until the last one has played out (game time) */
    private static long busyUntil;

    public static boolean available() {
        if (present == null) present = ModList.get().isLoaded(PAL);
        return present;
    }

    /** someone else swung (from the server) */
    public static void play(int entity, String anim) {
        if (!available() || Minecraft.getInstance().level == null) return;
        if (Minecraft.getInstance().level.getEntity(entity) instanceof AbstractClientPlayer p) PalAnims.play(p, anim);
    }

    /** you pressed attack: swinging at a mob or the air plays the next animation (digging a block doesn't) */
    public static void attackKey(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isAttack() || e.getHand() != InteractionHand.MAIN_HAND || mc.player == null || mc.level == null) return;
        ToolKind kind = CraftedPickaxeItem.kind(mc.player.getMainHandItem());
        if (kind == null || !ToolCombos.COMBOS.containsKey(kind)) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) return;
        long now = mc.level.getGameTime();
        // a swing has to finish before the next one: no spamming through the animation
        if (now < busyUntil) { e.setCanceled(true); e.setSwingHand(false); return; }
        int i = kind == lastKind && now - lastAt <= ToolCombos.RESET_TICKS ? ToolCombos.next(kind, lastIndex) : 0;
        lastKind = kind; lastIndex = i; lastAt = now;
        String anim = ToolCombos.COMBOS.get(kind).get(i);
        if (available()) {
            PalAnims.play(mc.player, anim);
            busyUntil = now + Math.max(4, PalAnims.length(anim) - 2);
        }
        PacketDistributor.sendToServer(new Packets.ToolSwing(anim));
    }

    private ToolAnims() {}
}
