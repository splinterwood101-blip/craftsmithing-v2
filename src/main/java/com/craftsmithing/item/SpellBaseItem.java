package com.craftsmithing.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A spell base (bolt or blast page, made from paper at the smithing station). The spell station turns it into a spell. */
public class SpellBaseItem extends PartItem {
    private final String id;

    public SpellBaseItem(String id, Properties p) { super(id, p); this.id = id; }

    @Override
    public Component getName(ItemStack s) { return Component.translatable("item.craftsmithing." + id); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.spell_base").withStyle(ChatFormatting.GRAY));
    }
}
