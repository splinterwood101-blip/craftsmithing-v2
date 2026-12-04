package com.craftsmithing.training;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.TrainingYardBlock;
import com.craftsmithing.block.YardPartBlock;
import com.craftsmithing.mana.Mana;
import com.craftsmithing.net.Packets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Training at the training yard: the dummy winds up an attack from one arm or down the middle, and you interrupt it by
 * hitting that part (a sword where your crosshair is, an arrow where it lands). Each block earns the weapon in your
 * hand 1 training XP. Every attack tires you, taking 2 from your most mana until you sleep; a miss takes 10.
 * Training costs no arrows and no durability.
 */
public final class Training {
    public static final int SWING_COST = 2, MISS_COST = 10;
    /** who is training where (server side) */
    private static final Map<UUID, BlockPos> SESSIONS = new HashMap<>();

    public static boolean trainable(ItemStack s) {
        return s.getItem() instanceof com.craftsmithing.item.CraftedSwordItem || s.getItem() instanceof com.craftsmithing.item.CraftedBowItem;
    }

    public static int xp(ItemStack s) { return s.getOrDefault(ModRegistry.TRAINING_XP.get(), 0); }

    public static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.craftsmithing.training." + key, args), true);
    }

    /** the dummy talks (it's alive, after all) */
    public static void dummySays(Player p, String key) {
        p.displayClientMessage(Component.translatable("message.craftsmithing.training.dummy", Component.translatable("message.craftsmithing.training.dummy." + key))
                .withStyle(ChatFormatting.GOLD), false);
    }

    public static void begin(Player p, BlockPos post) {
        SESSIONS.put(p.getUUID(), post);
        if (p instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new Packets.TrainingState(true));
        say(p, "start");
        p.level().playSound(null, post, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1f, 0.8f);
    }

    public static void end(Player p) {
        SESSIONS.remove(p.getUUID());
        if (p instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new Packets.TrainingState(false));
    }

    /** Escape was pressed */
    public static void stop(ServerPlayer p) {
        BlockPos post = SESSIONS.get(p.getUUID());
        if (post != null && p.level().getBlockEntity(post) instanceof TrainingYardBlock.Entity be) be.stop();
        else end(p);
    }

    public static void blocked(Player p) {
        ItemStack w = p.getMainHandItem();
        int xp = xp(w) + 1;
        w.set(ModRegistry.TRAINING_XP.get(), xp);
        Mana.tire(p, SWING_COST);
        p.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 1.2f);
        p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 1.4f);
        say(p, "blocked", xp);
    }

    public static void missed(Player p, String why) {
        Mana.tire(p, MISS_COST);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1f, 0.7f);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1f, 0.8f);
        say(p, why);
    }

    public static void swing(Player p) { Mana.tire(p, SWING_COST); }

    /** which part of the dummy a point is on: its +x arm, its -x arm, or the middle (model x more than 5 px out) */
    public static int side(TrainingYardBlock.Entity be, Vec3 at) {
        Direction across = be.facing().getClockWise();
        BlockPos post = be.getBlockPos();
        double dx = at.x - (post.getX() + 0.5), dz = at.z - (post.getZ() + 0.5);
        double mx = (dx * across.getStepX() + dz * across.getStepZ()) * 16;
        return mx > 5 ? TrainingYardBlock.Entity.PLUS : mx < -5 ? TrainingYardBlock.Entity.MINUS : TrainingYardBlock.Entity.MIDDLE;
    }

    /** the dummy's post for any of its blocks, or null */
    private static BlockPos post(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(ModRegistry.TRAINING_YARD.get())) return pos;
        if (s.is(ModRegistry.YARD_PART.get())) return YardPartBlock.post(level, pos);
        return null;
    }

    /** a sword swing at the dummy while training: a hit instead of mining it */
    public static void leftClick(PlayerInteractEvent.LeftClickBlock e) {
        Player p = e.getEntity();
        Level level = e.getLevel();
        BlockPos post = post(level, e.getPos());
        if (post == null || !(level.getBlockEntity(post) instanceof TrainingYardBlock.Entity be) || !p.getUUID().equals(be.trainer)) return;
        e.setCanceled(true);
        if (level.isClientSide || e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(p.blockInteractionRange() + 1));
        BlockState s = level.getBlockState(e.getPos());
        BlockHitResult hit = s.getShape(level, e.getPos()).clip(eye, end, e.getPos());
        Vec3 at = hit != null ? hit.getLocation() : Vec3.atCenterOf(e.getPos());
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        be.hit(p, side(be, at));
    }

    /** an arrow at the dummy while training: a hit, and the arrow comes back */
    public static void arrow(ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof AbstractArrow a) || !(a.getOwner() instanceof Player p) || a.level().isClientSide) return;
        if (e.getRayTraceResult().getType() != HitResult.Type.BLOCK || !(e.getRayTraceResult() instanceof BlockHitResult bhr)) return;
        Level level = a.level();
        BlockPos post = post(level, bhr.getBlockPos());
        if (post == null || !(level.getBlockEntity(post) instanceof TrainingYardBlock.Entity be) || !p.getUUID().equals(be.trainer)) return;
        e.setCanceled(true);
        be.hit(p, side(be, bhr.getLocation()));
        if (a.pickup == AbstractArrow.Pickup.ALLOWED) {
            ItemStack back = a.getPickupItemStackOrigin().copy();
            if (!back.isEmpty() && !p.getInventory().add(back)) p.drop(back, false);
        }
        ItemStack bow = p.getMainHandItem();
        if (bow.getItem() instanceof com.craftsmithing.item.CraftedBowItem && bow.isDamaged()) bow.setDamageValue(bow.getDamageValue() - 1);
        a.discard();
    }

    private Training() {}
}
