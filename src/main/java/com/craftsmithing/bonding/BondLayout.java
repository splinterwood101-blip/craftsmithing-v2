package com.craftsmithing.bonding;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.BoundingSeatBlock;
import com.craftsmithing.block.BoundingStationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier 1 bounding station: a 3x3 floor of planks with blocks of topaz and sapphire on opposite corners, and a
 * wool seat on each side of its middle: the minion's (model -x) and the player's (model +x), facing each other.
 * The floor stays as it is; the seats become the mat model (client/BoundingStationRenderer).
 * Cells in model space: x across (seat to seat), y up from the floor, z front (-1) to back (1).
 */
public final class BondLayout {
    public enum Role { PLANKS, CORNER_A, CORNER_B, MINION_SEAT, PLAYER_SEAT;
        public boolean seat() { return this == MINION_SEAT || this == PLAYER_SEAT; }
    }
    public record Cell(int x, int y, int z, Role role) {}

    public static final List<Cell> CELLS = new ArrayList<>();
    static {
        for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++)
            CELLS.add(new Cell(x, 0, z, x == 0 || z == 0 ? Role.PLANKS : x == z ? Role.CORNER_A : Role.CORNER_B));
        CELLS.add(new Cell(-1, 1, 0, Role.MINION_SEAT));
        CELLS.add(new Cell(1, 1, 0, Role.PLAYER_SEAT));
    }

    public static boolean busy;

    /** anchor: the middle of the floor */
    public static BlockPos world(BlockPos anchor, Direction facing, Cell c) {
        return anchor.relative(facing.getClockWise(), c.x()).relative(facing, -c.z()).above(c.y());
    }

    private static boolean topaz(BlockState s) { return s.is(ModRegistry.GEM_BLOCKS.get("topaz").get()); }
    private static boolean sapphire(BlockState s) { return s.is(ModRegistry.GEM_BLOCKS.get("sapphire").get()); }

    /** aTopaz: whether the A corners are the topaz ones */
    public static boolean fits(Role r, BlockState s, boolean aTopaz) {
        return switch (r) {
            case PLANKS -> s.is(BlockTags.PLANKS);
            case CORNER_A -> aTopaz ? topaz(s) : sapphire(s);
            case CORNER_B -> aTopaz ? sapphire(s) : topaz(s);
            default -> s.is(BlockTags.WOOL);
        };
    }

    public static BlockState shown(Role r, boolean aTopaz) {
        return switch (r) {
            case PLANKS -> Blocks.OAK_PLANKS.defaultBlockState();
            case CORNER_A -> (aTopaz ? ModRegistry.GEM_BLOCKS.get("topaz") : ModRegistry.GEM_BLOCKS.get("sapphire")).get().defaultBlockState();
            case CORNER_B -> (aTopaz ? ModRegistry.GEM_BLOCKS.get("sapphire") : ModRegistry.GEM_BLOCKS.get("topaz")).get().defaultBlockState();
            default -> Blocks.WHITE_WOOL.defaultBlockState();
        };
    }

    public static int wrong(Level level, BlockPos anchor, Direction facing) {
        int a = 0, b = 0;
        for (Cell c : CELLS) {
            BlockState s = level.getBlockState(world(anchor, facing, c));
            if (!fits(c.role(), s, true)) a++;
            if (!fits(c.role(), s, false)) b++;
        }
        return Math.min(a, b);
    }

    public static boolean floorWhole(Level level, BlockPos anchor, Direction facing) {
        int a = 0, b = 0;
        for (Cell c : CELLS) {
            if (c.role().seat()) continue;
            BlockState s = level.getBlockState(world(anchor, facing, c));
            if (!fits(c.role(), s, true)) a++;
            if (!fits(c.role(), s, false)) b++;
        }
        return a == 0 || b == 0;
    }

    /**
     * Crouch + right-clicking a wool seat: finds the other seat, and which way round it goes (the player's seat is the
     * one nearer the player). Returns {anchor, facing} or null.
     */
    public static Object[] find(Level level, BlockPos wool, net.minecraft.world.phys.Vec3 player) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos other = wool.relative(d, 2);
            if (!level.getBlockState(other).is(BlockTags.WOOL)) continue;
            BlockPos mid = wool.relative(d);
            // the seat nearer the player is theirs: the minion's is the other one
            boolean clickedIsPlayer = player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(wool)) <= player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(other));
            Direction towardPlayerSeat = clickedIsPlayer ? d.getOpposite() : d;
            Direction facing = towardPlayerSeat.getCounterClockWise();
            Object[] r = {mid.below(), facing};
            if (wrong(level, mid.below(), facing) <= 8) return r;
        }
        return null;
    }

    public static void form(Level level, BlockPos anchor, Direction facing) {
        Cell mc = CELLS.get(9), pc = CELLS.get(10);
        BlockPos minion = world(anchor, facing, mc), player = world(anchor, facing, pc);
        BlockState[] was = {level.getBlockState(minion), level.getBlockState(player)};
        busy = true;
        try {
            level.setBlock(minion, ModRegistry.BOUNDING_STATION.get().defaultBlockState().setValue(BoundingStationBlock.FACING, facing), Block.UPDATE_ALL);
            if (level.getBlockEntity(minion) instanceof BoundingStationBlock.Entity be) be.formed(was);
            level.setBlock(player, ModRegistry.BOUNDING_SEAT.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(player) instanceof BoundingSeatBlock.Entity pe) pe.setController(minion);
        } finally { busy = false; }
    }

    /** the seats come back as wool, except the broken one, which drops */
    public static void unform(Level level, BlockPos station, BlockPos broken) {
        if (busy || level.isClientSide) return;
        if (!(level.getBlockEntity(station) instanceof BoundingStationBlock.Entity be) || be.facing() == null) return;
        Direction facing = be.facing();
        be.stop();
        BlockPos anchor = station.relative(facing.getClockWise(), 1).below();
        BlockState[] was = be.originals();
        busy = true;
        try {
            Cell[] seats = {CELLS.get(9), CELLS.get(10)};
            for (int i = 0; i < 2; i++) {
                BlockPos p = world(anchor, facing, seats[i]);
                BlockState back = was != null && was[i] != null ? was[i] : Blocks.WHITE_WOOL.defaultBlockState();
                if (p.equals(broken)) { Block.popResource(level, p, new net.minecraft.world.item.ItemStack(back.getBlock().asItem())); continue; }
                BlockState now = level.getBlockState(p);
                if (now.is(ModRegistry.BOUNDING_STATION.get()) || now.is(ModRegistry.BOUNDING_SEAT.get())) level.setBlock(p, back, Block.UPDATE_ALL);
            }
        } finally { busy = false; }
    }

    private BondLayout() {}
}
