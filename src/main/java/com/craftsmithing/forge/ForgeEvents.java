package com.craftsmithing.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Crouch + right-click a blast furnace (forge), a pumpkin (training yard) or a wool seat (bounding station) with an empty hand to build the station. */
public final class ForgeEvents {
    public static void rightClick(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        if (e.getHand() != InteractionHand.MAIN_HAND || !p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()) return;
        if (com.craftsmithing.training.YardLayout.fits(com.craftsmithing.training.YardLayout.Role.HEAD, level.getBlockState(pos), true)) { yard(e, p, level, pos); return; }
        if (level.getBlockState(pos).is(net.minecraft.tags.BlockTags.WOOL)) { bounding(e, p, level, pos); return; }
        if (level.getBlockState(pos).is(com.craftsmithing.ModRegistry.GEM_BLOCKS.get("amber").get())) { generator(e, p, level, pos); return; }
        if (!level.getBlockState(pos).is(Blocks.BLAST_FURNACE)) return;
        Direction facing = ForgeLayout.bestFacing(level, pos);
        int wrong = ForgeLayout.wrong(level, pos, facing);
        if (wrong > 20) return;   // nothing like a forge here: it's just a blast furnace
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        if (wrong > 0) { p.displayClientMessage(Component.translatable("message.craftsmithing.forge.wrong", wrong), true); return; }
        ForgeLayout.form(level, pos, facing);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
        level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.6f, 0.6f);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 1.2, 1.0, 1.2, 0.02);
        p.displayClientMessage(Component.translatable("message.craftsmithing.forge.built"), true);
    }

    /** crouch + right-click the training dummy's pumpkin head: build the training yard */
    private static void yard(PlayerInteractEvent.RightClickBlock e, Player p, Level level, BlockPos head) {
        BlockPos anchor = head.below(3);
        Direction facing = com.craftsmithing.training.YardLayout.facing(level, head, p.position());
        int wrong = com.craftsmithing.training.YardLayout.wrong(level, anchor, facing);
        if (wrong > 8) return;   // just a pumpkin
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        if (wrong > 0) { p.displayClientMessage(Component.translatable("message.craftsmithing.training.wrong", wrong), true); return; }
        com.craftsmithing.training.YardLayout.form(level, anchor, facing);
        level.playSound(null, head, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1f, 0.6f);
        level.playSound(null, head, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1f, 0.8f);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, head.getX() + 0.5, head.getY(), head.getZ() + 0.5, 20, 0.8, 1.2, 0.8, 0.02);
        p.displayClientMessage(Component.translatable("message.craftsmithing.training.built"), true);
    }

    /** crouch + right-click one of the bounding station's wool seats: build it */
    private static void bounding(PlayerInteractEvent.RightClickBlock e, Player p, Level level, BlockPos wool) {
        Object[] found = com.craftsmithing.bonding.BondLayout.find(level, wool, p.position());
        if (found == null) return;   // just wool
        BlockPos anchor = (BlockPos) found[0];
        Direction facing = (Direction) found[1];
        int wrong = com.craftsmithing.bonding.BondLayout.wrong(level, anchor, facing);
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        if (wrong > 0) { p.displayClientMessage(Component.translatable("message.craftsmithing.bonding.missing", wrong), true); return; }
        com.craftsmithing.bonding.BondLayout.form(level, anchor, facing);
        level.playSound(null, wool, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1f, 0.8f);
        level.playSound(null, wool, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1.2f);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HEART, anchor.getX() + 0.5, anchor.getY() + 1.5, anchor.getZ() + 0.5, 8, 1.0, 0.4, 1.0, 0.02);
        p.displayClientMessage(Component.translatable("message.craftsmithing.bonding.built"), true);
    }

    /** crouch + right-click the amber on top of one of the resource generator's pillars: build it */
    private static void generator(PlayerInteractEvent.RightClickBlock e, Player p, Level level, BlockPos top) {
        Object[] found = com.craftsmithing.harvest.GenLayout.find(level, top, p.position());
        if (found == null) return;   // just amber
        BlockPos anchor = (BlockPos) found[0];
        Direction facing = (Direction) found[1];
        int wrong = com.craftsmithing.harvest.GenLayout.wrong(level, anchor, facing);
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        if (wrong > 0) { p.displayClientMessage(Component.translatable("message.craftsmithing.harvest.missing", wrong), true); return; }
        com.craftsmithing.harvest.GenLayout.form(level, anchor, facing);
        level.playSound(null, top, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 0.8f);
        level.playSound(null, top, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6f, 1.4f);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.WAX_ON, anchor.getX() + 0.5, anchor.getY() + 1.5, anchor.getZ() + 0.5, 30, 1.0, 0.8, 1.0, 0.5);
        p.displayClientMessage(Component.translatable("message.craftsmithing.harvest.built"), true);
    }

    private ForgeEvents() {}
}
