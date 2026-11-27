package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.QuiverItem;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The open quiver: one row of 5 arrow slots (laid out like a hopper), saved back into the quiver. */
public class QuiverMenu extends AbstractContainerMenu {
    public static final int SIZE = QuiverItem.SIZE;
    private final InteractionHand hand;
    private final Player player;
    private final int lockedSlot;
    private final SimpleContainer items = new SimpleContainer(SIZE) {
        @Override public void setChanged() { super.setChanged(); save(); }
    };

    public QuiverMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv, buf.readEnum(InteractionHand.class)); }

    public QuiverMenu(int id, Inventory inv, InteractionHand hand) {
        super(ModRegistry.QUIVER_MENU.get(), id);
        this.hand = hand;
        this.player = inv.player;
        NonNullList<ItemStack> list = QuiverItem.contents(quiver());
        for (int i = 0; i < SIZE; i++) items.setItem(i, list.get(i));
        for (int i = 0; i < SIZE; i++)
            addSlot(new Slot(items, i, 44 + i * 18, 20) {
                @Override public boolean mayPlace(ItemStack s) { return isArrow(s); }
            });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 51 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 109));
        lockedSlot = hand == InteractionHand.MAIN_HAND ? SIZE + 27 + inv.selected : -1;
    }

    public static boolean isArrow(ItemStack s) { return s.is(ItemTags.ARROWS); }

    private ItemStack quiver() { return player.getItemInHand(hand); }

    private void save() {
        if (player.level().isClientSide) return;
        ItemStack q = quiver();
        if (!(q.getItem() instanceof QuiverItem)) return;
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int i = 0; i < SIZE; i++) list.set(i, items.getItem(i));
        QuiverItem.setContents(q, list);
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
        } else if (!isArrow(s) || !moveItemStackTo(s, 0, SIZE, false)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player p) { super.removed(p); save(); }

    @Override
    public boolean stillValid(Player p) { return quiver().getItem() instanceof QuiverItem; }
}
