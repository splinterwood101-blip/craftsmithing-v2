package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.SpellPageItem;
import com.craftsmithing.spell.Spell;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** The spell station: a spell base + a concept makes a spell page (using up one of each). With no concept the spell is plain (purple). */
public class SpellStationMenu extends AbstractContainerMenu {
    public static final int BASE = 0, CONCEPT = 1, RESULT = 2, INV_START = 3, INV_END = 39;
    private final ContainerLevelAccess access;
    private final Container input = new SimpleContainer(2) {
        @Override public void setChanged() { super.setChanged(); slotsChanged(this); }
    };
    private final ResultContainer result = new ResultContainer();

    public SpellStationMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public SpellStationMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModRegistry.SPELL_STATION_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(input, 0, 44, 26) { @Override public boolean mayPlace(ItemStack s) { return spellOf(s) != null; } });
        addSlot(new Slot(input, 1, 44, 46) { @Override public boolean mayPlace(ItemStack s) { return s.getItem() instanceof com.craftsmithing.item.ConceptItem; } });
        addSlot(new Slot(result, 0, 116, 36) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public void onTake(Player p, ItemStack s) {
                input.removeItem(0, 1);
                if (input.getItem(1).getItem() instanceof com.craftsmithing.item.ConceptItem) input.removeItem(1, 1); // one concept powers one spell
                setupResult();
                super.onTake(p, s);
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    @Nullable
    public static Spell spellOf(ItemStack s) {
        for (Spell sp : Spell.values()) if (s.is(sp.base())) return sp;
        return null;
    }

    @Override
    public void slotsChanged(Container c) {
        if (c == input) setupResult();
        super.slotsChanged(c);
    }

    private void setupResult() {
        Spell sp = spellOf(input.getItem(0));
        ItemStack c = input.getItem(1);
        result.setItem(0, sp == null ? ItemStack.EMPTY : c.getItem() instanceof com.craftsmithing.item.ConceptItem ci
                ? SpellPageItem.make(sp, ci.concept.id, com.craftsmithing.item.ConceptItem.rank(c)) : SpellPageItem.make(sp, "none"));
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index == RESULT) {
            // make as many as there are bases
            while (slot.hasItem()) {
                ItemStack one = slot.getItem().copy();
                if (!moveItemStackTo(one, INV_START, INV_END, true)) break;
                slot.onTake(player, one);
            }
            return ItemStack.EMPTY;
        } else if (index < INV_START) {
            if (!moveItemStackTo(s, INV_START, INV_END, false)) return ItemStack.EMPTY;
        } else if (s.getItem() instanceof com.craftsmithing.item.ConceptItem) {
            if (!moveItemStackTo(s, CONCEPT, CONCEPT + 1, false)) return ItemStack.EMPTY;
        } else if (spellOf(s) != null) {
            if (!moveItemStackTo(s, BASE, BASE + 1, false)) return ItemStack.EMPTY;
        } else if (index < INV_END - 9) {
            if (!moveItemStackTo(s, INV_END - 9, INV_END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(s, INV_START, INV_END - 9, false)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        if (s.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, s);
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        result.removeItemNoUpdate(0);
        access.execute((level, pos) -> clearContainer(player, input));
    }

    @Override
    public boolean stillValid(Player player) { return stillValid(access, player, ModRegistry.SPELL_STATION.get()); }
}
