package com.craftsmithing.part;

/**
 * The summoner's numbers.
 *
 * Summon staff (holder, focus, grip): the focus sets how long each summon takes and adds a damage bonus to minions;
 * the holder sets how hard the staff hits; the grip (a tool rod) sets durability.
 *
 * Material Man (mind, foundation, limbs): the foundation gives health and armor; the limbs give damage, walking speed
 * and a little health; the mind sets how fast he attacks. His respawn cooldown adds up all three parts, then the mind
 * takes some off (all stone: 20 + 20 + 20 - 20 = 40 seconds).
 */
public final class SummonStats {
    public record Staff(float damage, int summonTicks, float minionDamageBonus, int durability) {}

    public record Minion(float health, float armor, float damage, float speed, int attackTicks, int respawnTicks) {}

    public static Staff staff(PartMaterial holder, PartMaterial focus, PartMaterial grip) {
        float dmg = 3f + holder.grade();
        int summon = focus == PartMaterial.GOLD ? 20 : Math.max(20, 40 - 10 * focus.grade());
        float bonus = 0.15f * focus.grade() + (focus == PartMaterial.GOLD ? 0.3f : 0f);   // gold: good for magic
        return new Staff(dmg, summon, bonus, Math.round(grip.durability * 2.5f));
    }

    public static Minion minion(PartMaterial mind, PartMaterial foundation, PartMaterial limbs, float damageBonus) {
        int m = mind.grade(), f = foundation.grade(), l = limbs.grade();
        float health = 14 + 6 * f + 4 + 2 * l;
        float armor = 2 + 2 * f;
        float damage = (3f + l) * (1 + damageBonus);
        float speed = 0.30f + 0.02f * l - (limbs == PartMaterial.LEAD ? 0.04f : 0) + (limbs == PartMaterial.TIN || limbs == PartMaterial.COPPER ? 0.02f : 0);
        int attack = Math.max(8, 20 - 5 * m - (mind == PartMaterial.TIN || mind == PartMaterial.COPPER ? 2 : 0));
        int seconds = (15 + 5 * m) + (15 + 5 * f) + (15 + 5 * l) - (10 + 10 * m);
        return new Minion(health, armor, damage, speed, attack, Math.max(10, seconds) * 20);
    }

    private SummonStats() {}
}
