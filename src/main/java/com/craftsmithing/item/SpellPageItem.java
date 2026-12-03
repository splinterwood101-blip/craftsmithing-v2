package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.spell.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A finished spell page: a base powered by a concept. Equipped into a casting tool at the skill station. */
public class SpellPageItem extends Item {
    public final Spell spell;

    public SpellPageItem(Spell spell, Properties p) { super(p); this.spell = spell; }

    public static ItemStack make(Spell spell, String concept) { return make(spell, concept, 1); }

    public static ItemStack make(Spell spell, String concept, int rank) {
        ItemStack s = new ItemStack(spell.page());
        s.set(ModRegistry.CONCEPT.get(), concept);
        if (!"none".equals(concept)) s.set(ModRegistry.CONCEPT_RANK.get(), rank);
        return s;
    }

    public static String concept(ItemStack s) { return s.getOrDefault(ModRegistry.CONCEPT.get(), "none"); }

    /** what a glove slot stores for this page */
    public static int rank(ItemStack s) { return s.getOrDefault(ModRegistry.CONCEPT_RANK.get(), 1); }

    public static String slotId(ItemStack s) { return s.getItem() instanceof SpellPageItem p ? p.spell.id + ":" + concept(s) + ":" + rank(s) : ""; }

    public static ItemStack fromSlot(String slot) {
        Spell sp = Spell.ofSlot(slot);
        return sp == null ? ItemStack.EMPTY : make(sp, Spell.conceptOfSlot(slot), Spell.rankOfSlot(slot));
    }

    @Override
    public Component getName(ItemStack s) { return Component.translatable("item.craftsmithing.spell_page", spell.displayName(concept(s))); }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.spell." + spell.id).withStyle(ChatFormatting.BLUE));
        if (!"none".equals(concept(s))) {
            tip.add(Component.translatable("tooltip.craftsmithing.concept_rank", com.craftsmithing.spell.Concept.rankName(rank(s))));
            tip.add(Component.translatable("tooltip.craftsmithing.concept." + concept(s)).withStyle(ChatFormatting.BLUE));
        }
        tip.add(Component.translatable("tooltip.craftsmithing.mana_cost", spell.mana).withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.translatable("tooltip.craftsmithing.equip_at_skill_station").withStyle(ChatFormatting.DARK_GRAY));
    }
}
