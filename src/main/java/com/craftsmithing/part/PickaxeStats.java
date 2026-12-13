package com.craftsmithing.part;

/** A finished pickaxe's numbers. The head decides what it can mine and how fast; every part adds durability. */
public record PickaxeStats(float damage, float speed, int durability, float miningSpeed, PartMaterial tier) {
    public static PickaxeStats of(PartMaterial head, PartMaterial binding, PartMaterial rod) {
        return of(com.craftsmithing.item.ToolKind.PICKAXE, head, binding, rod);
    }

    /**
     * Axes hit hard but slowly, shovels a little harder than pickaxes, hoes barely at all but swing faster the better
     * the head (like vanilla's).
     */
    public static PickaxeStats of(com.craftsmithing.item.ToolKind kind, PartMaterial head, PartMaterial binding, PartMaterial rod) {
        float base = head.pickDamage * 0.6f + binding.pickDamage * 0.2f + rod.pickDamage * 0.2f;
        int dur = Math.round(head.durability * 0.5f + binding.durability * 0.25f + rod.durability * 0.25f);
        float dmg, speed;
        switch (kind) {
            case AXE -> { dmg = base * 1.6f + 2f; speed = head == PartMaterial.LEAD ? 0.8f : 0.9f; }
            case SHOVEL -> { dmg = base + 0.5f; speed = 1.0f; }
            case HOE -> { dmg = 1f; speed = 1.0f + head.grade(); }
            case SLEDGEHAMMER -> { dmg = base * 2f; speed = 0.6f; dur = Math.round(dur * 1.5f); }
            default -> { dmg = base; speed = 1.2f; }
        }
        return new PickaxeStats(Math.round(dmg * 10) / 10f, speed, dur, head.tier.getSpeed(), head);
    }
}
