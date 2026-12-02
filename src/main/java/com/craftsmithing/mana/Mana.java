package com.craftsmithing.mana;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.compat.Quivers;
import com.craftsmithing.net.Packets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Mana. 100 at most; it comes back slowly by itself (0.5 a second), faster with the dream charm (+0.5).
 * After the first day without sleep, the most you can hold drops by 10 for every extra day awake (down to 50).
 * Sleeping through the night fills it right up.
 */
public final class Mana {
    public static final float MAX = 100, MIN_MAX = 50, REGEN = 0.5f, CHARM_REGEN = 0.5f;

    private Mana() {}

    /** the most mana this player can hold right now */
    public static float max(Player p) {
        if (!(p instanceof ServerPlayer sp)) return MAX;
        int awake = sp.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        int days = awake / 24000;
        return Math.max(MIN_MAX, MAX - 10 * Math.max(0, days - 1));
    }

    public static float get(Player p) {
        float v = p.getData(ModRegistry.MANA.get());
        float m = max(p);
        return v < 0 ? m : Math.min(v, m);
    }

    private static void set(Player p, float v) {
        p.setData(ModRegistry.MANA.get(), v);
        if (p instanceof ServerPlayer sp) sync(sp);
    }

    /** takes the mana if there's enough; creative players don't use any */
    public static boolean spend(Player p, float amount) {
        if (p.getAbilities().instabuild) return true;
        float v = get(p);
        if (v < amount) return false;
        set(p, v - amount);
        return true;
    }

    /** sleeping through the night: full again */
    public static void refill(Player p) { set(p, -1); }

    public static void sync(ServerPlayer p) { PacketDistributor.sendToPlayer(p, new Packets.ManaSync(get(p), max(p))); }

    public static boolean hasCharm(Player p) {
        if (Quivers.curios()) return !com.craftsmithing.compat.CuriosCompat.find(p, s -> s.is(ModRegistry.DREAM_CHARM.get())).isEmpty()
                || p.getOffhandItem().is(ModRegistry.DREAM_CHARM.get());
        return p.getInventory().contains(ModRegistry.DREAM_CHARM.get().getDefaultInstance());
    }

    /** once a second: regen, and keep the player's bar up to date */
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        float m = max(p), v = get(p);
        float next = Math.min(m, v + REGEN + (hasCharm(p) ? CHARM_REGEN : 0));
        if (next != v || p.tickCount % 200 == 0) set(p, next);
    }
}
