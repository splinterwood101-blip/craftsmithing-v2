package com.craftsmithing.station;

import com.craftsmithing.ModRegistry;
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
    FORGE("forge"), TRAINING_YARD("training_yard");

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
        return this == FORGE ? level.getBlockState(anchor).is(ModRegistry.FORGE.get()) : level.getBlockState(anchor.above()).is(ModRegistry.TRAINING_YARD.get());
    }

    /** the block to crouch + right-click to build it */
    public String keyBlock() { return this == FORGE ? "blast_furnace" : "pumpkin"; }
}
