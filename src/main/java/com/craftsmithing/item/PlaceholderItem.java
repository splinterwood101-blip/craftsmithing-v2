package com.craftsmithing.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A class starter item whose class isn't built yet. */
public class PlaceholderItem extends Item {
    public PlaceholderItem(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.placeholder").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
