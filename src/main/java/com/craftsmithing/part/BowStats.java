package com.craftsmithing.part;

/**
 * A finished bow's numbers. The limbs decide how hard and how fast it shoots; limbs, grip and string all add durability.
 * power 1.0 shoots like a vanilla bow; drawTicks is how long until it's fully drawn (vanilla 20 = 1 second).
 */
public record BowStats(float power, int drawTicks, int durability) {
    public static final int STRING_DURABILITY = 384;

    public static BowStats of(PartMaterial limbs, PartMaterial grip) {
        int dur = Math.round(limbs.bowDurability * 0.6f + grip.bowDurability * 0.2f + STRING_DURABILITY * 0.2f);
        return new BowStats(limbs.bowPower, limbs.drawTicks, dur);
    }
}
