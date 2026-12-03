package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.spell.Concept;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A concept (earth, rot...) from the concept research station, with the rank the research earned. Powers one spell. */
public class ConceptItem extends Item {
    public final Concept concept;

    public ConceptItem(Concept concept, Properties p) { super(p); this.concept = concept; }

    public static ItemStack make(Concept c, int rank) {
        ItemStack s = new ItemStack(c == Concept.EARTH ? ModRegistry.EARTH_CONCEPT.get() : ModRegistry.ROT_CONCEPT.get());
        s.set(ModRegistry.CONCEPT_RANK.get(), rank);
        return s;
    }

    public static int rank(ItemStack s) { return s.getOrDefault(ModRegistry.CONCEPT_RANK.get(), 1); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.concept_rank", Concept.rankName(rank(s))));
        tip.add(Component.translatable("tooltip.craftsmithing.concept." + concept.id).withStyle(ChatFormatting.BLUE));
        tip.add(Component.translatable("tooltip.craftsmithing.concept_use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
