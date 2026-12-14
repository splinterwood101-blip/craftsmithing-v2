package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.entity.PrimitiveGrenade;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SwordParts;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The primitive grenade: a lesser explosive (hurts, breaks no blocks). Right-click to throw; the lever pops off and it
 * goes off after a 3 second fuse, bouncing until then. Made at the Combination Station from a base, a trigger and a
 * filling: gunpowder (8 damage, 3 block radius) or redstone (5 damage, 2.5 block radius). The base's material matters:
 * heavier metals hit harder (lead hardest, but it doesn't throw as far), tin spreads wider, wood and stone are weak;
 * gold and silver casings keep their bonus against constructs and the paranormal. Grenades don't gain XP.
 * Parts are stored as SwordParts: blade = base, hilt = trigger, grip = filling ("gunpowder" or "redstone").
 */
public class PrimitiveGrenadeItem extends Item {
    public static final int FUSE = 60, COOLDOWN = 20, PER_CRAFT = 3;

    public PrimitiveGrenadeItem(Properties p) { super(p); }

    public static ItemStack make(String base, String trigger, String filling, int count) {
        ItemStack s = new ItemStack(ModRegistry.PRIMITIVE_GRENADE.get(), count);
        s.set(ModRegistry.GRENADE_PARTS.get(), new SwordParts(base, trigger, filling));
        return s;
    }

    public static SwordParts parts(ItemStack s) { return s.getOrDefault(ModRegistry.GRENADE_PARTS.get(), new SwordParts("iron", "iron", "gunpowder")); }
    public static boolean redstone(SwordParts p) { return "redstone".equals(p.grip()); }

    static float casing(PartMaterial m) {
        return switch (m) {
            case WOOD -> 0.7f; case HORN -> 0.6f; case STONE -> 0.85f; case TIN -> 0.9f; case IRON -> 1.1f; case LEAD -> 1.25f; default -> 1f;
        };
    }

    public static float damage(SwordParts p) { return (redstone(p) ? 5 : 8) * casing(p.bladeMat()); }
    public static float radius(SwordParts p) { return (redstone(p) ? 2.5f : 3f) + (p.bladeMat() == PartMaterial.TIN ? 0.5f : 0); }
    public static float throwSpeed(SwordParts p) { return p.bladeMat() == PartMaterial.LEAD ? 0.8f : p.bladeMat() == PartMaterial.WOOD ? 1.1f : 1f; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.6f, 1.6f);
        if (!level.isClientSide) {
            PrimitiveGrenade g = new PrimitiveGrenade(level, player);
            g.setItem(stack.copyWithCount(1));
            g.shootFromRotation(player, player.getXRot(), player.getYRot(), -5, throwSpeed(parts(stack)), 1f);
            level.addFreshEntity(g);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        tip.add(Component.translatable("tooltip.craftsmithing.grenade_stats", String.format("%.1f", damage(p)), String.format("%.1f", radius(p))).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.grenade_fuse", FUSE / 20).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.grenade_base", p.bladeMat().displayName()));
        tip.add(Component.translatable("tooltip.craftsmithing.grenade_trigger", p.hiltMat().displayName()));
        tip.add(Component.translatable("tooltip.craftsmithing.grenade_filling", Component.translatable(redstone(p) ? "item.minecraft.redstone" : "item.minecraft.gunpowder")));
    }
}
