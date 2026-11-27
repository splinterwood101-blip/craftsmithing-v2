package com.craftsmithing.part;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;

import javax.annotation.Nullable;

/**
 * What a part can be made of. Stats are for a whole sword made only of this material (close to vanilla);
 * each part adds its share. Keep the names and order in step with tools/models.py (it paints a look per material).
 */
public enum PartMaterial {
    WOOD("wood", ChatFormatting.GOLD, 4.0f, 59, 2.0f, Tiers.WOOD, 1.0f, 20, 384),
    STONE("stone", ChatFormatting.GRAY, 5.0f, 131, 3.0f, Tiers.STONE, 1.15f, 24, 460);

    public final String id;
    public final ChatFormatting colour;
    /** total attack damage of an all-this-material sword (a player's bare hand is 1) */
    public final float damage;
    public final int durability;
    /** total attack damage of an all-this-material pickaxe */
    public final float pickDamage;
    /** what a tool head of this material can mine, and how fast (vanilla's wood and stone tiers) */
    public final Tier tier;
    /** bow limbs of this material: how hard arrows fly (1 = vanilla bow), ticks to fully draw (vanilla 20), and an all-this-material bow's durability */
    public final float bowPower;
    public final int drawTicks;
    public final int bowDurability;

    PartMaterial(String id, ChatFormatting colour, float damage, int durability, float pickDamage, Tier tier, float bowPower, int drawTicks, int bowDurability) {
        this.id = id; this.colour = colour; this.damage = damage; this.durability = durability; this.pickDamage = pickDamage; this.tier = tier;
        this.bowPower = bowPower; this.drawTicks = drawTicks; this.bowDurability = bowDurability;
    }

    public Component displayName() { return Component.translatable("material.craftsmithing." + id).withStyle(colour); }

    /** Which material an item counts as when put in a station: any planks are wood, any cobblestone-type stone is stone. */
    @Nullable
    public static PartMaterial of(ItemStack s) {
        if (s.isEmpty()) return null;
        if (s.is(ItemTags.PLANKS)) return WOOD;
        if (s.is(ItemTags.STONE_TOOL_MATERIALS) || s.is(Items.STONE)) return STONE;
        return null;
    }

    public static PartMaterial byId(String id) {
        for (PartMaterial m : values()) if (m.id.equals(id)) return m;
        return WOOD;
    }
}
