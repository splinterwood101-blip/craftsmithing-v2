package com.craftsmithing.bestiary;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.net.Packets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The bestiary: every creature a player has seen (in sight, within 20 blocks) is written down for them. Their game
 * keeps the list for the book's menu; which creatures have pages is up to the book (assets/<mod>/bestiary/*.json).
 */
public final class Bestiary {
    static final double SIGHT = 20;

    public static List<String> seen(Player p) { return p.getData(ModRegistry.BESTIARY.get()); }

    /** every player gets a bestiary the first time they join */
    public static void login(ServerPlayer p) {
        if (!p.getData(ModRegistry.GOT_BESTIARY.get())) {
            p.setData(ModRegistry.GOT_BESTIARY.get(), true);
            ItemStack book = new ItemStack(ModRegistry.BESTIARY_BOOK.get());
            if (!p.getInventory().add(book)) p.drop(book, false);
        }
        PacketDistributor.sendToPlayer(p, new Packets.BestiarySeen(seen(p), false));
    }

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0 || p.isSpectator()) return;
        List<String> seen = seen(p);
        List<String> fresh = new ArrayList<>();
        for (LivingEntity mob : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(SIGHT),
                m -> !(m instanceof Player) && m.isAlive() && !m.isInvisible())) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
            if (seen.contains(id) || fresh.contains(id) || !p.hasLineOfSight(mob)) continue;
            fresh.add(id);
        }
        if (fresh.isEmpty()) return;
        List<String> all = new ArrayList<>(seen);
        all.addAll(fresh);
        p.setData(ModRegistry.BESTIARY.get(), all);
        PacketDistributor.sendToPlayer(p, new Packets.BestiarySeen(fresh, true));
    }

    private Bestiary() {}
}
