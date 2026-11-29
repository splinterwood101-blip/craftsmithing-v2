package com.craftsmithing.menu;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.StationBlock;
import com.craftsmithing.item.BlueprintItem;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PartType;
import com.craftsmithing.part.StringMaterial;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A class station (melee station, tool station...). Blueprint slot + material slot; a list of the parts you can make (like a stonecutter);
 * click one and it shows in the output slot. A tool rod can always be made, even without a blueprint.
 * Nothing is stored in the block: items left in the slots go back to you when you close it.
 */
public class ClassStationMenu extends AbstractContainerMenu {
    public static final int BLUEPRINT = 0, MATERIAL = 1, RESULT = 2, INV_START = 3, INV_END = 39;
    public final StationBlock.Kind kind;
    private final ContainerLevelAccess access;
    private final DataSlot selected = DataSlot.standalone();
    private final ResultContainer result = new ResultContainer();
    private final Container input = new SimpleContainer(2) {
        @Override public void setChanged() { super.setChanged(); slotsChanged(this); }
    };

    public ClassStationMenu(StationBlock.Kind kind, int id, Inventory inv) { this(kind, id, inv, ContainerLevelAccess.NULL); }

    public ClassStationMenu(StationBlock.Kind kind, int id, Inventory inv, ContainerLevelAccess access) {
        super(switch (kind) {
            case TOOL -> ModRegistry.TOOL_MENU.get();
            case RANGED -> ModRegistry.RANGED_MENU.get();
            case SUMMON -> ModRegistry.SUMMON_MENU.get();
            case ALTAR -> ModRegistry.ALTAR_MENU.get();
            case BUILDER -> ModRegistry.BUILDER_MENU.get();
            default -> ModRegistry.MELEE_MENU.get();
        }, id);
        this.kind = kind;
        this.access = access;
        selected.set(-1);
        addSlot(new Slot(input, 0, 20, 17) {
            @Override public boolean mayPlace(ItemStack s) { return s.getItem() instanceof BlueprintItem bp && bp.station == kind; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(input, 1, 20, 48) {
            @Override public boolean mayPlace(ItemStack s) { return isMaterial(s); }
        });
        addSlot(new Slot(result, 0, 143, 33) {
            @Override public boolean mayPlace(ItemStack s) { return false; }
            @Override public void onTake(Player p, ItemStack s) {
                PartType t = selectedPart();
                if (t != null) input.removeItem(1, t.cost);
                setupResult();
                super.onTake(p, s);
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
        addDataSlot(selected);
    }

    /** The parts this station can make right now: the blueprint's parts, then the tool rod. */
    public List<PartType> options() {
        List<PartType> out = new ArrayList<>();
        if (input.getItem(0).getItem() instanceof BlueprintItem bp && bp.station == kind) out.addAll(bp.parts);
        if (kind != StationBlock.Kind.ALTAR && !out.contains(PartType.TOOL_ROD)) out.add(PartType.TOOL_ROD); // the altar only makes minion parts
        return out;
    }

    public int selected() { return selected.get(); }

    public ContainerLevelAccess access() { return access; }

    /** wood/stone, plus string and wool at the ranged station (for bow strings) */
    public boolean isMaterial(ItemStack s) {
        return PartMaterial.of(s) != null || (kind == StationBlock.Kind.RANGED && StringMaterial.of(s) != null);
    }

    /** what option i would make from the material in the slot (or how it looks, if the material doesn't fit it) */
    public ItemStack preview(int i) {
        PartType t = options().get(i);
        String m = t.materialFrom(input.getItem(1));
        return t.make(m != null ? m : t.stringPart ? StringMaterial.PLAIN : PartMaterial.WOOD.id);
    }

    /** whether option i can be made from what's in the material slot */
    public boolean canMake(int i) {
        PartType t = options().get(i);
        return t.materialFrom(input.getItem(1)) != null && input.getItem(1).getCount() >= t.cost;
    }

    public PartType selectedPart() {
        List<PartType> o = options();
        int i = selected.get();
        return i >= 0 && i < o.size() ? o.get(i) : null;
    }

    public ItemStack materialStack() { return input.getItem(1); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= options().size()) return false;
        selected.set(id);
        setupResult();
        return true;
    }

    @Override
    public void slotsChanged(Container c) {
        if (c == input) {
            if (selected.get() >= options().size()) selected.set(-1);
            setupResult();
        }
        super.slotsChanged(c);
    }

    private void setupResult() {
        PartType t = selectedPart();
        String m = t == null ? null : t.materialFrom(input.getItem(1));
        if (t != null && m != null && input.getItem(1).getCount() >= t.cost) result.setItem(0, t.make(m));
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
        } else if (s.getItem() instanceof BlueprintItem bp && bp.station == kind) {
            if (!moveItemStackTo(s, BLUEPRINT, BLUEPRINT + 1, false)) return ItemStack.EMPTY;
        } else if (isMaterial(s)) {
            if (!moveItemStackTo(s, MATERIAL, MATERIAL + 1, false)) return ItemStack.EMPTY;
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
    public boolean stillValid(Player player) {
        return stillValid(access, player, switch (kind) {
            case TOOL -> ModRegistry.TOOL_STATION.get();
            case RANGED -> ModRegistry.RANGED_STATION.get();
            case SUMMON -> ModRegistry.SUMMON_STATION.get();
            case ALTAR -> ModRegistry.SUMMONING_ALTAR.get();
            case BUILDER -> ModRegistry.BUILDER_STATION.get();
            default -> ModRegistry.MELEE_STATION.get();
        });
    }
}
