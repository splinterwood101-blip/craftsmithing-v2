package com.craftsmithing.item;

import com.craftsmithing.Craftsmithing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The sledgehammer's smash: breaking a stone- or wood-type block (block tag craftsmithing:mineable/sledgehammer) also
 * breaks the four around it on the face you hit, a plus shape of five. Nothing drops; it's for clearing, not mining.
 * One durability per block. Blocks with something inside (chests, furnaces, stations) are left alone.
 */
public final class SledgeSmash {
    public static final TagKey<Block> SMASHES = TagKey.create(Registries.BLOCK, Craftsmithing.id("mineable/sledgehammer"));

    public static void breakBlock(BlockEvent.BreakEvent e) {
        Player p = e.getPlayer();
        ItemStack s = p.getMainHandItem();
        if (CraftedPickaxeItem.kind(s) != ToolKind.SLEDGEHAMMER || CraftedPickaxeItem.broken(s) || !(e.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = e.getPos();
        if (!smashable(level, pos, s)) return;
        e.setCanceled(true); // we break it ourselves, without drops
        HitResult hit = p.pick(p.blockInteractionRange(), 1, false);
        Direction face = hit instanceof BlockHitResult b && b.getBlockPos().equals(pos) ? b.getDirection() : Direction.UP;
        smash(level, pos, p, s);
        for (Direction d : Direction.values()) {
            if (d.getAxis() == face.getAxis()) continue;
            BlockPos n = pos.relative(d);
            if (smashable(level, n, s) && level.mayInteract(p, n)) smash(level, n, p, s);
        }
    }

    static boolean smashable(ServerLevel level, BlockPos pos, ItemStack s) {
        BlockState st = level.getBlockState(pos);
        return st.is(SMASHES) && !st.hasBlockEntity() && st.getDestroySpeed(level, pos) >= 0 && s.isCorrectToolForDrops(st);
    }

    static void smash(ServerLevel level, BlockPos pos, Player p, ItemStack s) {
        level.destroyBlock(pos, false, p);
        if (!p.isCreative()) s.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
    }

    private SledgeSmash() {}
}
