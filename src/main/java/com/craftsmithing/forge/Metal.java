package com.craftsmithing.forge;

import com.craftsmithing.ModRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The metals the forge melts. Amounts are in mB: an ingot is 144, a nugget 16, a block 1296. */
public enum Metal {
    COPPER(0xFFD8622E), IRON(0xFFF0A030), GOLD(0xFFF2C430), TIN(0xFFE8DCC0), LEAD(0xFF8A92B0), SILVER(0xFFF4F6FA);

    public static final int NUGGET = 16, INGOT = 144, BLOCK = 1296;
    /** the molten colour (ARGB) */
    public final int colour;
    public final String id;

    Metal(int colour) { this.colour = colour; this.id = name().toLowerCase(); }

    public static Metal byId(String id) {
        for (Metal m : values()) if (m.id.equals(id)) return m;
        return null;
    }

    public Item ingot() {
        return switch (this) {
            case COPPER -> Items.COPPER_INGOT; case IRON -> Items.IRON_INGOT; case GOLD -> Items.GOLD_INGOT;
            default -> ModRegistry.INGOTS.get(id).get();
        };
    }

    public Item block() {
        return switch (this) {
            case COPPER -> Items.COPPER_BLOCK; case IRON -> Items.IRON_BLOCK; case GOLD -> Items.GOLD_BLOCK;
            default -> ModRegistry.METAL_BLOCKS.get(id).get().asItem();
        };
    }

    private TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path)); }

    /** how much of this metal an item melts into (0 if it isn't this metal) */
    public int amountIn(ItemStack s) {
        if (s.is(tag("nuggets/" + id))) return NUGGET;
        if (s.is(tag("ingots/" + id))) return INGOT;
        if (s.is(tag("raw_materials/" + id))) return INGOT;
        if (s.is(tag("ores/" + id))) return 2 * INGOT;
        if (s.is(tag("storage_blocks/raw_" + id))) return 9 * INGOT;
        if (s.is(tag("storage_blocks/" + id))) return BLOCK;
        return 0;
    }

    /** ticks to melt one of the item */
    public static int meltTicks(int amount) { return amount <= NUGGET ? 20 : amount <= INGOT ? 90 : amount <= 2 * INGOT ? 140 : 300; }

    public record Melt(Metal metal, int amount) {}

    public static Melt melt(ItemStack s) {
        if (s.isEmpty()) return null;
        for (Metal m : values()) { int a = m.amountIn(s); if (a > 0) return new Melt(m, a); }
        return null;
    }

    public String displayName() { return "Molten " + Character.toUpperCase(id.charAt(0)) + id.substring(1); }
}
