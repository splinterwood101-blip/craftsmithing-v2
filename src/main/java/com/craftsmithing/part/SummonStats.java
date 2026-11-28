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
        float dmg = holder == PartMaterial.STONE ? 4f : 3f;
        int summon = focus == PartMaterial.STONE ? 30 : 40;
        float bonus = focus == PartMaterial.STONE ? 0.15f : 0f;
        return new Staff(dmg, summon, bonus, Math.round(grip.durability * 2.5f));
    }

    public static Minion minion(PartMaterial mind, PartMaterial foundation, PartMaterial limbs, float damageBonus) {
        boolean m = mind == PartMaterial.STONE, f = foundation == PartMaterial.STONE, l = limbs == PartMaterial.STONE;
        float health = (f ? 20 : 14) + (l ? 6 : 4);
        float armor = f ? 4 : 2;
        float damage = (l ? 4f : 3f) * (1 + damageBonus);
        float speed = l ? 0.32f : 0.30f;
        int attack = m ? 15 : 20;
        int seconds = (m ? 20 : 15) + (f ? 20 : 15) + (l ? 20 : 15) - (m ? 20 : 10);
        return new Minion(health, armor, damage, speed, attack, Math.max(10, seconds) * 20);
    }

    private SummonStats() {}
}
