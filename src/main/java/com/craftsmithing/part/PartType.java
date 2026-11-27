package com.craftsmithing.part;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.PartItem;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** The parts stations can make, and how much material each one takes. */
public enum PartType {
    SWORD_BLADE("sword_blade", 3, false, () -> ModRegistry.SWORD_BLADE.get()),
    SWORD_HILT("sword_hilt", 2, false, () -> ModRegistry.SWORD_HILT.get()),
    PICKAXE_HEAD("pickaxe_head", 3, false, () -> ModRegistry.PICKAXE_HEAD.get()),
    TOOL_BINDING("tool_binding", 1, false, () -> ModRegistry.TOOL_BINDING.get()),
    TOOL_ROD("tool_rod", 1, false, () -> ModRegistry.TOOL_ROD.get()),
    BOW_LIMBS("bow_limbs", 3, false, () -> ModRegistry.BOW_LIMBS.get()),
    /** made from string or wool instead of wood or stone */
    BOW_STRING("bow_string", 2, true, () -> ModRegistry.BOW_STRING.get());

    public final String id;
    public final int cost;
    /** true if this part is made from string/wool (see StringMaterial) rather than wood/stone */
    public final boolean stringPart;
    private final Supplier<PartItem> item;

    PartType(String id, int cost, boolean stringPart, Supplier<PartItem> item) { this.id = id; this.cost = cost; this.stringPart = stringPart; this.item = item; }

    public PartItem item() { return item.get(); }

    public ItemStack make(PartMaterial material) { return make(material.id); }

    public ItemStack make(String materialId) {
        ItemStack s = new ItemStack(item());
        s.set(ModRegistry.MATERIAL.get(), materialId);
        return s;
    }

    /** the material id this part would be made of from the given item, or null if it can't be */
    public String materialFrom(ItemStack s) {
        if (stringPart) return StringMaterial.of(s);
        PartMaterial m = PartMaterial.of(s);
        return m == null ? null : m.id;
    }
}
