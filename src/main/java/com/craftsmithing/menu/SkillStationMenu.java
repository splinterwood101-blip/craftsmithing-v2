package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.GloveItem;
import com.craftsmithing.item.SpellPageItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The skill station: put a casting tool in, then put spell pages into its 4 slots. The pages live on the tool.
 * Taking a page back out costs 5 XP points.
 */
public class SkillStationMenu extends AbstractContainerMenu {
    public static final int TOOL = 0, PAGES = 1, INV_START = 5, INV_END = 41, REMOVE_XP = 5;
    private final ContainerLevelAccess access;
    private final Container tool = new SimpleContainer(1) {
        @Override public void setChanged() { super.setChanged(); loadPages(); }
    };
    /** a view of the pages on the tool in the tool slot */
    private final SimpleContainer pages = new SimpleContainer(GloveItem.SLOTS);
    private boolean loading;

    public SkillStationMenu(int id, Inventory inv) { this(id, inv, ContainerLevelAccess.NULL); }

    public SkillStationMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModRegistry.SKILL_STATION_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(tool, 0, 26, 35) {
            @Override public boolean mayPlace(ItemStack s) { return s.getItem() instanceof GloveItem; }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int i = 0; i < GloveItem.SLOTS; i++) {
            final int slot = i;
            addSlot(new Slot(pages, i, 71 + i * 22, 35) {
                @Override public boolean mayPlace(ItemStack s) { return s.getItem() instanceof SpellPageItem && tool.getItem(0).getItem() instanceof GloveItem; }
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPickup(Player p) { return p.getAbilities().instabuild || p.totalExperience >= REMOVE_XP; }
                @Override public void onTake(Player p, ItemStack s) {
                    if (!p.getAbilities().instabuild) p.giveExperiencePoints(-REMOVE_XP);
                    super.onTake(p, s);
                }
                @Override public void setChanged() { super.setChanged(); savePage(slot); }
            });
        }
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    /** the tool went in or out: show its pages (or none) */
    private void loadPages() {
        loading = true;
        ItemStack t = tool.getItem(0);
        for (int i = 0; i < GloveItem.SLOTS; i++)
            pages.setItem(i, t.getItem() instanceof GloveItem ? SpellPageItem.fromSlot(GloveItem.spells(t).get(i)) : ItemStack.EMPTY);
        loading = false;
    }

    /** a page went in or out of slot i: write it onto the tool */
    private void savePage(int i) {
        if (loading) return;
        ItemStack t = tool.getItem(0);
        if (t.getItem() instanceof GloveItem) GloveItem.setSpell(t, i, SpellPageItem.slotId(pages.getItem(i)));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < INV_START) {
            if (!moveItemStackTo(s, INV_START, INV_END, true)) return ItemStack.EMPTY;
        } else if (s.getItem() instanceof GloveItem) {
            if (!moveItemStackTo(s, TOOL, TOOL + 1, false)) return ItemStack.EMPTY;
        } else if (s.getItem() instanceof SpellPageItem) {
            boolean moved = false;
            for (int i = PAGES; i < PAGES + GloveItem.SLOTS && !s.isEmpty(); i++)
                if (!slots.get(i).hasItem() && slots.get(i).mayPlace(s)) { slots.get(i).setByPlayer(s.split(1)); moved = true; }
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
        access.execute((level, pos) -> clearContainer(player, tool)); // the pages stay on the tool
    }

    @Override
    public boolean stillValid(Player player) { return stillValid(access, player, ModRegistry.SKILL_STATION.get()); }
}
