package com.craftsmithing.part;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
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
    STONE("stone", ChatFormatting.GRAY, 5.0f, 131, 3.0f, Tiers.STONE, 1.15f, 24, 460),
    // metals: cast at the forge (see forge/Casting). Copper and tin are fast but wear out quickly (copper mines faster,
    // tin hits faster); iron is strong and balanced; lead is strong and heavy (hard hits, slow swings); gold is weak
    // but good for magic and hurts constructs; silver hurts paranormal and magic creatures (undead too).
    COPPER("copper", ChatFormatting.RED, 5.0f, 160, 3.5f, tier(BlockTags.INCORRECT_FOR_IRON_TOOL, 160, 7.5f), 1.15f, 18, 300),
    TIN("tin", ChatFormatting.DARK_AQUA, 5.8f, 140, 3.5f, tier(BlockTags.INCORRECT_FOR_STONE_TOOL, 140, 5.0f), 1.2f, 16, 260),
    IRON("iron", ChatFormatting.WHITE, 6.0f, 250, 4.0f, Tiers.IRON, 1.3f, 22, 500),
    LEAD("lead", ChatFormatting.DARK_PURPLE, 7.0f, 320, 4.5f, tier(BlockTags.INCORRECT_FOR_IRON_TOOL, 320, 5.0f), 1.45f, 30, 600),
    GOLD("gold", ChatFormatting.YELLOW, 4.5f, 50, 2.5f, Tiers.GOLD, 1.1f, 18, 120),
    SILVER("silver", ChatFormatting.AQUA, 5.5f, 200, 3.5f, tier(BlockTags.INCORRECT_FOR_IRON_TOOL, 200, 6.5f), 1.25f, 20, 420),
    // Lurker horn: made at the smithing station like wood and stone. Weak and slow as a head, but very sturdy, so best
    // for rods, bindings, hilts and other non-head parts. Things with a horn part survive explosions as dropped items,
    // and a horn grenade base or trigger drops back after the blast (see combat/HornProof, entity/PrimitiveGrenade).
    HORN("horn", ChatFormatting.DARK_GREEN, 3.5f, 420, 2.0f, tier(BlockTags.INCORRECT_FOR_STONE_TOOL, 420, 3.0f), 1.05f, 22, 650);

    private static Tier tier(net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> incorrect, int uses, float speed) {
        return new net.neoforged.neoforge.common.SimpleTier(incorrect, uses, speed, 0, 10, () -> net.minecraft.world.item.crafting.Ingredient.EMPTY);
    }

    public boolean metal() { return ordinal() >= COPPER.ordinal() && this != HORN; }

    /** how strong it is for minions and staffs: wood 0, stone 1, up to 2 for the strong metals */
    public int grade() {
        return switch (this) { case WOOD -> 0; case STONE, COPPER, TIN, GOLD, HORN -> 1; case IRON, LEAD, SILVER -> 2; };
    }

    /** a sword's attacks per second when its blade is this (vanilla swords 1.6) */
    public float swordSpeed() {
        return switch (this) { case COPPER -> 1.8f; case TIN -> 1.95f; case LEAD -> 1.3f; default -> 1.6f; };
    }

    /** the forge metal this is, or null */
    @Nullable public com.craftsmithing.forge.Metal forgeMetal() { return metal() ? com.craftsmithing.forge.Metal.byId(id) : null; }

    @Nullable public static PartMaterial ofMetal(com.craftsmithing.forge.Metal m) { return m == null ? null : byId(m.id); }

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
        if (s.is(com.craftsmithing.ModRegistry.LURKER_HORN.get())) return HORN;
        return null;
    }

    public static PartMaterial byId(String id) {
        for (PartMaterial m : values()) if (m.id.equals(id)) return m;
        return WOOD;
    }
}
