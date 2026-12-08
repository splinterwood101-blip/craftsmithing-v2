package com.craftsmithing.item;

import com.craftsmithing.net.Packets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Attack animations for the harvester's tools (made in Blockbench, played by Player Animation Library on the client).
 * Each hit on a mob plays the next one: the axe goes 1, 2, 3, then back to 1; the shovel plays "attack" and then its
 * loop for as long as you keep hitting. Waiting more than 1.5 seconds starts again from the first.
 */
public final class ToolCombos {
    public static final int RESET_TICKS = 30;
    private static final Map<ToolKind, List<String>> COMBOS = Map.of(
            ToolKind.AXE, List.of("axe_combo_1", "axe_combo_2", "axe_combo_3"),
            ToolKind.SHOVEL, List.of("shovel_attack", "shovel_attack_loop"));
    /** for the shovel the last one repeats instead of going back to the start */
    private static final Map<ToolKind, Boolean> REPEAT_LAST = Map.of(ToolKind.SHOVEL, true);

    private record Step(ToolKind kind, int index, long at) {}
    private static final Map<UUID, Step> LAST = new HashMap<>();

    public static void attack(AttackEntityEvent e) {
        Player p = e.getEntity();
        if (!(p instanceof ServerPlayer sp)) return;
        ToolKind kind = CraftedPickaxeItem.kind(p.getMainHandItem());
        List<String> combo = kind == null ? null : COMBOS.get(kind);
        if (combo == null) return;
        long now = p.level().getGameTime();
        Step last = LAST.get(p.getUUID());
        int i = 0;
        if (last != null && last.kind == kind && now - last.at <= RESET_TICKS) {
            i = last.index + 1;
            if (i >= combo.size()) i = REPEAT_LAST.getOrDefault(kind, false) ? combo.size() - 1 : 0;
        }
        LAST.put(p.getUUID(), new Step(kind, i, now));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new Packets.ToolAnim(p.getId(), combo.get(i)));
    }

    private ToolCombos() {}
}
