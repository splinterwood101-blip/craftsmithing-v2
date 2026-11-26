package com.craftsmithing.part;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;

/**
 * What a part can be made of. Stats are for a whole sword made only of this material (close to vanilla);
 * each part adds its share. Keep the names and order in step with tools/models.py (it paints a look per material).
 */
public enum PartMaterial {
    WOOD("wood", ChatFormatting.GOLD, 4.0f, 59),
    STONE("stone", ChatFormatting.GRAY, 5.0f, 131);

    public final String id;
    public final ChatFormatting colour;
    /** total attack damage of an all-this-material sword (a player's bare hand is 1) */
    public final float damage;
    public final int durability;

    PartMaterial(String id, ChatFormatting colour, float damage, int durability) {
        this.id = id; this.colour = colour; this.damage = damage; this.durability = durability;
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
