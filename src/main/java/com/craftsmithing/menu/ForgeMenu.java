package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.ForgeBlock;
import com.craftsmithing.forge.Metal;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

/** The forge's screen: 12 things to melt, the lava slot, and the tank of molten metal (click a metal to pour it next). */
public class ForgeMenu extends AbstractContainerMenu {
    public final BlockPos pos;
    @Nullable private final ForgeBlock.Entity forge;
    private final ContainerData data;
    private static final int OWN = ForgeBlock.Entity.SLOTS;

    /** client */
    public ForgeMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv, buf.readBlockPos(), true); }

    /** server */
    public ForgeMenu(int id, Inventory inv, BlockPos pos) { this(id, inv, pos, false); }

    private ForgeMenu(int id, Inventory inv, BlockPos pos, boolean client) {
        super(ModRegistry.FORGE_MENU.get(), id);
        this.pos = pos;
        this.forge = inv.player.level().getBlockEntity(pos) instanceof ForgeBlock.Entity be ? be : null;
        this.data = client || forge == null ? new SimpleContainerData(3) : forge.data;
        ItemStackHandler h = !client && forge != null ? forge.items() : new ItemStackHandler(OWN);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 4; c++)
            addSlot(new SlotItemHandler(h, r * 4 + c, 12 + c * 18, 21 + r * 18) {
                @Override public boolean mayPlace(ItemStack s) { return Metal.melt(s) != null; }
            });
        addSlot(new SlotItemHandler(h, ForgeBlock.Entity.FUEL, 39, 83) {
            @Override public boolean mayPlace(ItemStack s) { return s.is(Items.LAVA_BUCKET); }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 118 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 176));
        addDataSlots(data);
    }

    public int burn() { return data.get(0); }
    public int burnMax() { return Math.max(1, data.get(1)); }
    public int progress() { return data.get(2); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (forge != null) forge.button(id);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < OWN) {
            if (!moveItemStackTo(stack, OWN, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(Items.LAVA_BUCKET)) {
            if (!moveItemStackTo(stack, ForgeBlock.Entity.FUEL, ForgeBlock.Entity.FUEL + 1, false)) return ItemStack.EMPTY;
        } else if (Metal.melt(stack) != null) {
            if (!moveItemStackTo(stack, 0, ForgeBlock.Entity.INPUTS, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockState(pos).is(ModRegistry.FORGE.get()) && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 100;
    }
}
