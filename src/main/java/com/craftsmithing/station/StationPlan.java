package com.craftsmithing.station;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.bonding.BondLayout;
import com.craftsmithing.forge.ForgeLayout;
import com.craftsmithing.training.YardLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** The stations the Tier 1 Station Blueprints can show the outline of. */
public enum StationPlan {
    FORGE("forge"), TRAINING_YARD("training_yard"), BOUNDING_STATION("bounding_station"), RESOURCE_GENERATOR("resource_generator");

    public final String id;
    StationPlan(String id) { this.id = id; }

    /** one block of the outline: where, what goes there, and whether it's already right */
    public record Spot(BlockPos pos, BlockState shown, boolean ok) {}

    /** anchor: the block above the one right-clicked (the forge's blast furnace, or the middle of the yard's floor) */
    public List<Spot> spots(Level level, BlockPos anchor, Direction facing) {
        List<Spot> out = new ArrayList<>();
        if (this == FORGE) {
            for (ForgeLayout.Cell c : ForgeLayout.CELLS) {
                BlockPos p = ForgeLayout.world(anchor, facing, c);
                out.add(new Spot(p, ForgeLayout.shown(c.role(), facing), ForgeLayout.fits(c.role(), level.getBlockState(p))));
            }
        } else if (this == RESOURCE_GENERATOR) {
            for (com.craftsmithing.harvest.GenLayout.Cell c : com.craftsmithing.harvest.GenLayout.CELLS) {
                if (c.role() == com.craftsmithing.harvest.GenLayout.Role.NODE) continue;   // the gap stays empty
                BlockPos p = com.craftsmithing.harvest.GenLayout.world(anchor, facing, c);
                BlockState now = level.getBlockState(p);
                boolean ok = com.craftsmithing.harvest.GenLayout.fits(c.role(), now) || (c.role().built() && now.is(ModRegistry.GENERATOR_PART.get()));
                out.add(new Spot(p, com.craftsmithing.harvest.GenLayout.shown(c.role()), ok));
            }
        } else if (this == BOUNDING_STATION) {
            int a = 0, b = 0;
            for (BondLayout.Cell c : BondLayout.CELLS) {
                BlockState s = level.getBlockState(BondLayout.world(anchor, facing, c));
                if (BondLayout.fits(c.role(), s, true)) a++;
                if (BondLayout.fits(c.role(), s, false)) b++;
            }
            boolean aTopaz = a >= b;
            for (BondLayout.Cell c : BondLayout.CELLS) {
                BlockPos p = BondLayout.world(anchor, facing, c);
                BlockState now = level.getBlockState(p);
                boolean ok = BondLayout.fits(c.role(), now, aTopaz) || (c.role().seat() && (now.is(ModRegistry.BOUNDING_STATION.get()) || now.is(ModRegistry.BOUNDING_SEAT.get())));
                out.add(new Spot(p, BondLayout.shown(c.role(), aTopaz), ok));
            }
        } else {
            // the gem corners can go either way round: go by whichever way has more right already
            int a = 0, b = 0;
            for (YardLayout.Cell c : YardLayout.CELLS) {
                BlockState s = level.getBlockState(YardLayout.world(anchor, facing, c));
                if (YardLayout.fits(c.role(), s, true)) a++;
                if (YardLayout.fits(c.role(), s, false)) b++;
            }
            boolean aRuby = a >= b;
            for (YardLayout.Cell c : YardLayout.CELLS) {
                BlockPos p = YardLayout.world(anchor, facing, c);
                BlockState shown = YardLayout.shown(c.role(), facing);
                if (!aRuby && c.role() == YardLayout.Role.CORNER_A) shown = YardLayout.shown(YardLayout.Role.CORNER_B, facing);
                else if (!aRuby && c.role() == YardLayout.Role.CORNER_B) shown = YardLayout.shown(YardLayout.Role.CORNER_A, facing);
                out.add(new Spot(p, shown, YardLayout.fits(c.role(), level.getBlockState(p), aRuby)));
            }
        }
        return out;
    }

    /** has the station here been built? */
    public boolean built(Level level, BlockPos anchor) {
        if (this == FORGE) return level.getBlockState(anchor).is(ModRegistry.FORGE.get());
        if (this == RESOURCE_GENERATOR) return level.getBlockState(anchor.above()).is(ModRegistry.AMBER_GENERATOR.get());
        if (this == BOUNDING_STATION) {
            for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(anchor.above().relative(d)).is(ModRegistry.BOUNDING_STATION.get())) return true;
            return false;
        }
        return level.getBlockState(anchor.above()).is(ModRegistry.TRAINING_YARD.get());
    }

    /** the block to crouch + right-click to build it */
    public String keyBlock() { return switch (this) { case FORGE -> "block.minecraft.blast_furnace"; case TRAINING_YARD -> "block.minecraft.pumpkin"; case BOUNDING_STATION -> "block.minecraft.white_wool"; case RESOURCE_GENERATOR -> "block.craftsmithing.amber_block"; }; }
}
