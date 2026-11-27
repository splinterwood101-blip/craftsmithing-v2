package com.craftsmithing.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Talks to Curios. Only ever loaded when Curios is installed (see Quivers.curios). */
public final class CuriosCompat {
    /** the real item stacks in the entity's curio slots that match (changing them changes what's worn) */
    public static List<ItemStack> find(LivingEntity e, Predicate<ItemStack> test) {
        List<ItemStack> out = new ArrayList<>();
        CuriosApi.getCuriosInventory(e).ifPresent(h -> {
            for (SlotResult r : h.findCurios(test)) out.add(r.stack());
        });
        return out;
    }

    private CuriosCompat() {}
}
