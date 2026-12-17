package com.craftsmithing;

import com.craftsmithing.item.HealingPotionItem;
import com.craftsmithing.net.Packets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

@Mod(Craftsmithing.MODID)
public class Craftsmithing {
    public static final String MODID = "craftsmithing";

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(MODID, path); }

    public Craftsmithing(IEventBus bus) {
        ModRegistry.register(bus);
        bus.addListener(Packets::register);
        NeoForge.EVENT_BUS.addListener(Craftsmithing::login);
        NeoForge.EVENT_BUS.addListener(Craftsmithing::respawn);
        NeoForge.EVENT_BUS.addListener(Craftsmithing::slept);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.mana.Mana::tick);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.forge.ForgeEvents::rightClick);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.training.Training::leftClick);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.harvest.Harvesting::leftClick);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.forge.MetalEffects::hurt);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.combat.Physical::hurt);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.bestiary.Bestiary::tick);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.entity.Dreep::sheepSpawned);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.entity.Dreep::wolfJoined);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.item.SledgeSmash::breakBlock);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.combat.HornProof::explode);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGH, com.craftsmithing.item.CaneItem::hurt);
        NeoForge.EVENT_BUS.addListener(com.craftsmithing.training.Training::arrow);
    }

    /** First time in a world (no class yet): show the class picker. Every time: tell the player's game their class. */
    private static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { Packets.sync(p, true); com.craftsmithing.mana.Mana.sync(p); com.craftsmithing.bestiary.Bestiary.login(p); }
    }

    private static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Packets.sync(p, false);
    }

    /** A night slept through: every player who slept gets their healing potions and mana refilled. */
    private static void slept(SleepFinishedTimeEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        for (Player p : level.players()) {
            if (!p.isSleeping()) continue;
            com.craftsmithing.mana.Mana.refill(p); // a good night's sleep fills your mana
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.getItem() instanceof HealingPotionItem && HealingPotionItem.empty(s)) s.set(ModRegistry.EMPTY.get(), false);
            }
        }
    }
}
