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
    AXE_HEAD("axe_head", 3, false, () -> ModRegistry.AXE_HEAD.get()),
    SHOVEL_HEAD("shovel_head", 1, false, () -> ModRegistry.SHOVEL_HEAD.get()),
    HOE_HEAD("hoe_head", 2, false, () -> ModRegistry.HOE_HEAD.get()),
    TOOL_BINDING("tool_binding", 1, false, () -> ModRegistry.TOOL_BINDING.get()),
    TOOL_ROD("tool_rod", 1, false, () -> ModRegistry.TOOL_ROD.get()),
    BOW_LIMBS("bow_limbs", 3, false, () -> ModRegistry.BOW_LIMBS.get()),
    /** made from string or wool instead of wood or stone */
    BOW_STRING("bow_string", 2, true, () -> ModRegistry.BOW_STRING.get()),
    STAFF_FOCUS_HOLDER("staff_focus_holder", 3, false, () -> ModRegistry.STAFF_FOCUS_HOLDER.get()),
    STAFF_FOCUS("staff_focus", 2, false, () -> ModRegistry.STAFF_FOCUS.get()),
    MINION_MIND("minion_mind", 2, false, () -> ModRegistry.MINION_MIND.get()),
    MINION_FOUNDATION("minion_foundation", 3, false, () -> ModRegistry.MINION_FOUNDATION.get()),
    MINION_LIMBS("minion_limbs", 3, false, () -> ModRegistry.MINION_LIMBS.get()),
    SMALL_GOLEM_CORE("small_golem_core", 4, false, () -> ModRegistry.SMALL_GOLEM_CORE.get()),
    REPAIR_HAMMER_HEAD("repair_hammer_head", 3, false, () -> ModRegistry.REPAIR_HAMMER_HEAD.get()),
    GLOVE_CORE("glove_core", 2, false, () -> ModRegistry.GLOVE_CORE.get()),
    GLOVE_FRAME("glove_frame", 2, false, () -> ModRegistry.GLOVE_FRAME.get()),
    GLOVE_COVER("glove_cover", 2, false, () -> ModRegistry.GLOVE_COVER.get()),
    /** spell bases are made from paper */
    BOLT_BASE("bolt_base", 1, false, () -> ModRegistry.BOLT_BASE.get(), true),
    BLAST_BASE("blast_base", 2, false, () -> ModRegistry.BLAST_BASE.get(), true),
    /** grenades are thrown away, so their parts come two at a time */
    /** the demolitionist's sledgehammer head: big, so it costs 6 */
    SLEDGEHAMMER_HEAD("sledgehammer_head", 6, false, () -> ModRegistry.SLEDGEHAMMER_HEAD.get()),
    /** the alchemist's cane hook */
    CANE_GRIP("cane_grip", 2, false, () -> ModRegistry.CANE_GRIP.get()),
    /** the alchemist's spewer: body (middle), fan (top) and tank (bottom) */
    SPEWER_BODY("spewer_body", 4, false, () -> ModRegistry.SPEWER_BODY.get()),
    SPEWER_FAN("spewer_fan", 2, false, () -> ModRegistry.SPEWER_FAN.get()),
    SPEWER_TANK("spewer_tank", 3, false, () -> ModRegistry.SPEWER_TANK.get()),
    GRENADE_BASE("grenade_base", 1, false, () -> ModRegistry.GRENADE_BASE.get()),
    GRENADE_TRIGGER("grenade_trigger", 1, false, () -> ModRegistry.GRENADE_TRIGGER.get());

    public final String id;
    public final int cost;
    /** true if this part is made from string/wool (see StringMaterial) rather than wood/stone */
    public final boolean stringPart;
    private final Supplier<PartItem> item;

    /** made from paper instead of wood or stone */
    public final boolean paperPart;

    PartType(String id, int cost, boolean stringPart, Supplier<PartItem> item) { this(id, cost, stringPart, item, false); }

    PartType(String id, int cost, boolean stringPart, Supplier<PartItem> item, boolean paperPart) {
        this.id = id; this.cost = cost; this.stringPart = stringPart; this.item = item; this.paperPart = paperPart;
    }

    public PartItem item() { return item.get(); }

    /** ingots of metal it takes to cast at the forge (0: can't be cast, it's string or paper) */
    public int ingots() {
        return switch (this) {
            case HOE_HEAD, SWORD_BLADE, BOW_LIMBS, STAFF_FOCUS, MINION_FOUNDATION, MINION_LIMBS, REPAIR_HAMMER_HEAD, GLOVE_CORE -> 2;
            case SLEDGEHAMMER_HEAD -> 6;
            case CANE_GRIP, SPEWER_FAN -> 2;
            case SPEWER_BODY -> 4;
            case SPEWER_TANK -> 3;
            case PICKAXE_HEAD, AXE_HEAD, SMALL_GOLEM_CORE -> 3;
            case SHOVEL_HEAD, SWORD_HILT, TOOL_BINDING, TOOL_ROD, STAFF_FOCUS_HOLDER, MINION_MIND, GLOVE_FRAME, GLOVE_COVER, GRENADE_BASE, GRENADE_TRIGGER -> 1;
            case BOW_STRING, BOLT_BASE, BLAST_BASE -> 0;
        };
    }

    /** how many one craft makes (grenade parts: two, since grenades are used up) */
    public int makes() { return this == GRENADE_BASE || this == GRENADE_TRIGGER ? 2 : 1; }

    public ItemStack make(PartMaterial material) { return make(material.id); }

    public ItemStack make(String materialId) {
        ItemStack s = new ItemStack(item(), makes());
        s.set(ModRegistry.MATERIAL.get(), materialId);
        return s;
    }

    /** the material id this part would be made of from the given item, or null if it can't be */
    public String materialFrom(ItemStack s) {
        if (stringPart) return StringMaterial.of(s);
        if (paperPart) return s.is(net.minecraft.world.item.Items.PAPER) ? "paper" : null;
        PartMaterial m = PartMaterial.of(s);
        return m == null ? null : m.id;
    }
}
