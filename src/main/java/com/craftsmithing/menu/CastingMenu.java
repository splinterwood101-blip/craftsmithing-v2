package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.ForgeBlock;
import com.craftsmithing.forge.Metal;
import com.craftsmithing.item.BlueprintItem;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PartType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Casting at the forge: put in a part mould and a blueprint, then click a part to cast it from the metal that pours
 * next. The mould and blueprint are never used up; they come back when the screen closes.
 */
public class CastingMenu extends AbstractContainerMenu {
    public static final int MOULD = 0, BLUEPRINT = 1, OUT = 2;
    public final BlockPos pos;
    @Nullable private final ForgeBlock.Entity forge;
    public final SimpleContainer box = new SimpleContainer(3) { @Override public void setChanged() { super.setChanged(); slotsChanged(this); } };
    /** [metal that pours next (ordinal + 1, 0 = none), how much of it in mB] */
    private final ContainerData data;

    public CastingMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv, buf.readBlockPos(), true); }
    public CastingMenu(int id, Inventory inv, BlockPos pos) { this(id, inv, pos, false); }

    private CastingMenu(int id, Inventory inv, BlockPos pos, boolean client) {
        super(ModRegistry.CASTING_MENU.get(), id);
        this.pos = pos;
        this.forge = inv.player.level().getBlockEntity(pos) instanceof ForgeBlock.Entity be ? be : null;
        this.data = client || forge == null ? new SimpleContainerData(2) : new ContainerData() {
            @Override public int get(int i) {
                if (forge.tank.isEmpty()) return 0;
                return i == 0 ? forge.tank.get(0).metal.ordinal() + 1 : forge.tank.get(0).amount;
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 2; }
        };
        addSlot(new Slot(box, MOULD, 17, 26) { @Override public boolean mayPlace(ItemStack s) { return s.is(ModRegistry.PART_MOULD.get()); } @Override public int getMaxStackSize() { return 1; } });
        addSlot(new Slot(box, BLUEPRINT, 17, 54) { @Override public boolean mayPlace(ItemStack s) { return s.getItem() instanceof BlueprintItem; } @Override public int getMaxStackSize() { return 1; } });
        addSlot(new Slot(box, OUT, 143, 40) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 104 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 162));
        addDataSlots(data);
        // the mould you right-clicked with goes straight in
        if (!client) {
            ItemStack held = inv.player.getMainHandItem();
            if (held.is(ModRegistry.PART_MOULD.get())) box.setItem(MOULD, held.split(1));
        }
    }

    /** the parts the blueprint in the box can be cast as (plus a rod, which every blueprint can make) */
    public List<PartType> parts() {
        List<PartType> out = new ArrayList<>();
        if (box.getItem(BLUEPRINT).getItem() instanceof BlueprintItem b)
            for (PartType t : b.parts) if (t.ingots() > 0) out.add(t);
        if (!out.isEmpty() && !out.contains(PartType.TOOL_ROD)) out.add(PartType.TOOL_ROD);
        return out;
    }

    @Nullable public Metal metal() { int m = data.get(0); return m <= 0 || m > Metal.values().length ? null : Metal.values()[m - 1]; }
    public int amount() { return data.get(1); }
    public boolean hasMould() { return box.getItem(MOULD).is(ModRegistry.PART_MOULD.get()); }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        List<PartType> parts = parts();
        if (forge == null || id < 0 || id >= parts.size()) return false;
        if (!hasMould()) { p.displayClientMessage(Component.translatable("message.craftsmithing.casting.no_mould"), true); return false; }
        if (forge.tank.isEmpty()) { p.displayClientMessage(Component.translatable("message.craftsmithing.forge.empty"), true); return false; }
        PartType t = parts.get(id);
        ForgeBlock.Entity.Stack bottom = forge.tank.get(0);
        int need = t.ingots() * Metal.INGOT;
        if (bottom.amount < need) {
            p.displayClientMessage(Component.translatable("message.craftsmithing.casting.not_enough", t.ingots(), Component.translatable("metal.craftsmithing." + bottom.metal.id)), true);
            return false;
        }
        ItemStack made = t.make(PartMaterial.ofMetal(bottom.metal));
        ItemStack out = box.getItem(OUT);
        if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, made) || out.getCount() >= out.getMaxStackSize())) {
            p.displayClientMessage(Component.translatable("message.craftsmithing.casting.take_first"), true);
            return false;
        }
        bottom.amount -= need;
        if (bottom.amount <= 0) forge.tank.remove(0);
        forge.castChanged();
        if (out.isEmpty()) box.setItem(OUT, made); else out.grow(1);
        p.level().playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.8f, 1.3f);
        p.level().playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.5f);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int i) {
        Slot slot = slots.get(i);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (i < 3) { if (!moveItemStackTo(s, 3, slots.size(), true)) return ItemStack.EMPTY; }
        else if (s.is(ModRegistry.PART_MOULD.get())) { if (!moveItemStackTo(s, MOULD, MOULD + 1, false)) return ItemStack.EMPTY; }
        else if (s.getItem() instanceof BlueprintItem) { if (!moveItemStackTo(s, BLUEPRINT, BLUEPRINT + 1, false)) return ItemStack.EMPTY; }
        else return ItemStack.EMPTY;
        if (s.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) clearContainer(p, box);
    }

    @Override
    public boolean stillValid(Player p) {
        return forge != null && !forge.isRemoved() && p.distanceToSqr(pos.getCenter()) < 64;
    }
}
