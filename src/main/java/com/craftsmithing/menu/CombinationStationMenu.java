package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.CraftedSwordItem;
import com.craftsmithing.item.PartItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Combination station: a blade, a hilt and a grip (tool rod) go in, in any mix of materials, and a finished sword
 * comes out. The menu shows the sword's stats before you take it.
 */
public class CombinationStationMenu extends AbstractContainerMenu {
    public static final int BLADE = 0, HILT = 1, GRIP = 2, RESULT = 3, INV_START = 4, INV_END = 40;
    private final ContainerLevelAccess access;
    private final ResultContainer result = new ResultContainer();
    private final Container input = new SimpleContainer(3) {
        @Override public void setChanged() { super.setChanged(); slotsChanged(this); }
    };

    public CombinationStationMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public CombinationStationMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModRegistry.COMBINATION_MENU.get(), id);
        this.access = access;
        addSlot(partSlot(0, 37, 17, ModRegistry.SWORD_BLADE.get()));
        addSlot(partSlot(1, 37, 35, ModRegistry.SWORD_HILT.get()));
        addSlot(partSlot(2, 37, 53, ModRegistry.TOOL_ROD.get()));
        addSlot(new Slot(result, 0, 87, 35) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public void onTake(Player p, ItemStack s) {
                for (int i = 0; i < 3; i++) input.removeItem(i, 1);
                setupResult();
                super.onTake(p, s);
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    private Slot partSlot(int i, int x, int y, Item part) {
        return new Slot(input, i, x, y) {
            @Override public boolean mayPlace(ItemStack s) { return s.is(part); }
        };
    }

    public ItemStack resultStack() { return result.getItem(0); }

    @Override
    public void slotsChanged(Container c) {
        if (c == input) setupResult();
        super.slotsChanged(c);
    }

    private void setupResult() {
        ItemStack b = input.getItem(0), h = input.getItem(1), g = input.getItem(2);
        if (!b.isEmpty() && !h.isEmpty() && !g.isEmpty())
            result.setItem(0, CraftedSwordItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g)));
        else result.setItem(0, ItemStack.EMPTY);
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index == RESULT) {
            if (!moveItemStackTo(s, INV_START, INV_END, true)) return ItemStack.EMPTY;
            slot.onTake(player, copy);
            return copy;
        } else if (index < INV_START) {
            if (!moveItemStackTo(s, INV_START, INV_END, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.SWORD_BLADE.get())) {
            if (!moveItemStackTo(s, BLADE, BLADE + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.SWORD_HILT.get())) {
            if (!moveItemStackTo(s, HILT, HILT + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.TOOL_ROD.get())) {
            if (!moveItemStackTo(s, GRIP, GRIP + 1, false)) return ItemStack.EMPTY;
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
    public boolean stillValid(Player player) { return stillValid(access, player, ModRegistry.COMBINATION_STATION.get()); }
}
