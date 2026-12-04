package com.craftsmithing.part;

/** Works out a finished sword's numbers from its three parts. The blade matters most. */
public record SwordStats(float damage, float speed, int durability) {
    public static final float BLADE = 0.6f, HILT = 0.2f, GRIP = 0.2f;

    public static SwordStats of(PartMaterial blade, PartMaterial hilt, PartMaterial grip) {
        float dmg = blade.damage * BLADE + hilt.damage * HILT + grip.damage * GRIP;
        int dur = Math.round(blade.durability * 0.5f + hilt.durability * 0.25f + grip.durability * 0.25f);
        float speed = blade.swordSpeed() * BLADE + hilt.swordSpeed() * HILT + grip.swordSpeed() * GRIP;
        return new SwordStats(Math.round(dmg * 10) / 10f, Math.round(speed * 100) / 100f, dur);
    }
}
