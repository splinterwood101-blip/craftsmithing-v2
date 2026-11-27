package com.craftsmithing.part;

/** A finished pickaxe's numbers. The head decides what it can mine and how fast; every part adds durability. */
public record PickaxeStats(float damage, float speed, int durability, float miningSpeed, PartMaterial tier) {
    public static PickaxeStats of(PartMaterial head, PartMaterial binding, PartMaterial rod) {
        float dmg = head.pickDamage * 0.6f + binding.pickDamage * 0.2f + rod.pickDamage * 0.2f;
        int dur = Math.round(head.durability * 0.5f + binding.durability * 0.25f + rod.durability * 0.25f);
        return new PickaxeStats(Math.round(dmg * 10) / 10f, 1.2f, dur, head.tier.getSpeed(), head);
    }
}
