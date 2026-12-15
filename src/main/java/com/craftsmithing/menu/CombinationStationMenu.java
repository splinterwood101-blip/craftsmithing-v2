package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.CraftedBowItem;
import com.craftsmithing.item.CraftedPickaxeItem;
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
 * Combination station: three parts go in, in any mix of materials, and a finished weapon or tool comes out.
 * Top slot: sword blade, pickaxe head or bow limbs. Middle: sword hilt, tool binding or bow string. Bottom: tool rod (the grip).
 * Blade + hilt + rod = sword; pickaxe head + binding + rod = pickaxe; limbs + string + rod = bow.
 * The menu shows its stats before you take it.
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
        addSlot(partSlot(0, 37, 17, ModRegistry.SWORD_BLADE.get(), ModRegistry.PICKAXE_HEAD.get(), ModRegistry.AXE_HEAD.get(), ModRegistry.SHOVEL_HEAD.get(), ModRegistry.HOE_HEAD.get(), ModRegistry.SLEDGEHAMMER_HEAD.get(), ModRegistry.CANE_GRIP.get(), ModRegistry.BOW_LIMBS.get(), ModRegistry.STAFF_FOCUS_HOLDER.get(), ModRegistry.REPAIR_HAMMER_HEAD.get(), ModRegistry.GLOVE_CORE.get(), ModRegistry.GRENADE_BASE.get(), ModRegistry.SPEWER_FAN.get()));
        addSlot(partSlot(1, 37, 35, ModRegistry.SWORD_HILT.get(), ModRegistry.TOOL_BINDING.get(), ModRegistry.BOW_STRING.get(), ModRegistry.STAFF_FOCUS.get(), ModRegistry.GLOVE_FRAME.get(), ModRegistry.GRENADE_TRIGGER.get(), ModRegistry.TOOL_ROD.get(), ModRegistry.SPEWER_BODY.get())); // the sledgehammer takes a second rod here
        addSlot(partSlot(2, 37, 53, ModRegistry.TOOL_ROD.get(), ModRegistry.GLOVE_COVER.get(), net.minecraft.world.item.Items.GUNPOWDER, net.minecraft.world.item.Items.REDSTONE, ModRegistry.SPEWER_TANK.get())); // the glove takes a cover, a grenade its filling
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

    private Slot partSlot(int i, int x, int y, Item... parts) {
        return new Slot(input, i, x, y) {
            @Override public boolean mayPlace(ItemStack s) {
                for (Item p : parts) if (s.is(p)) return true;
                return false;
            }
        };
    }

    public ItemStack resultStack() { return result.getItem(0); }

    /** true when a pickaxe head is in the top slot (the labels change to head/binding/rod) */
    public boolean toolMode() { return com.craftsmithing.item.ToolKind.ofHead(input.getItem(0)) != null || input.getItem(0).is(ModRegistry.REPAIR_HAMMER_HEAD.get()) || input.getItem(1).is(ModRegistry.TOOL_BINDING.get()); }

    /** true when a staff focus holder or focus is in (the labels change to holder/focus/grip) */
    public boolean staffMode() { return input.getItem(0).is(ModRegistry.STAFF_FOCUS_HOLDER.get()) || input.getItem(1).is(ModRegistry.STAFF_FOCUS.get()); }

    /** true when bow limbs or a bow string are in (the labels change to limbs/string/grip) */
    public boolean bowMode() { return input.getItem(0).is(ModRegistry.BOW_LIMBS.get()) || input.getItem(1).is(ModRegistry.BOW_STRING.get()); }

    /** true when a grenade base or trigger is in (the labels change to base/trigger/filling) */
    /** a sledgehammer head is in (the labels change to head / upper rod / rod) */
    public boolean sledgeMode() { return input.getItem(0).is(ModRegistry.SLEDGEHAMMER_HEAD.get()); }

    /** a cane grip is in (labels: grip / upper rod / rod) */
    public boolean caneMode() { return input.getItem(0).is(ModRegistry.CANE_GRIP.get()); }

    /** a spewer part is in (labels: fan / body / tank) */
    public boolean spewerMode() { return input.getItem(0).is(ModRegistry.SPEWER_FAN.get()) || input.getItem(1).is(ModRegistry.SPEWER_BODY.get()) || input.getItem(2).is(ModRegistry.SPEWER_TANK.get()); }

    public boolean grenadeMode() { return input.getItem(0).is(ModRegistry.GRENADE_BASE.get()) || input.getItem(1).is(ModRegistry.GRENADE_TRIGGER.get()); }

    @Override
    public void slotsChanged(Container c) {
        if (c == input) setupResult();
        super.slotsChanged(c);
    }

    private void setupResult() {
        ItemStack b = input.getItem(0), h = input.getItem(1), g = input.getItem(2);
        ItemStack out = ItemStack.EMPTY;
        if (b.is(ModRegistry.GRENADE_BASE.get()) && h.is(ModRegistry.GRENADE_TRIGGER.get())
                && (g.is(net.minecraft.world.item.Items.GUNPOWDER) || g.is(net.minecraft.world.item.Items.REDSTONE)))
            out = com.craftsmithing.item.PrimitiveGrenadeItem.make(PartItem.material(b).id, PartItem.material(h).id,
                    g.is(net.minecraft.world.item.Items.REDSTONE) ? "redstone" : "gunpowder", com.craftsmithing.item.PrimitiveGrenadeItem.PER_CRAFT);
        else if (b.is(ModRegistry.SPEWER_FAN.get()) && h.is(ModRegistry.SPEWER_BODY.get()) && g.is(ModRegistry.SPEWER_TANK.get()))
            out = com.craftsmithing.item.SpewerItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g));
        else if (b.is(ModRegistry.GLOVE_CORE.get()) && h.is(ModRegistry.GLOVE_FRAME.get()) && g.is(ModRegistry.GLOVE_COVER.get()))
            out = com.craftsmithing.item.GloveItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g));
        else if (!b.isEmpty() && !h.isEmpty() && g.is(ModRegistry.TOOL_ROD.get())) {
            if (b.is(ModRegistry.SWORD_BLADE.get()) && h.is(ModRegistry.SWORD_HILT.get()))
                out = CraftedSwordItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g));
            else if (b.is(ModRegistry.CANE_GRIP.get())) {
                if (h.is(ModRegistry.TOOL_ROD.get())) out = com.craftsmithing.item.CaneItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g));
            } else if (com.craftsmithing.item.ToolKind.ofHead(b) == com.craftsmithing.item.ToolKind.SLEDGEHAMMER) {
                if (h.is(ModRegistry.TOOL_ROD.get()) && g.is(ModRegistry.TOOL_ROD.get()))
                    out = CraftedPickaxeItem.make(com.craftsmithing.item.ToolKind.SLEDGEHAMMER, PartItem.material(b), PartItem.material(h), PartItem.material(g));
            } else if (com.craftsmithing.item.ToolKind.ofHead(b) != null && h.is(ModRegistry.TOOL_BINDING.get()))
                out = CraftedPickaxeItem.make(com.craftsmithing.item.ToolKind.ofHead(b), PartItem.material(b), PartItem.material(h), PartItem.material(g));
            else if (b.is(ModRegistry.REPAIR_HAMMER_HEAD.get()) && h.is(ModRegistry.TOOL_BINDING.get()))
                out = com.craftsmithing.item.RepairHammerItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g));
            else if (b.is(ModRegistry.BOW_LIMBS.get()) && h.is(ModRegistry.BOW_STRING.get()))
                out = CraftedBowItem.make(PartItem.material(b), PartItem.stringMaterial(h), PartItem.material(g));
            else if (b.is(ModRegistry.STAFF_FOCUS_HOLDER.get()) && h.is(ModRegistry.STAFF_FOCUS.get()))
                out = com.craftsmithing.item.SummonStaffItem.make(PartItem.material(b), PartItem.material(h), PartItem.material(g));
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
        } else if (s.is(ModRegistry.SWORD_BLADE.get()) || com.craftsmithing.item.ToolKind.ofHead(s) != null || s.is(ModRegistry.BOW_LIMBS.get()) || s.is(ModRegistry.STAFF_FOCUS_HOLDER.get()) || s.is(ModRegistry.REPAIR_HAMMER_HEAD.get()) || s.is(ModRegistry.GLOVE_CORE.get()) || s.is(ModRegistry.GRENADE_BASE.get()) || s.is(ModRegistry.CANE_GRIP.get()) || s.is(ModRegistry.SPEWER_FAN.get())) {
            if (!moveItemStackTo(s, BLADE, BLADE + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.SWORD_HILT.get()) || s.is(ModRegistry.TOOL_BINDING.get()) || s.is(ModRegistry.BOW_STRING.get()) || s.is(ModRegistry.STAFF_FOCUS.get()) || s.is(ModRegistry.GLOVE_FRAME.get()) || s.is(ModRegistry.GRENADE_TRIGGER.get()) || s.is(ModRegistry.SPEWER_BODY.get())) {
            if (!moveItemStackTo(s, HILT, HILT + 1, false)) return ItemStack.EMPTY;
        } else if (s.is(ModRegistry.TOOL_ROD.get()) || s.is(ModRegistry.GLOVE_COVER.get()) || s.is(net.minecraft.world.item.Items.GUNPOWDER) || s.is(net.minecraft.world.item.Items.REDSTONE) || s.is(ModRegistry.SPEWER_TANK.get())) {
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
