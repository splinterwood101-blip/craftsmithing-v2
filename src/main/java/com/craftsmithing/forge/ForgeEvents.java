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

/** Crouch + right-click a blast furnace with an empty hand to build the forge round it. */
public final class ForgeEvents {
    public static void rightClick(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        if (e.getHand() != InteractionHand.MAIN_HAND || !p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()) return;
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

    private ForgeEvents() {}
}
