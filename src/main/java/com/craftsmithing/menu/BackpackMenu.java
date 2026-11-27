package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.BackpackItem;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The open backpack: 3 rows of 9, saved back into the backpack item. The backpack itself can't be moved while open. */
public class BackpackMenu extends AbstractContainerMenu {
    public static final int SIZE = 27;
    private final InteractionHand hand;
    private final Player player;
    private final int lockedSlot;
    private final SimpleContainer items = new SimpleContainer(SIZE) {
        @Override public void setChanged() { super.setChanged(); save(); }
    };

    public BackpackMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv, buf.readEnum(InteractionHand.class)); }

    public BackpackMenu(int id, Inventory inv, InteractionHand hand) {
        super(ModRegistry.BACKPACK_MENU.get(), id);
        this.hand = hand;
        this.player = inv.player;
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        backpack().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(list);
        for (int i = 0; i < SIZE; i++) items.setItem(i, list.get(i));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++)
            addSlot(new Slot(items, c + r * 9, 8 + c * 18, 18 + r * 18) {
                @Override public boolean mayPlace(ItemStack s) { return s.getItem().canFitInsideContainerItems(); }
            });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 85 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 143));
        lockedSlot = hand == InteractionHand.MAIN_HAND ? SIZE + 27 + inv.selected : -1;
    }

    private ItemStack backpack() { return player.getItemInHand(hand); }

    private void save() {
        if (player.level().isClientSide) return;
        ItemStack bp = backpack();
        if (!(bp.getItem() instanceof BackpackItem)) return;
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int i = 0; i < SIZE; i++) list.set(i, items.getItem(i));
        bp.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player p) {
        if (slot == lockedSlot) return;
        if (type == ClickType.SWAP && (hand == InteractionHand.MAIN_HAND ? button == p.getInventory().selected : button == 40)) return;
        super.clicked(slot, button, type, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || index == lockedSlot) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < SIZE) {
            if (!moveItemStackTo(s, SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!s.getItem().canFitInsideContainerItems() || !moveItemStackTo(s, 0, SIZE, false)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player p) { super.removed(p); save(); }

    @Override
    public boolean stillValid(Player p) { return backpack().getItem() instanceof BackpackItem; }

    @Override
    public void slotsChanged(Container c) { super.slotsChanged(c); }
}
