package com.craftsmithing.bonding;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.entity.LesserGolem;
import com.craftsmithing.entity.MaterialMan;
import com.craftsmithing.item.SummonStaffItem;
import com.craftsmithing.net.Packets;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Treat Time at the bounding station: the minion sits on its seat and asks for a treat (a Material Man wants food, a
 * golem wants materials). Pick the matching one of three before it gets impatient. Treats are used up, right or wrong.
 * A right one earns XP: on the summon staff for a Material Man, on the core for a golem.
 */
public final class Bonding {
    public static final List<Item> FOODS = List.of(Items.BREAD, Items.APPLE, Items.CARROT, Items.COOKIE, Items.BAKED_POTATO);
    public static final List<Item> MATERIALS = List.of(Items.COBBLESTONE, Items.OAK_PLANKS, Items.COAL, Items.IRON_NUGGET, Items.FLINT);
    public static final int ROUND_COST = 2, MISS_COST = 10;

    public static List<Item> treats(TamableAnimal minion) { return minion instanceof LesserGolem ? MATERIALS : FOODS; }

    /** whether a stack counts as this treat (any planks count as planks) */
    public static boolean matches(Item treat, ItemStack s) {
        return treat == Items.OAK_PLANKS ? s.is(ItemTags.PLANKS) : s.is(treat);
    }

    public static int count(Player p, Item treat) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (matches(treat, s)) n += s.getCount(); }
        return n;
    }

    /** takes one of the treat from the player's inventory; false if they have none */
    public static boolean take(Player p, Item treat) {
        if (p.getAbilities().instabuild) return true;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (matches(treat, s)) { s.shrink(1); return true; }
        }
        return false;
    }

    /** what earns the XP: the golem's core, or the player's bound summon staff (the one in hand first) */
    public static int reward(Player p, TamableAnimal minion) {
        if (minion instanceof LesserGolem g) return g.addCoreXp(1);
        ItemStack staff = staff(p);
        if (staff.isEmpty()) return -1;
        int xp = staff.getOrDefault(ModRegistry.TRAINING_XP.get(), 0) + 1;
        staff.set(ModRegistry.TRAINING_XP.get(), xp);
        return xp;
    }

    public static ItemStack staff(Player p) {
        if (p.getMainHandItem().getItem() instanceof SummonStaffItem && SummonStaffItem.minion(p.getMainHandItem()) != null) return p.getMainHandItem();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof SummonStaffItem && SummonStaffItem.minion(s) != null) return s;
        }
        return ItemStack.EMPTY;
    }

    public static Component name(TamableAnimal minion) {
        return minion instanceof MaterialMan ? Component.translatable("entity.craftsmithing.material_man") : Component.translatable("entity.craftsmithing.lesser_golem");
    }

    public static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.craftsmithing.bonding." + key, args), true);
    }

    public static void minionSays(Player p, TamableAnimal minion, String key) {
        p.displayClientMessage(Component.translatable("message.craftsmithing.bonding.speaks", name(minion),
                Component.translatable("message.craftsmithing.bonding." + key)).withStyle(ChatFormatting.GOLD), false);
    }

    /** tells the player's screen what's going on (phase 0 closes it) */
    public static void send(Player p, int phase, int wanted, int[] options, int ticks, boolean golem) {
        if (p instanceof ServerPlayer sp)
            PacketDistributor.sendToPlayer(sp, new Packets.BondState(phase, wanted, options[0], options[1], options[2], ticks, golem));
    }

    /** server: which bounding station each player is playing at */
    public static final java.util.Map<java.util.UUID, net.minecraft.core.BlockPos> SESSIONS = new java.util.HashMap<>();

    @org.jetbrains.annotations.Nullable
    public static com.craftsmithing.block.BoundingStationBlock.Entity station(Player p) {
        net.minecraft.core.BlockPos at = SESSIONS.get(p.getUUID());
        if (at != null && p.level().getBlockEntity(at) instanceof com.craftsmithing.block.BoundingStationBlock.Entity be && p.getUUID().equals(be.player)) return be;
        SESSIONS.remove(p.getUUID());
        return null;
    }

    private Bonding() {}
}
