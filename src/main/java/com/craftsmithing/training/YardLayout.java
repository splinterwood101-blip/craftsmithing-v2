package com.craftsmithing.training;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.TrainingYardBlock;
import com.craftsmithing.block.YardPartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier 1 training yard: a 3x3 floor (hay in a plus, blocks of ruby and emerald on opposite corners), a fence post
 * on it, then hay with a fence either side for arms, then a pumpkin head. The floor stays as it is; the dummy above
 * it becomes the model. Cells in model space: x across (the arms), y up from the floor, z front (-1) to back (1).
 */
public final class YardLayout {
    public enum Role { HAY, CORNER_A, CORNER_B, POST, TORSO, ARM, HEAD;
        public boolean dummy() { return this == POST || this == TORSO || this == ARM || this == HEAD; }
    }
    public record Cell(int x, int y, int z, Role role) {}

    public static final List<Cell> CELLS = new ArrayList<>();
    static {
        for (int z = -1; z <= 1; z++) for (int x = -1; x <= 1; x++) {
            Role r = x == 0 || z == 0 ? Role.HAY : x == z ? Role.CORNER_A : Role.CORNER_B;
            CELLS.add(new Cell(x, 0, z, r));
        }
        CELLS.add(new Cell(0, 1, 0, Role.POST));
        CELLS.add(new Cell(0, 2, 0, Role.TORSO));
        CELLS.add(new Cell(-1, 2, 0, Role.ARM));
        CELLS.add(new Cell(1, 2, 0, Role.ARM));
        CELLS.add(new Cell(0, 3, 0, Role.HEAD));
    }

    public static boolean busy;

    /** anchor: the middle of the floor */
    public static BlockPos world(BlockPos anchor, Direction facing, Cell c) {
        return anchor.relative(facing.getClockWise(), c.x()).relative(facing, -c.z()).above(c.y());
    }

    private static boolean ruby(BlockState s) { return s.is(ModRegistry.GEM_BLOCKS.get("ruby").get()); }
    private static boolean emerald(BlockState s) { return s.is(Blocks.EMERALD_BLOCK); }

    /** does a cell hold the right block? aRuby: whether the A corners are the rubies */
    public static boolean fits(Role r, BlockState s, boolean aRuby) {
        return switch (r) {
            case HAY, TORSO -> s.is(Blocks.HAY_BLOCK);
            case CORNER_A -> aRuby ? ruby(s) : emerald(s);
            case CORNER_B -> aRuby ? emerald(s) : ruby(s);
            case POST, ARM -> s.is(BlockTags.WOODEN_FENCES);
            case HEAD -> s.is(Blocks.PUMPKIN) || s.is(Blocks.CARVED_PUMPKIN) || s.is(Blocks.JACK_O_LANTERN);
        };
    }

    public static BlockState shown(Role r, Direction facing) {
        return switch (r) {
            case HAY, TORSO -> Blocks.HAY_BLOCK.defaultBlockState();
            case CORNER_A -> ModRegistry.GEM_BLOCKS.get("ruby").get().defaultBlockState();
            case CORNER_B -> Blocks.EMERALD_BLOCK.defaultBlockState();
            case POST, ARM -> Blocks.OAK_FENCE.defaultBlockState();
            case HEAD -> Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
        };
    }

    /** how many blocks are wrong (either way round for the gem corners) */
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
            if (c.role().dummy()) continue;
            BlockState s = level.getBlockState(world(anchor, facing, c));
            if (!fits(c.role(), s, true)) a++;
            if (!fits(c.role(), s, false)) b++;
        }
        return a == 0 || b == 0;
    }

    /** which way the dummy faces: a carved pumpkin's face if it has one, otherwise towards the player */
    public static Direction facing(Level level, BlockPos head, Vec3 player) {
        BlockState h = level.getBlockState(head);
        // the arms run across the facing: find which axis the fences are on
        Direction f1, f2;
        if (level.getBlockState(head.below().east()).is(BlockTags.WOODEN_FENCES) || level.getBlockState(head.below().west()).is(BlockTags.WOODEN_FENCES)) { f1 = Direction.NORTH; f2 = Direction.SOUTH; }
        else { f1 = Direction.EAST; f2 = Direction.WEST; }
        if (h.hasProperty(HorizontalDirectionalBlock.FACING)) {
            Direction d = h.getValue(HorizontalDirectionalBlock.FACING);
            if (d == f1 || d == f2) return d;
        }
        Vec3 to = player.subtract(Vec3.atCenterOf(head));
        return to.x * f1.getStepX() + to.z * f1.getStepZ() >= 0 ? f1 : f2;
    }

    /** Builds the yard: the dummy's five blocks become one, the floor stays as it is. */
    public static void form(Level level, BlockPos anchor, Direction facing) {
        List<Cell> dummy = CELLS.stream().filter(c -> c.role().dummy()).toList();
        BlockState[] was = new BlockState[dummy.size()];
        for (int i = 0; i < dummy.size(); i++) was[i] = level.getBlockState(world(anchor, facing, dummy.get(i)));
        BlockPos post = anchor.above();
        busy = true;
        try {
            level.setBlock(post, ModRegistry.TRAINING_YARD.get().defaultBlockState().setValue(TrainingYardBlock.FACING, facing), Block.UPDATE_ALL);
            if (level.getBlockEntity(post) instanceof TrainingYardBlock.Entity be) be.formed(was);
            for (Cell c : dummy) {
                if (c.role() == Role.POST) continue;
                int shape = switch (c.role()) { case TORSO -> 0; case ARM -> facing.getAxis() == Direction.Axis.Z ? 1 : 2; default -> 3; };
                BlockPos p = world(anchor, facing, c);
                level.setBlock(p, ModRegistry.YARD_PART.get().defaultBlockState().setValue(YardPartBlock.SHAPE, shape), Block.UPDATE_ALL);
                if (level.getBlockEntity(p) instanceof YardPartBlock.Entity pe) pe.setController(post);
            }
        } finally { busy = false; }
    }

    /** Takes the dummy apart: its blocks come back, except the broken one, which drops as an item. */
    public static void unform(Level level, BlockPos post, BlockPos broken) {
        if (busy || level.isClientSide) return;
        TrainingYardBlock.Entity be = level.getBlockEntity(post) instanceof TrainingYardBlock.Entity e ? e : null;
        if (be == null || be.facing() == null) return;
        Direction facing = be.facing();
        BlockPos anchor = post.below();
        be.stop();
        List<Cell> dummy = CELLS.stream().filter(c -> c.role().dummy()).toList();
        BlockState[] was = be.originals();
        busy = true;
        try {
            for (int i = 0; i < dummy.size(); i++) {
                Cell c = dummy.get(i);
                BlockPos p = world(anchor, facing, c);
                BlockState back = was != null && i < was.length && was[i] != null ? was[i] : shown(c.role(), facing);
                if (p.equals(broken)) { Block.popResource(level, p, new net.minecraft.world.item.ItemStack(back.getBlock().asItem())); continue; }
                BlockState now = level.getBlockState(p);
                if (now.is(ModRegistry.YARD_PART.get()) || now.is(ModRegistry.TRAINING_YARD.get())) level.setBlock(p, back, Block.UPDATE_ALL);
            }
        } finally { busy = false; }
    }

    private YardLayout() {}
}
