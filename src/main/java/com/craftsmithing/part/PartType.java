package com.craftsmithing.part;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.PartItem;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** The parts stations can make, and how much material each one takes. */
public enum PartType {
    SWORD_BLADE("sword_blade", 3, () -> ModRegistry.SWORD_BLADE.get()),
    SWORD_HILT("sword_hilt", 2, () -> ModRegistry.SWORD_HILT.get()),
    PICKAXE_HEAD("pickaxe_head", 3, () -> ModRegistry.PICKAXE_HEAD.get()),
    TOOL_BINDING("tool_binding", 1, () -> ModRegistry.TOOL_BINDING.get()),
    TOOL_ROD("tool_rod", 1, () -> ModRegistry.TOOL_ROD.get());

    public final String id;
    public final int cost;
    private final Supplier<PartItem> item;

    PartType(String id, int cost, Supplier<PartItem> item) { this.id = id; this.cost = cost; this.item = item; }

    public PartItem item() { return item.get(); }

    public ItemStack make(PartMaterial material) {
        ItemStack s = new ItemStack(item());
        s.set(ModRegistry.MATERIAL.get(), material.id);
        return s;
    }
}
