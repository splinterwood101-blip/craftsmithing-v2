package com.craftsmithing.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Worn in a Curios ring slot (or held in the off hand without Curios): one more minion slot. */
public class SummonerRingItem extends Item {
    public SummonerRingItem(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.summoner_ring").withStyle(ChatFormatting.AQUA));
        tip.add(Component.translatable(com.craftsmithing.compat.Quivers.curios() ? "tooltip.craftsmithing.summoner_ring.curios"
                : "tooltip.craftsmithing.summoner_ring.offhand").withStyle(ChatFormatting.DARK_GRAY));
    }
}
