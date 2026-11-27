package com.craftsmithing.item;

import com.craftsmithing.block.StationBlock;
import com.craftsmithing.part.PartType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Put in a class station: lists the parts it lets you make. Never used up. */
public class BlueprintItem extends Item {
    public final List<PartType> parts;
    /** which class station it goes in */
    public final StationBlock.Kind station;

    public BlueprintItem(StationBlock.Kind station, List<PartType> parts, Properties p) { super(p); this.station = station; this.parts = parts; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.blueprint." + station.name().toLowerCase()).withStyle(ChatFormatting.GRAY));
        for (PartType t : parts)
            tip.add(Component.literal(" • ").append(Component.translatable("part.craftsmithing." + t.id)).append(" (" + t.cost + ")").withStyle(ChatFormatting.BLUE));
    }
}
