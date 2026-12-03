package com.craftsmithing.spell;

import com.craftsmithing.ModRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** The spells. A spell page is a base (made from paper) put through the spell station with a concept. */
public enum Spell {
    /** a weak projectile */
    BOLT("bolt", 5, () -> ModRegistry.BOLT_BASE.get(), () -> ModRegistry.BOLT_SPELL.get()),
    /** a heavy, wide, short-range hit in front of you */
    BLAST("blast", 20, () -> ModRegistry.BLAST_BASE.get(), () -> ModRegistry.BLAST_SPELL.get());

    public final String id;
    public final int mana;
    private final Supplier<Item> base, page;

    Spell(String id, int mana, Supplier<Item> base, Supplier<Item> page) { this.id = id; this.mana = mana; this.base = base; this.page = page; }

    public Item base() { return base.get(); }
    public Item page() { return page.get(); }

    public Component displayName(String concept) {
        Component name = Component.translatable("spell.craftsmithing." + id);
        return "none".equals(concept) ? name : Component.translatable("spell.craftsmithing.with_concept", Component.translatable("concept.craftsmithing." + concept), name);
    }

    @Nullable
    public static Spell byId(String id) {
        for (Spell s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    /** a glove slot holds "spell:concept:rank", or "" when empty */
    @Nullable
    public static Spell ofSlot(String slot) { return slot == null || slot.isEmpty() ? null : byId(slot.split(":")[0]); }

    public static String conceptOfSlot(String slot) { String[] p = slot.split(":"); return p.length > 1 ? p[1] : "none"; }

    public static int rankOfSlot(String slot) {
        String[] p = slot.split(":");
        try { return p.length > 2 ? Integer.parseInt(p[2]) : 1; } catch (NumberFormatException e) { return 1; }
    }
}
