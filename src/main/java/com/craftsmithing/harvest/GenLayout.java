package com.craftsmithing.harvest;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.AmberGeneratorBlock;
import com.craftsmithing.block.GeneratorPartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier 1 resource generator: a 3x3 floor of polished deepslate with a row of 3 amber blocks running front to back
 * through the middle; a polished deepslate pillar on each side of the middle, each topped with an amber block. The gap
 * between the pillars is where resources grow. The floor stays as it is; the pillars, their tops and the gap become
 * the model (client/AmberGeneratorRenderer), drawn from the gap.
 * Cells in model space: x across (pillar to pillar), y up from the floor, z front (-1) to back (1).
 */
public final class GenLayout {
    public enum Role { DEEPSLATE, AMBER, PILLAR, TOP, NODE;
        public boolean built() { return this == PILLAR || this == TOP || this == NODE; }
    }
    public record Cell(int x, int y, int z, Role role) {}

    public static final List<Cell> CELLS = new ArrayList<>();
    /** the parts that become the station, in the order their old blocks are kept: node, pillars, tops */
    public static final List<Cell> STATION = new ArrayList<>();
    static {
        for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++) CELLS.add(new Cell(x, 0, z, x == 0 ? Role.AMBER : Role.DEEPSLATE));
        STATION.add(new Cell(0, 1, 0, Role.NODE));
        STATION.add(new Cell(-1, 1, 0, Role.PILLAR));
        STATION.add(new Cell(1, 1, 0, Role.PILLAR));
        STATION.add(new Cell(-1, 2, 0, Role.TOP));
        STATION.add(new Cell(1, 2, 0, Role.TOP));
        CELLS.addAll(STATION);
    }

    public static boolean busy;

    /** anchor: the middle of the floor */
    public static BlockPos world(BlockPos anchor, Direction facing, Cell c) {
        return anchor.relative(facing.getClockWise(), c.x()).relative(facing, -c.z()).above(c.y());
    }

    private static boolean amber(BlockState s) { return s.is(ModRegistry.GEM_BLOCKS.get("amber").get()); }

    public static boolean fits(Role r, BlockState s) {
        return switch (r) {
            case DEEPSLATE, PILLAR -> s.is(Blocks.POLISHED_DEEPSLATE);
            case AMBER, TOP -> amber(s);
            case NODE -> s.isAir();
        };
    }

    public static BlockState shown(Role r) {
        return switch (r) {
            case DEEPSLATE, PILLAR -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case AMBER, TOP -> ModRegistry.GEM_BLOCKS.get("amber").get().defaultBlockState();
            case NODE -> Blocks.AIR.defaultBlockState();
        };
    }

    public static int wrong(Level level, BlockPos anchor, Direction facing) {
        int n = 0;
        for (Cell c : CELLS) if (!fits(c.role(), level.getBlockState(world(anchor, facing, c)))) n++;
        return n;
    }

    public static boolean floorWhole(Level level, BlockPos anchor, Direction facing) {
        for (Cell c : CELLS) if (!c.role().built() && !fits(c.role(), level.getBlockState(world(anchor, facing, c)))) return false;
        return true;
    }

    /** crouch + right-clicking a pillar's amber top: {anchor, facing} (facing the player's side), or null */
    public static Object[] find(Level level, BlockPos top, Vec3 player) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!amber(level.getBlockState(top.relative(d, 2)))) continue;
            BlockPos anchor = top.relative(d).below(2);
            Direction a = d.getClockWise(), b = d.getCounterClockWise();
            Vec3 to = player.subtract(Vec3.atCenterOf(anchor));
            Direction facing = to.x * a.getStepX() + to.z * a.getStepZ() >= 0 ? a : b;
            if (wrong(level, anchor, facing) <= 8) return new Object[]{anchor, facing};
        }
        return null;
    }

    public static void form(Level level, BlockPos anchor, Direction facing) {
        BlockState[] was = new BlockState[STATION.size()];
        for (int i = 0; i < STATION.size(); i++) was[i] = level.getBlockState(world(anchor, facing, STATION.get(i)));
        BlockPos node = world(anchor, facing, STATION.get(0));
        busy = true;
        try {
            level.setBlock(node, ModRegistry.AMBER_GENERATOR.get().defaultBlockState().setValue(AmberGeneratorBlock.FACING, facing), Block.UPDATE_ALL);
            if (level.getBlockEntity(node) instanceof AmberGeneratorBlock.Entity be) be.formed(was);
            for (int i = 1; i < STATION.size(); i++) {
                Cell c = STATION.get(i);
                BlockPos p = world(anchor, facing, c);
                level.setBlock(p, ModRegistry.GENERATOR_PART.get().defaultBlockState().setValue(GeneratorPartBlock.SHAPE, c.role() == Role.PILLAR ? 0 : 1), Block.UPDATE_ALL);
                if (level.getBlockEntity(p) instanceof GeneratorPartBlock.Entity pe) pe.setController(node);
            }
        } finally { busy = false; }
    }

    /** its blocks come back, except the broken one, which drops */
    public static void unform(Level level, BlockPos node, BlockPos broken) {
        if (busy || level.isClientSide) return;
        if (!(level.getBlockEntity(node) instanceof AmberGeneratorBlock.Entity be) || be.facing() == null) return;
        Direction facing = be.facing();
        be.stop();
        BlockPos anchor = node.below();
        BlockState[] was = be.originals();
        busy = true;
        try {
            for (int i = 0; i < STATION.size(); i++) {
                Cell c = STATION.get(i);
                BlockPos p = world(anchor, facing, c);
                BlockState back = was != null && i < was.length && was[i] != null ? was[i] : shown(c.role());
                if (p.equals(broken)) {
                    if (!back.isAir()) Block.popResource(level, p, new net.minecraft.world.item.ItemStack(back.getBlock().asItem()));
                    continue;
                }
                BlockState now = level.getBlockState(p);
                if (now.is(ModRegistry.AMBER_GENERATOR.get()) || now.is(ModRegistry.GENERATOR_PART.get())) level.setBlock(p, back, Block.UPDATE_ALL);
            }
        } finally { busy = false; }
    }

    private GenLayout() {}
}
