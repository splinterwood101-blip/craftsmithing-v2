package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.ConceptItem;
import com.craftsmithing.spell.Concept;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;

/**
 * The concept research station. Put the materials in (earth: 10 dirt + 10 stone, rot: 20 rotten flesh), press
 * Research, and play "steady the thought". The materials are used up whatever the result; how well you held the
 * thought sets the concept's rank: unclear, clear or focused.
 */
public class ResearchMenu extends AbstractContainerMenu {
    public static final int INV_START = 2, INV_END = 38;
    /** the mini game lasts this long; the server won't take a result sooner */
    public static final int GAME_TICKS = 15 * 20;
    private final ContainerLevelAccess access;
    private final Container input = new SimpleContainer(2);
    private final Player player;
    @Nullable public Concept pending;
    private long startedAt;

    public ResearchMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public ResearchMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModRegistry.RESEARCH_MENU.get(), id);
        this.access = access;
        this.player = inv.player;
        for (int i = 0; i < 2; i++) addSlot(new Slot(input, i, 35 + i * 18, 52) {
            @Override public boolean mayPlace(ItemStack s) { return material(s); }
            @Override public boolean mayPickup(Player p) { return pending == null; }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    public static boolean material(ItemStack s) { return s.is(Items.DIRT) || s.is(Items.STONE) || s.is(Items.COBBLESTONE) || s.is(Items.ROTTEN_FLESH); }

    private int count(java.util.function.Predicate<ItemStack> p) {
        int n = 0;
        for (int i = 0; i < 2; i++) if (p.test(input.getItem(i))) n += input.getItem(i).getCount();
        return n;
    }

    private static boolean stone(ItemStack s) { return s.is(Items.STONE) || s.is(Items.COBBLESTONE); }

    public boolean canResearch(Concept c) {
        return switch (c) {
            case EARTH -> count(s -> s.is(Items.DIRT)) >= 10 && count(ResearchMenu::stone) >= 10;
            case ROT -> count(s -> s.is(Items.ROTTEN_FLESH)) >= 20;
            default -> false;
        };
    }

    private void take(java.util.function.Predicate<ItemStack> p, int n) {
        for (int i = 0; i < 2 && n > 0; i++) if (p.test(input.getItem(i))) { int k = Math.min(n, input.getItem(i).getCount()); input.removeItem(i, k); n -= k; }
    }

    /** button 0: research earth, 1: research rot. The materials go now, whatever happens next. */
    @Override
    public boolean clickMenuButton(Player p, int id) {
        Concept c = id == 0 ? Concept.EARTH : id == 1 ? Concept.ROT : null;
        if (c == null || pending != null || !canResearch(c)) return false;
        if (c == Concept.EARTH) { take(s -> s.is(Items.DIRT), 10); take(ResearchMenu::stone, 10); }
        else take(s -> s.is(Items.ROTTEN_FLESH), 20);
        pending = c;
        startedAt = p.level().getGameTime();
        broadcastChanges();
        return true;
    }

    /** the mini game's result: the share of the time the thought was held (0..1) */
    public void finish(float held) {
        if (pending == null || player.level().getGameTime() - startedAt < GAME_TICKS - 20) return;
        int rank = held >= 0.8f ? 2 : held >= 0.5f ? 1 : 0;
        ItemStack out = ConceptItem.make(pending, rank);
        if (!player.getInventory().add(out)) player.drop(out, false);
        player.displayClientMessage(Component.translatable("message.craftsmithing.research.done", Component.translatable("concept.craftsmithing." + pending.id), Concept.rankName(rank))
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        player.level().playSound(null, player.blockPosition(), rank == 2 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.2f);
        pending = null;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < INV_START) { if (!moveItemStackTo(s, INV_START, INV_END, true)) return ItemStack.EMPTY; }
        else if (material(s)) { if (!moveItemStackTo(s, 0, INV_START, false)) return ItemStack.EMPTY; }
        else if (index < INV_END - 9) { if (!moveItemStackTo(s, INV_END - 9, INV_END, false)) return ItemStack.EMPTY; }
        else if (!moveItemStackTo(s, INV_START, INV_END - 9, false)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        if (s.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, s);
        return copy;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        access.execute((level, pos) -> clearContainer(p, input)); // leaving mid-research: the materials are already gone
    }

    @Override
    public boolean stillValid(Player p) { return stillValid(access, p, ModRegistry.CONCEPT_RESEARCH_STATION.get()); }
}
