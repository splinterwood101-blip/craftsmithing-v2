package com.craftsmithing.combat;

import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Lurker horn shrugs off explosions: a dropped item with any horn part in it isn't hurt or thrown by a blast. */
public final class HornProof {
    public static boolean hasHorn(ItemStack s) {
        for (TypedDataComponent<?> c : s.getComponents()) {
            Object v = c.value();
            // part materials are stored as ids ("horn"), alone or in records like SwordParts[blade=horn, ...]
            if (v instanceof String str ? str.equals("horn") : v.toString().contains("=horn")) return true;
        }
        return false;
    }

    public static void explode(ExplosionEvent.Detonate e) {
        e.getAffectedEntities().removeIf(en -> en instanceof ItemEntity it && hasHorn(it.getItem()));
    }

    private HornProof() {}
}
