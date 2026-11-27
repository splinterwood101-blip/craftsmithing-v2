package com.craftsmithing.part;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;

/**
 * What a bow string is made of: plain string ("string"), or any wool, which colours the string ("red", "blue"...).
 * Strings don't change a bow's stats, only its look.
 */
public final class StringMaterial {
    public static final String PLAIN = "string";

    /** the string material an item counts as in the ranged station, or null */
    @Nullable
    public static String of(ItemStack s) {
        if (s.isEmpty()) return null;
        if (s.is(Items.STRING)) return PLAIN;
        if (s.is(ItemTags.WOOL)) {
            for (DyeColor c : DyeColor.values())
                if (s.getItem().builtInRegistryHolder().key().location().getPath().equals(c.getName() + "_wool")) return c.getName();
            return DyeColor.WHITE.getName();
        }
        return null;
    }

    @Nullable
    public static DyeColor dye(String id) { return PLAIN.equals(id) ? null : DyeColor.byName(id, null); }

    /** the colour the grey string model is tinted with */
    public static int colour(String id) {
        DyeColor d = dye(id);
        if (d == null) return 0xFFFFFF;
        int c = d.getTextureDiffuseColor() & 0xFFFFFF;
        // wool colours are dark next to the light string greys; lift them a little so the string still reads as string
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        r = Math.min(255, r + (255 - r) / 4); g = Math.min(255, g + (255 - g) / 4); b = Math.min(255, b + (255 - b) / 4);
        return (r << 16) | (g << 8) | b;
    }

    public static Component displayName(String id) {
        DyeColor d = dye(id);
        return d == null ? Component.translatable("material.craftsmithing.string") : Component.translatable("color.minecraft." + d.getName());
    }

    private StringMaterial() {}
}
