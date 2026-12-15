package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.entity.SpewerShot;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SwordParts;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The alchemist's primitive spewer: fan (top slot), body (middle) and tank (bottom). Two modes, swapped with R:
 * suck (hold right-click near water to fill the tank; the water is never used up) and fire (hold right-click to spray
 * a stream). With all three parts iron, lead or silver it can also suck up lava. The fan sets how fast it sucks and
 * fires; the body and tank set its durability (one point per shot). Parts stored as SwordParts: blade = fan,
 * hilt = body, grip = tank.
 */
public class SpewerItem extends Item {
    public static final int CAPACITY = 50;
    public static final double SUCK_RANGE = 4;

    /** what's in the tank ("", "water" or "lava"), how much, and whether it's set to fire (else suck) */
    public record Tank(String fluid, int amount, boolean firing) {
        public static final Tank EMPTY = new Tank("", 0, false);
        public static final Codec<Tank> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("fluid").forGetter(Tank::fluid),
                Codec.INT.fieldOf("amount").forGetter(Tank::amount),
                Codec.BOOL.fieldOf("firing").forGetter(Tank::firing)).apply(i, Tank::new));
        public static final StreamCodec<ByteBuf, Tank> STREAM = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Tank::fluid, ByteBufCodecs.VAR_INT, Tank::amount, ByteBufCodecs.BOOL, Tank::firing, Tank::new);
        public boolean lava() { return "lava".equals(fluid); }
    }

    public SpewerItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial fan, PartMaterial body, PartMaterial tank) {
        ItemStack s = new ItemStack(ModRegistry.PRIMITIVE_SPEWER.get());
        s.set(ModRegistry.SPEWER_PARTS.get(), new SwordParts(fan.id, body.id, tank.id));
        s.set(ModRegistry.SPEWER_TANK_CONTENTS.get(), Tank.EMPTY);
        s.set(DataComponents.MAX_DAMAGE, durability(body, tank) + 1); // the last point is "worn out"
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        return s;
    }

    /** shots before it wears out: the body and the tank */
    public static int durability(PartMaterial body, PartMaterial tank) { return body.durability + tank.durability + 20; }

    /** ticks between shots (and between two sips while sucking): the fan */
    public static int interval(PartMaterial fan) {
        return switch (fan) {
            case WOOD -> 10; case STONE, HORN -> 9; case GOLD -> 8; case COPPER -> 7; case TIN, LEAD -> 6; case IRON, SILVER -> 5;
        };
    }

    public static int suckInterval(PartMaterial fan) { return Math.max(2, interval(fan) / 2); }

    /** lava runs through every part, so all three must be iron, lead or silver */
    public static boolean lavaProof(SwordParts p) { return p.bladeMat().grade() >= 2 && p.hiltMat().grade() >= 2 && p.gripMat().grade() >= 2; }

    public static SwordParts parts(ItemStack s) { return s.getOrDefault(ModRegistry.SPEWER_PARTS.get(), new SwordParts("wood", "wood", "wood")); }
    public static Tank tank(ItemStack s) { return s.getOrDefault(ModRegistry.SPEWER_TANK_CONTENTS.get(), Tank.EMPTY); }
    public static boolean broken(ItemStack s) { return s.isDamageableItem() && s.getDamageValue() >= s.getMaxDamage() - 1; }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }
    /** the tank changes every shot or sip; that mustn't stop you spraying */
    @Override public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) { return newStack.getItem() instanceof SpewerItem; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slotChanged) { return slotChanged || !b.is(a.getItem()); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        Tank t = tank(s);
        if (broken(s)) { tell(p, "spewer_broken"); return InteractionResultHolder.fail(s); }
        if (t.firing() && t.amount() <= 0) { tell(p, "spewer_empty"); return InteractionResultHolder.fail(s); }
        if (!t.firing() && t.amount() >= CAPACITY) { tell(p, "spewer_full"); return InteractionResultHolder.fail(s); }
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
        if (level.isClientSide || !(e instanceof Player p)) return;
        int ticks = getUseDuration(s, e) - left;
        SwordParts parts = parts(s);
        Tank t = tank(s);
        if (t.firing()) {
            if (ticks % interval(parts.bladeMat()) == 0) fire(level, p, s, parts, t);
        } else if (ticks % suckInterval(parts.bladeMat()) == 0) suck(level, p, s, parts, t);
    }

    private static void fire(Level level, Player p, ItemStack s, SwordParts parts, Tank t) {
        if (t.amount() <= 0 || broken(s)) { tell(p, broken(s) ? "spewer_broken" : "spewer_empty"); p.stopUsingItem(); return; }
        SpewerShot shot = new SpewerShot(level, p, t.lava(), interval(parts.bladeMat()));
        shot.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.1f, 3.0f);
        level.addFreshEntity(shot);
        int left = t.amount() - 1;
        s.set(ModRegistry.SPEWER_TANK_CONTENTS.get(), new Tank(left > 0 ? t.fluid() : "", left, true));
        if (!p.getAbilities().instabuild) s.setDamageValue(s.getDamageValue() + 1);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), t.lava() ? SoundEvents.BLAZE_SHOOT : SoundEvents.GENERIC_SPLASH,
                SoundSource.PLAYERS, t.lava() ? 0.25f : 0.35f, 1.3f + level.random.nextFloat() * 0.3f);
        if (left <= 0) { tell(p, "spewer_empty"); p.stopUsingItem(); }
    }

    private static void suck(Level level, Player p, ItemStack s, SwordParts parts, Tank t) {
        if (t.amount() >= CAPACITY) { tell(p, "spewer_full"); p.stopUsingItem(); return; }
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(SUCK_RANGE)), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, p));
        BlockPos at = null;
        FluidState fs = null;
        if (hit.getType() == HitResult.Type.BLOCK) { at = hit.getBlockPos(); fs = level.getFluidState(at); }
        if ((fs == null || fs.isEmpty()) && p.isEyeInFluid(FluidTags.WATER)) { at = BlockPos.containing(eye); fs = level.getFluidState(at); }
        if (fs == null || fs.isEmpty()) return; // keep sucking at nothing until you aim at something
        String fluid = fs.is(FluidTags.WATER) ? "water" : fs.is(FluidTags.LAVA) ? "lava" : "";
        if (fluid.isEmpty()) return;
        if (fluid.equals("lava") && !lavaProof(parts)) { tell(p, "spewer_too_weak"); p.stopUsingItem(); return; }
        if (!t.fluid().isEmpty() && !t.fluid().equals(fluid)) { tell(p, "spewer_mixed"); p.stopUsingItem(); return; }
        // the source isn't used up: a single block of water is an endless supply
        int amount = t.amount() + 1;
        s.set(ModRegistry.SPEWER_TANK_CONTENTS.get(), new Tank(fluid, amount, false));
        p.displayClientMessage(Component.translatable("tooltip.craftsmithing.spewer_contents", Component.translatable("fluid.craftsmithing." + fluid), amount, CAPACITY)
                .withStyle(fluid.equals("lava") ? ChatFormatting.GOLD : ChatFormatting.AQUA), true);
        if (level instanceof ServerLevel sl) {
            Vec3 from = Vec3.atCenterOf(at), mouth = eye.add(p.getLookAngle().scale(0.8)).subtract(0, 0.3, 0);
            for (int i = 0; i < 3; i++) {
                Vec3 o = from.add((level.random.nextDouble() - 0.5) * 0.8, 0.4, (level.random.nextDouble() - 0.5) * 0.8);
                Vec3 d = mouth.subtract(o);
                sl.sendParticles(fluid.equals("lava") ? ParticleTypes.FLAME : ParticleTypes.SPLASH, o.x, o.y, o.z, 0, d.x, d.y, d.z, 0.12);
            }
        }
        if (amount % 4 == 0) level.playSound(null, p.getX(), p.getY(), p.getZ(), fluid.equals("lava") ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL,
                SoundSource.PLAYERS, 0.3f, 1.4f + level.random.nextFloat() * 0.3f);
        if (amount >= CAPACITY) { tell(p, "spewer_full"); p.stopUsingItem(); }
    }

    /** R: swap between sucking and firing */
    public static void toggle(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (!(s.getItem() instanceof SpewerItem)) return;
        Tank t = tank(s);
        if (p.isUsingItem()) p.stopUsingItem();
        s.set(ModRegistry.SPEWER_TANK_CONTENTS.get(), new Tank(t.fluid(), t.amount(), !t.firing()));
        p.displayClientMessage(Component.translatable(t.firing() ? "tooltip.craftsmithing.spewer_mode_suck" : "tooltip.craftsmithing.spewer_mode_fire")
                .withStyle(ChatFormatting.YELLOW), true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.4f, 1.6f);
    }

    private static void tell(Player p, String key) {
        p.displayClientMessage(Component.translatable("tooltip.craftsmithing." + key).withStyle(ChatFormatting.RED), true);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        Tank t = tank(s);
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable(t.firing() ? "tooltip.craftsmithing.spewer_mode_fire" : "tooltip.craftsmithing.spewer_mode_suck").withStyle(ChatFormatting.YELLOW));
        tip.add(t.amount() <= 0 ? Component.translatable("tooltip.craftsmithing.spewer_tank_empty", CAPACITY).withStyle(ChatFormatting.GRAY)
                : Component.translatable("tooltip.craftsmithing.spewer_contents", Component.translatable("fluid.craftsmithing." + t.fluid()), t.amount(), CAPACITY)
                .withStyle(t.lava() ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        tip.add(Component.translatable("tooltip.craftsmithing.spewer_rate", String.format("%.1f", 20f / interval(p.bladeMat()))).withStyle(ChatFormatting.GREEN));
        tip.add(Component.translatable(lavaProof(p) ? "tooltip.craftsmithing.spewer_lava" : "tooltip.craftsmithing.spewer_water_only").withStyle(ChatFormatting.GREEN));
        tip.add(Component.translatable("tooltip.craftsmithing.spewer_fan", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.spewer_body", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.spewer_tank", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.spewer_keys").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
