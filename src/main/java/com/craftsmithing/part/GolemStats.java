package com.craftsmithing.part;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * A lesser golem's numbers. Each body part is one block of wood or stone; stone is heavier, so it's tougher or hits
 * harder but slows the golem down. The core sets how fast the whole golem moves and attacks.
 * Metal parts are one block of that metal each. Arrays are indexed by material: [wood, stone, copper, tin, iron, lead, gold, silver].
 */
public record GolemStats(float health, float armor, float damage, float speed, int attackTicks) {
    private static final float[] LOWER_HEALTH = {8, 12, 12, 10, 16, 18, 8, 14, 10}, LOWER_ARMOR = {1, 3, 3, 2, 5, 6, 2, 4, 2};
    private static final float[] TORSO_HEALTH = {12, 18, 18, 16, 24, 28, 14, 22, 14}, TORSO_ARMOR = {2, 4, 4, 3, 6, 7, 3, 5, 3};
    private static final float[] ARMS_DAMAGE = {4, 6, 6, 7, 8, 9, 5, 7, 4};
    private static final int[] ARMS_TICKS = {20, 26, 18, 16, 24, 30, 20, 22, 20};
    private static final float[] LEGS_SPEED = {0.27f, 0.24f, 0.29f, 0.30f, 0.25f, 0.22f, 0.28f, 0.27f, 0.28f};
    /** how much a heavy lower body or torso slows the golem */
    private static final float[] WEIGHT = {0, 0.015f, 0.005f, 0, 0.02f, 0.03f, 0.01f, 0.015f, 0.005f};
    /** the core: how fast the whole golem is (moving and attacking) */
    private static final float[] CORE_SPEED = {1.0f, 1.1f, 1.15f, 1.2f, 1.1f, 1.0f, 1.1f, 1.15f, 1.0f};

    public static GolemStats of(PartMaterial lower, PartMaterial torso, PartMaterial arms, PartMaterial legs, @Nullable PartMaterial core) {
        float coreSpeed = core == null ? 1 : CORE_SPEED[core.ordinal()];
        float speed = (LEGS_SPEED[legs.ordinal()] - WEIGHT[lower.ordinal()] - WEIGHT[torso.ordinal()]) * coreSpeed;
        return new GolemStats(LOWER_HEALTH[lower.ordinal()] + TORSO_HEALTH[torso.ordinal()], LOWER_ARMOR[lower.ordinal()] + TORSO_ARMOR[torso.ordinal()],
                ARMS_DAMAGE[arms.ordinal()], speed, Math.round(ARMS_TICKS[arms.ordinal()] / coreSpeed));
    }

    /** which material a block counts as in the golem workshop: logs and planks are wood, stone and cobblestone are stone */
    @Nullable
    public static PartMaterial blockMaterial(ItemStack s) {
        if (s.is(ItemTags.LOGS)) return PartMaterial.WOOD;
        for (com.craftsmithing.forge.Metal m : com.craftsmithing.forge.Metal.values()) if (s.is(m.block())) return PartMaterial.ofMetal(m);
        PartMaterial m = PartMaterial.of(s);
        return m == PartMaterial.HORN ? null : m; // golems are built from blocks, not horns
    }
}
