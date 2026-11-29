package com.craftsmithing.part;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * A lesser golem's numbers. Each body part is one block of wood or stone; stone is heavier, so it's tougher or hits
 * harder but slows the golem down. The core sets how fast the whole golem moves and attacks.
 * Arrays are indexed by material: [wood, stone].
 */
public record GolemStats(float health, float armor, float damage, float speed, int attackTicks) {
    private static final float[] LOWER_HEALTH = {8, 12}, LOWER_ARMOR = {1, 3};
    private static final float[] TORSO_HEALTH = {12, 18}, TORSO_ARMOR = {2, 4};
    private static final float[] ARMS_DAMAGE = {4, 6};
    private static final int[] ARMS_TICKS = {20, 26};
    private static final float[] LEGS_SPEED = {0.27f, 0.24f};
    /** how much a heavy lower body or torso slows the golem */
    private static final float[] WEIGHT = {0, 0.015f};
    /** the core: how fast the whole golem is (moving and attacking) */
    private static final float[] CORE_SPEED = {1.0f, 1.1f};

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
        return PartMaterial.of(s);
    }
}
