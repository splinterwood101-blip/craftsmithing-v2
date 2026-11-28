package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.PartItem;
import com.craftsmithing.item.SummonStaffItem;
import com.craftsmithing.part.MinionParts;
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
 * The summoning altar's bind tab: a summon staff plus a mind, foundation and limbs gives back the staff with that
 * Material Man bound to it (replacing any minion it had before).
 */
public class AltarBindMenu extends AbstractContainerMenu {
    public static final int STAFF = 0, MIND = 1, FOUNDATION = 2, LIMBS = 3, RESULT = 4, INV_START = 5, INV_END = 41;
    private final ContainerLevelAccess access;
    private final ResultContainer result = new ResultContainer();
    private final Container input = new SimpleContainer(4) {
        @Override public void setChanged() { super.setChanged(); slotsChanged(this); }
    };

    public AltarBindMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public AltarBindMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModRegistry.ALTAR_BIND_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(input, STAFF, 12, 35) {
            @Override public boolean mayPlace(ItemStack s) { return s.getItem() instanceof SummonStaffItem; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(part(MIND, 40, 17, ModRegistry.MINION_MIND.get()));
        addSlot(part(FOUNDATION, 40, 35, ModRegistry.MINION_FOUNDATION.get()));
        addSlot(part(LIMBS, 40, 53, ModRegistry.MINION_LIMBS.get()));
        addSlot(new Slot(result, 0, 89, 35) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public void onTake(Player p, ItemStack s) {
                for (int i = 0; i < 4; i++) input.removeItem(i, 1);
                setupResult();
                super.onTake(p, s);
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    private Slot part(int i, int x, int y, Item item) {
        return new Slot(input, i, x, y) { @Override public boolean mayPlace(ItemStack s) { return s.is(item); } };
    }

    public ContainerLevelAccess access() { return access; }

    public ItemStack resultStack() { return result.getItem(0); }

    public ItemStack staffStack() { return input.getItem(STAFF); }

    @Override
    public void slotsChanged(Container c) {
        if (c == input) setupResult();
        super.slotsChanged(c);
    }

    private void setupResult() {
        ItemStack staff = input.getItem(STAFF), m = input.getItem(MIND), f = input.getItem(FOUNDATION), l = input.getItem(LIMBS);
        ItemStack out = ItemStack.EMPTY;
        if (!staff.isEmpty() && !m.isEmpty() && !f.isEmpty() && !l.isEmpty()) {
            out = staff.copyWithCount(1);
            out.set(ModRegistry.MINION.get(), new MinionParts(PartItem.material(m).id, PartItem.material(f).id, PartItem.material(l).id));
        }
        result.setItem(0, out);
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
        } else if (s.getItem() instanceof SummonStaffItem) {
            if (!moveItemStackTo(s, STAFF, STAFF + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.MINION_MIND.get())) {
            if (!moveItemStackTo(s, MIND, MIND + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.MINION_FOUNDATION.get())) {
            if (!moveItemStackTo(s, FOUNDATION, FOUNDATION + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.MINION_LIMBS.get())) {
            if (!moveItemStackTo(s, LIMBS, LIMBS + 1, false)) return ItemStack.EMPTY;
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
    public boolean stillValid(Player player) { return stillValid(access, player, ModRegistry.SUMMONING_ALTAR.get()); }
}
