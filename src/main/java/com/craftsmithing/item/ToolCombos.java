package com.craftsmithing.item;

import com.craftsmithing.net.Packets;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;

/**
 * Attack animations for the harvester's tools (made in Blockbench, played by Player Animation Library on the client).
 * Every swing (at a mob or at the air, not while digging) plays the next one: the axe goes 1, 2, 3, then back to 1;
 * the shovel plays "attack" and then its loop for as long as you keep swinging. Waiting more than 1.5 seconds starts
 * again from the first. The swinging player's client picks the animation (client/ToolAnims) and the server passes it
 * on to everyone who can see them.
 */
public final class ToolCombos {
    public static final int RESET_TICKS = 30;
    /**
     * None for now: the axe and shovel use Better Combat's axe and mace swings instead (data/craftsmithing/
     * weapon_attributes) while new animations are being made. To bring ours back, list them again, e.g.
     * ToolKind.AXE -> axe_combo_1..3, ToolKind.SHOVEL -> shovel_attack, shovel_attack_loop (still in tools.json).
     */
    public static final Map<ToolKind, List<String>> COMBOS = Map.of();

    /** the next step after `index`: the shovel repeats its last one instead of going back to the start */
    public static int next(ToolKind kind, int index) {
        int n = COMBOS.get(kind).size();
        if (index + 1 < n) return index + 1;
        return kind == ToolKind.SHOVEL ? n - 1 : 0;
    }

    /** a client says its player swung: show the others */
    public static void swung(ServerPlayer p, String anim) {
        ToolKind kind = CraftedPickaxeItem.kind(p.getMainHandItem());
        if (kind == null || !COMBOS.containsKey(kind) || !COMBOS.get(kind).contains(anim)) return;
        PacketDistributor.sendToPlayersTrackingEntity(p, new Packets.ToolAnim(p.getId(), anim));
    }

    private ToolCombos() {}
}
