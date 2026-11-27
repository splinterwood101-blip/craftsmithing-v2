package com.craftsmithing.compat;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.item.QuiverItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lets bows and crossbows (ours and vanilla's) take arrows from a quiver.
 *
 * When the game looks for ammo for a bow, arrows held in your hands still come first; otherwise the first quiver with a
 * matching arrow in it hands over a copy of that stack. The bow then uses up arrows from the copy, and at the end of the
 * tick the same number is taken out of the quiver. (So Infinity and creative mode, which don't use arrows up, cost the
 * quiver nothing either.)
 */
@EventBusSubscriber(modid = Craftsmithing.MODID)
public final class Quivers {
    private record Lent(ItemStack quiver, int slot, int before) {}
    /** copies handed to a bow this tick -> where they came from */
    private static final Map<ItemStack, Lent> LENT = new WeakHashMap<>();

    public static boolean curios() { return ModList.get().isLoaded("curios"); }

    /** every quiver the entity carries: Curios slots first, then the inventory (hands included) */
    public static List<ItemStack> quivers(LivingEntity e) {
        List<ItemStack> out = new ArrayList<>();
        if (curios()) out.addAll(CuriosCompat.find(e, s -> s.getItem() instanceof QuiverItem));
        if (e instanceof Player p)
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.getItem() instanceof QuiverItem) out.add(s);
            }
        return out;
    }

    /** the quiver to show on the player's back: the one in the Curios slot, or without Curios, any carried quiver */
    public static ItemStack worn(LivingEntity e) {
        if (curios()) {
            List<ItemStack> l = CuriosCompat.find(e, s -> s.getItem() instanceof QuiverItem);
            return l.isEmpty() ? ItemStack.EMPTY : l.get(0);
        }
        List<ItemStack> l = quivers(e);
        return l.isEmpty() ? ItemStack.EMPTY : l.get(0);
    }

    @SubscribeEvent
    public static void ammo(LivingGetProjectileEvent e) {
        ItemStack weapon = e.getProjectileWeaponItemStack();
        if (!(weapon.getItem() instanceof ProjectileWeaponItem w)) return;
        LivingEntity who = e.getEntity();
        ItemStack found = e.getProjectileItemStack();
        // arrows held in a hand win, like vanilla
        if (!found.isEmpty() && (found == who.getMainHandItem() || found == who.getOffhandItem())) return;
        for (ItemStack q : quivers(who)) {
            NonNullList<ItemStack> list = QuiverItem.contents(q);
            for (int i = 0; i < list.size(); i++) {
                ItemStack a = list.get(i);
                if (a.isEmpty() || !w.getAllSupportedProjectiles().test(a)) continue;
                ItemStack copy = a.copy();
                if (!who.level().isClientSide) LENT.put(copy, new Lent(q, i, a.getCount()));
                e.setProjectileItemStack(copy);
                return;
            }
        }
    }

    /** take the arrows the bows used out of the quivers they came from */
    @SubscribeEvent
    public static void settle(ServerTickEvent.Post e) {
        if (LENT.isEmpty()) return;
        for (Map.Entry<ItemStack, Lent> en : new ArrayList<>(LENT.entrySet())) {
            int used = en.getValue().before() - en.getKey().getCount();
            if (used <= 0) continue;
            ItemStack q = en.getValue().quiver();
            NonNullList<ItemStack> list = QuiverItem.contents(q);
            ItemStack a = list.get(en.getValue().slot());
            a.shrink(Math.min(used, a.getCount()));
            QuiverItem.setContents(q, list);
        }
        LENT.clear();
    }

    private Quivers() {}
}
