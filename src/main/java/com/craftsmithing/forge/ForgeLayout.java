package com.craftsmithing.forge;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.ForgeBlock;
import com.craftsmithing.block.ForgePartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier 1 forge: a 3x3x3 of deepslate bricks with a blast furnace in the middle of the front's bottom row, glass on
 * both sides of the front's middle row, and three cauldrons in a row along its right side (seen from the front).
 * Cells are in model space: x -1..1 across (the cauldrons at x -2), y 0..2 up, z -1 (front) .. 1 (back); the blast
 * furnace is at (0, 0, -1). The model faces north (-z) and its +x is the facing's clockwise side.
 */
public final class ForgeLayout {
    public enum Role { BRICK, GLASS, BLAST, BLOCK_MOULD, INGOT_MOULD_A, INGOT_MOULD_B;
        public boolean mould() { return this == BLOCK_MOULD || this == INGOT_MOULD_A || this == INGOT_MOULD_B; }
        /** 0 the block mould (front), 1 and 2 the ingot moulds */
        public int mouldIndex() { return this == BLOCK_MOULD ? 0 : this == INGOT_MOULD_A ? 1 : 2; }
    }
    public record Cell(int x, int y, int z, Role role) {}

    public static final List<Cell> CELLS = new ArrayList<>();
    static {
        for (int y = 0; y < 3; y++) for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++) {
            Role r = Role.BRICK;
            if (z == -1 && y == 0 && x == 0) r = Role.BLAST;
            else if (z == -1 && y == 1 && x != 0) r = Role.GLASS;
            CELLS.add(new Cell(x, y, z, r));
        }
        CELLS.add(new Cell(-2, 0, -1, Role.BLOCK_MOULD));
        CELLS.add(new Cell(-2, 0, 0, Role.INGOT_MOULD_A));
        CELLS.add(new Cell(-2, 0, 1, Role.INGOT_MOULD_B));
    }

    /** set while the forge is being built or taken apart, so the blocks changing don't set it off again */
    public static boolean busy;

    public static BlockPos world(BlockPos blast, Direction facing, Cell c) {
        return blast.relative(facing.getClockWise(), c.x()).relative(facing, -(c.z() + 1)).above(c.y());
    }

    /** the cell at a world position of a forge, or null */
    public static Cell cellAt(BlockPos blast, Direction facing, BlockPos pos) {
        for (Cell c : CELLS) if (world(blast, facing, c).equals(pos)) return c;
        return null;
    }

    public static boolean fits(Role r, BlockState s) {
        return switch (r) {
            case BRICK -> s.is(Blocks.DEEPSLATE_BRICKS);
            case GLASS -> s.is(Tags.Blocks.GLASS_BLOCKS);
            case BLAST -> s.is(Blocks.BLAST_FURNACE);
            default -> s.is(Blocks.CAULDRON);
        };
    }

    /** what the blueprint shows in each cell */
    public static BlockState shown(Role r, Direction facing) {
        return switch (r) {
            case BRICK -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            case GLASS -> Blocks.GLASS.defaultBlockState();
            case BLAST -> Blocks.BLAST_FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, facing);
            default -> Blocks.CAULDRON.defaultBlockState();
        };
    }

    /** how many cells are wrong if the forge faced this way */
    public static int wrong(Level level, BlockPos blast, Direction facing) {
        int n = 0;
        for (Cell c : CELLS) if (!fits(c.role(), level.getBlockState(world(blast, facing, c)))) n++;
        return n;
    }

    /** the way a forge round this blast furnace faces with the fewest wrong blocks (its own facing first) */
    public static Direction bestFacing(Level level, BlockPos blast) {
        BlockState bs = level.getBlockState(blast);
        Direction best = bs.hasProperty(AbstractFurnaceBlock.FACING) ? bs.getValue(AbstractFurnaceBlock.FACING) : Direction.NORTH;
        int least = wrong(level, blast, best);
        for (Direction d : Direction.Plane.HORIZONTAL) { int w = wrong(level, blast, d); if (w < least) { least = w; best = d; } }
        return best;
    }

    /** Builds the forge: every block becomes part of it, remembering what it was. */
    public static void form(Level level, BlockPos blast, Direction facing) {
        BlockState[] was = new BlockState[CELLS.size()];
        for (int i = 0; i < CELLS.size(); i++) was[i] = level.getBlockState(world(blast, facing, CELLS.get(i)));
        busy = true;
        try {
            // the blast furnace's own items come out first, as if it were broken
            if (level.getBlockEntity(blast) instanceof net.minecraft.world.Container ct) net.minecraft.world.Containers.dropContents(level, blast, ct);
            level.removeBlockEntity(blast);
            level.setBlock(blast, ModRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.FACING, facing), Block.UPDATE_ALL);
            if (level.getBlockEntity(blast) instanceof ForgeBlock.Entity be) be.formed(was);
            for (Cell c : CELLS) {
                if (c.role() == Role.BLAST) continue;
                BlockPos p = world(blast, facing, c);
                level.setBlock(p, ModRegistry.FORGE_PART.get().defaultBlockState().setValue(ForgePartBlock.SHAPE, c.role().mould() ? (c.role() == Role.BLOCK_MOULD ? 1 : 2) : 0), Block.UPDATE_ALL);
                if (level.getBlockEntity(p) instanceof ForgePartBlock.Entity pe) pe.setController(blast);
            }
        } finally { busy = false; }
    }

    /** Takes the forge apart: every block goes back to what it was, except the broken one, which drops as an item. */
    public static void unform(Level level, BlockPos blast, BlockPos broken) {
        if (busy || level.isClientSide) return;
        BlockState here = level.getBlockState(blast);
        Direction facing = here.hasProperty(ForgeBlock.FACING) ? here.getValue(ForgeBlock.FACING) : null;
        ForgeBlock.Entity be = level.getBlockEntity(blast) instanceof ForgeBlock.Entity e ? e : null;
        if (facing == null && be != null) facing = be.facing();
        if (facing == null || be == null) return;
        busy = true;
        try {
            be.spill(level, blast);
            BlockState[] was = be.originals();
            for (int i = 0; i < CELLS.size(); i++) {
                Cell c = CELLS.get(i);
                BlockPos p = world(blast, facing, c);
                BlockState back = was != null && was[i] != null ? was[i] : shown(c.role(), facing);
                if (p.equals(broken)) {
                    Block.popResource(level, p, new net.minecraft.world.item.ItemStack(back.getBlock().asItem()));
                    continue;
                }
                BlockState now = level.getBlockState(p);
                if (now.is(ModRegistry.FORGE_PART.get()) || now.is(ModRegistry.FORGE.get())) level.setBlock(p, back, Block.UPDATE_ALL);
            }
        } finally { busy = false; }
    }

    private ForgeLayout() {}
}
