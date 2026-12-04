package com.craftsmithing.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A blank clay mould: right-click the forge with it to cast metal parts. Never used up. */
public class PartMouldItem extends Item {
    public PartMouldItem(Properties p) { super(p); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.part_mould").withStyle(ChatFormatting.GRAY));
    }
}
