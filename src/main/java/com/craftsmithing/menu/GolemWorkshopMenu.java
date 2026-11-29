package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.entity.LesserGolem;
import com.craftsmithing.part.GolemStats;
import com.craftsmithing.part.PartMaterial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

import javax.annotation.Nullable;

/**
 * The golem workshop: one block of wood or stone for each part (torso, arms, lower body, legs), then Build.
 * The new golem body stands up on the workshop, powered down until it gets a Small Golem Core.
 */
public class GolemWorkshopMenu extends AbstractContainerMenu {
    public static final int TORSO = 0, ARMS = 1, LOWER = 2, LEGS = 3, INV_START = 4, INV_END = 40;
    public static final String[] HINTS = {"screen.craftsmithing.slot.torso", "screen.craftsmithing.slot.arms",
            "screen.craftsmithing.slot.lower_body", "screen.craftsmithing.slot.legs"};
    private final ContainerLevelAccess access;
    private final Container input = new SimpleContainer(4);

    public GolemWorkshopMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public GolemWorkshopMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModRegistry.WORKSHOP_MENU.get(), id);
        this.access = access;
        int[][] at = {{20, 20}, {38, 20}, {20, 42}, {38, 42}};
        for (int i = 0; i < 4; i++) addSlot(new Slot(input, i, at[i][0], at[i][1]) {
            @Override public boolean mayPlace(ItemStack s) { return GolemStats.blockMaterial(s) != null; }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    @Nullable
    public PartMaterial material(int slot) { return GolemStats.blockMaterial(input.getItem(slot)); }

    /** the golem these blocks would make, or null if a part is missing */
    @Nullable
    public GolemStats preview() {
        PartMaterial t = material(TORSO), a = material(ARMS), l = material(LOWER), g = material(LEGS);
        return t == null || a == null || l == null || g == null ? null : GolemStats.of(l, t, a, g, null);
    }

    /** button 0: build */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || preview() == null) return false;
        PartMaterial t = material(TORSO), a = material(ARMS), l = material(LOWER), g = material(LEGS);
        access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel sl)) return;
            LesserGolem golem = ModRegistry.LESSER_GOLEM.get().create(sl);
            if (golem == null) return;
            float yaw = level.getBlockState(pos).hasProperty(HorizontalDirectionalBlock.FACING)
                    ? level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING).toYRot() : player.getYRot() + 180;
            golem.moveTo(pos.getX() + 0.5, pos.getY() + 10 / 16.0, pos.getZ() + 0.5, yaw, 0);
            golem.setYBodyRot(yaw); golem.setYHeadRot(yaw);
            golem.setBody(l, t, a, g);
            sl.addFreshEntity(golem);
            for (int i = 0; i < 4; i++) input.removeItem(i, 1);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 0.9f);
            broadcastChanges();
        });
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < INV_START) {
            if (!moveItemStackTo(s, INV_START, INV_END, false)) return ItemStack.EMPTY;
        } else if (GolemStats.blockMaterial(s) != null) {
            boolean moved = false;
            for (int i = 0; i < 4 && !s.isEmpty(); i++)
                if (!slots.get(i).hasItem()) { slots.get(i).setByPlayer(s.split(1)); moved = true; }
            if (!moved) return ItemStack.EMPTY;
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
        access.execute((level, pos) -> clearContainer(player, input));
    }

    @Override
    public boolean stillValid(Player player) { return stillValid(access, player, ModRegistry.GOLEM_WORKSHOP.get()); }
}
