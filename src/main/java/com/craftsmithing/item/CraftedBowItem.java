package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.BowStats;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.StringMaterial;
import com.craftsmithing.part.SwordParts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * A bow put together at the combination station from limbs, a string and a tool rod (the grip). The limbs decide how
 * hard it shoots and how long it takes to draw. Arrows come from your hands, then your quiver, then your inventory.
 * Like the other crafted tools it never breaks: at 0 durability it won't shoot until it's repaired.
 */
public class CraftedBowItem extends BowItem {
    public CraftedBowItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial limbs, String string, PartMaterial grip) {
        ItemStack s = new ItemStack(ModRegistry.CRAFTED_BOW.get());
        s.set(ModRegistry.BOW_PARTS.get(), new SwordParts(limbs.id, string, grip.id));
        s.set(DataComponents.MAX_DAMAGE, BowStats.of(limbs, grip).durability() + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        return s;
    }

    /** limbs, string, grip */
    public static SwordParts parts(ItemStack s) {
        return s.getOrDefault(ModRegistry.BOW_PARTS.get(), new SwordParts("wood", StringMaterial.PLAIN, "wood"));
    }

    public static boolean broken(ItemStack s) { return CraftedSwordItem.broken(s); }

    /** How far drawn the bow is, 0..1, after holding it for this many ticks (vanilla's curve, stretched to the bow's draw time). */
    public static float power(int ticks, int drawTicks) {
        float f = ticks / (float) drawTicks;
        f = (f * f + f * 2.0f) / 3.0f;
        return Math.min(f, 1.0f);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (broken(s)) return InteractionResultHolder.fail(s);
        return super.use(level, player, hand);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || broken(stack)) return;
        ItemStack ammo = player.getProjectile(stack);
        if (ammo.isEmpty()) return;
        int ticks = getUseDuration(stack, entity) - timeLeft;
        ticks = EventHooks.onArrowLoose(stack, level, player, ticks, true);
        if (ticks < 0) return;
        BowStats st = parts(stack).bowStats();
        float f = power(ticks, st.drawTicks());
        if (f < 0.1f) return;
        List<ItemStack> arrows = draw(stack, ammo, player);
        if (level instanceof ServerLevel sl && !arrows.isEmpty())
            shoot(sl, player, player.getUsedItemHand(), stack, arrows, f * 3.0f * st.power(), 1.0f, f == 1.0f, null);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                1.0f, 1.0f / (level.getRandom().nextFloat() * 0.4f + 1.2f) + f * 0.5f);
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return Math.max(0, Math.min(amount, s.getMaxDamage() - 1 - s.getDamageValue()));
    }

    @Override
    public Component getName(ItemStack s) {
        SwordParts p = parts(s);
        Component mat = Component.translatable("material.craftsmithing." + p.blade());
        return p.blade().equals(p.grip()) ? Component.translatable("item.craftsmithing.crafted_bow.named", mat)
                : Component.translatable("item.craftsmithing.crafted_bow.mixed", mat);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        BowStats st = p.bowStats();
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("tooltip.craftsmithing.limbs", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.string", StringMaterial.displayName(p.hilt())).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.grip", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.bow_stats", String.format("%.2f", st.power()), String.format("%.1f", st.drawTicks() / 20f)).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
