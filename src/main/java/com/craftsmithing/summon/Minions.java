package com.craftsmithing.summon;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.compat.CuriosCompat;
import com.craftsmithing.compat.Quivers;
import com.craftsmithing.entity.MaterialMan;
import com.craftsmithing.item.SummonStaffItem;
import com.craftsmithing.item.SummonerRingItem;
import com.craftsmithing.part.MinionParts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Minion slots, summoning and respawn cooldowns.
 * Everyone has 1 slot; a summoner ring adds 1. A slot is busy while its minion is alive, and after it dies it stays
 * busy until the minion's respawn cooldown runs out. Minions go away (no cooldown) when their owner logs off or no
 * longer carries a staff with a minion bound to it.
 */
public final class Minions {
    public static int slots(Player p) {
        boolean ring = Quivers.curios() ? !CuriosCompat.find(p, s -> s.getItem() instanceof SummonerRingItem).isEmpty()
                : p.getOffhandItem().getItem() instanceof SummonerRingItem;
        return 1 + (ring ? 1 : 0);
    }

    public static List<MaterialMan> active(ServerPlayer p) {
        List<MaterialMan> out = new ArrayList<>();
        for (MaterialMan m : p.serverLevel().getEntities(ModRegistry.MATERIAL_MAN.get(), m -> true))
            if (m.isAlive() && p.getUUID().equals(m.getOwnerUUID())) out.add(m);
        return out;
    }

    /** end times (game time) of respawn cooldowns still running; old ones are dropped */
    public static List<Long> cooldowns(ServerPlayer p) {
        long now = p.serverLevel().getGameTime();
        List<Long> left = new ArrayList<>();
        for (long t : p.getData(ModRegistry.MINION_COOLDOWNS.get())) if (t > now) left.add(t);
        p.setData(ModRegistry.MINION_COOLDOWNS.get(), List.copyOf(left));
        return left;
    }

    public static void addCooldown(ServerPlayer p, int ticks) {
        List<Long> l = new ArrayList<>(cooldowns(p));
        l.add(p.serverLevel().getGameTime() + ticks);
        p.setData(ModRegistry.MINION_COOLDOWNS.get(), List.copyOf(l));
    }

    public static int free(ServerPlayer p) { return slots(p) - active(p).size() - cooldowns(p).size(); }

    /** whether one more minion can be summoned now; if not and tell is set, says why on the action bar */
    public static boolean canSummon(ServerPlayer p, boolean tell) {
        if (free(p) > 0) return true;
        if (tell) {
            List<Long> cd = cooldowns(p);
            if (!cd.isEmpty() && active(p).size() + cd.size() <= slots(p)) {
                long soonest = cd.stream().mapToLong(Long::longValue).min().orElse(0) - p.serverLevel().getGameTime();
                p.displayClientMessage(Component.translatable("message.craftsmithing.summon.cooldown", (soonest + 19) / 20), true);
            } else p.displayClientMessage(Component.translatable("message.craftsmithing.summon.full", slots(p)), true);
        }
        return false;
    }

    /** summon one Material Man from this staff, if there's a free slot */
    public static void summon(ServerPlayer p, ItemStack staff) {
        MinionParts parts = SummonStaffItem.minion(staff);
        if (parts == null || SummonStaffItem.broken(staff)) { p.stopUsingItem(); return; }
        if (!canSummon(p, true)) { p.stopUsingItem(); return; }
        ServerLevel level = p.serverLevel();
        MaterialMan m = ModRegistry.MATERIAL_MAN.get().create(level);
        if (m == null) return;
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 at = p.position().add(look.scale(1.5)).add(look.z * (active(p).size() % 2 == 0 ? 0.8 : -0.8), 0, -look.x * (active(p).size() % 2 == 0 ? 0.8 : -0.8));
        BlockPos ground = BlockPos.containing(at);
        if (!level.getBlockState(ground).getCollisionShape(level, ground).isEmpty()) at = at.add(0, 1, 0);
        m.moveTo(at.x, Math.floor(at.y), at.z, p.getYRot(), 0);
        m.setup(p, parts, SummonStaffItem.stats(staff).minionDamageBonus());
        level.addFreshEntity(m);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + 0.5, m.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
        level.playSound(null, m.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8f, 1.2f);
        staff.hurtAndBreak(1, p, p.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        int used = active(p).size();
        p.displayClientMessage(Component.translatable("message.craftsmithing.summon.done", used, slots(p)), true);
        if (free(p) <= 0) p.stopUsingItem();
    }

    /** whether the player carries a staff with a minion bound to it (minions need one to stay) */
    public static boolean hasBoundStaff(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof SummonStaffItem && SummonStaffItem.minion(s) != null) return true;
        }
        return p.containerMenu != null && p.containerMenu.getCarried().getItem() instanceof SummonStaffItem;
    }

    private Minions() {}
}
