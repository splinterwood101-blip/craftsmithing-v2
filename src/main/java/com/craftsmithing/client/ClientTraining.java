package com.craftsmithing.client;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.net.Packets;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Training on this side: Escape stops it, and weapons show their training XP; the blueprints show what's picked. */
public final class ClientTraining {
    private static boolean active;

    public static void receive(boolean on) { active = on; }

    static void screen(ScreenEvent.Opening e) {
        if (active && e.getNewScreen() instanceof PauseScreen) {
            active = false;
            PacketDistributor.sendToServer(new Packets.StopTraining(true));
        }
    }

    static void tooltip(ItemTooltipEvent e) {
        Integer xp = e.getItemStack().get(ModRegistry.TRAINING_XP.get());
        if (xp != null) e.getToolTip().add(1, Component.translatable("tooltip.craftsmithing.training_xp", xp).withStyle(ChatFormatting.GOLD));
        if (e.getItemStack().is(ModRegistry.FORGE_BLUEPRINT.get()))
            e.getToolTip().add(Component.translatable("tooltip.craftsmithing.station_blueprints.chosen",
                    Component.translatable("station.craftsmithing." + StationGhost.chosen.id)).withStyle(ChatFormatting.YELLOW));
    }

    private ClientTraining() {}
}
