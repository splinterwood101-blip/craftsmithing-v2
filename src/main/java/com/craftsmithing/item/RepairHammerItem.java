package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.entity.LesserGolem;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PickaxeStats;
import com.craftsmithing.part.SwordParts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * The builder's repair hammer: head + tool binding + tool rod, put together at the combination station.
 * Right-click your golem to mend it (4 hearts); the head's material decides how much durability each mend costs.
 * Sneak + right-click (not on a golem) calls your party golem to you if it got stuck.
 * Sneak + right-click a golem switches it between following you and guarding where it stands.
 * Like the other crafted tools it never breaks: at 0 durability it stops mending until it's repaired.
 */
public class RepairHammerItem extends Item {
    public static final float HEAL = 8;
    /** durability each mend costs, by head material [wood, stone] */
    private static final int[] HEAL_COST = {10, 7, 7, 8, 5, 5, 6, 5, 8};
    private static final int COOLDOWN = 20;

    public RepairHammerItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial head, PartMaterial binding, PartMaterial rod) {
        ItemStack s = new ItemStack(ModRegistry.REPAIR_HAMMER.get());
        s.set(ModRegistry.HAMMER_PARTS.get(), new SwordParts(head.id, binding.id, rod.id));
        s.set(DataComponents.MAX_DAMAGE, durability(head, binding, rod) + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        return s;
    }

    public static int durability(PartMaterial head, PartMaterial binding, PartMaterial rod) {
        return PickaxeStats.of(head, binding, rod).durability() * 2;
    }

    public static int healCost(PartMaterial head) { return HEAL_COST[head.ordinal()]; }

    /** head, binding, rod */
    public static SwordParts parts(ItemStack s) { return s.getOrDefault(ModRegistry.HAMMER_PARTS.get(), new SwordParts("wood", "wood", "wood")); }

    public static int left(ItemStack s) { return s.getMaxDamage() - 1 - s.getDamageValue(); }

    public static boolean broken(ItemStack s) { return left(s) <= 0; }

    /** mends the golem if it's hurt and the hammer has enough durability left; true if it did */
    public static boolean mend(ItemStack s, Player player, LesserGolem golem) {
        if (player.getCooldowns().isOnCooldown(s.getItem()) || golem.getHealth() >= golem.getMaxHealth()) return false;
        int cost = healCost(parts(s).bladeMat());
        if (left(s) < cost) {
            player.displayClientMessage(Component.translatable("message.craftsmithing.hammer.broken").withStyle(ChatFormatting.RED), true);
            return false;
        }
        golem.heal(HEAL);
        if (!player.getAbilities().instabuild) s.setDamageValue(s.getDamageValue() + cost);
        player.getCooldowns().addCooldown(s.getItem(), COOLDOWN);
        golem.level().playSound(null, golem.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5f, 1.4f);
        if (golem.level() instanceof ServerLevel sl)
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, golem.getX(), golem.getY() + 1.2, golem.getZ(), 6, 0.4, 0.5, 0.4, 0);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(s);
        if (!level.isClientSide) {
            LesserGolem g = LesserGolem.partyGolem(player);
            if (g == null) player.displayClientMessage(Component.translatable("message.craftsmithing.golem.no_party"), true);
            else {
                g.callTo(player);
                player.displayClientMessage(Component.translatable("message.craftsmithing.golem.called"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        PickaxeStats st = parts(s).pickaxeStats();
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, broken(s) ? 0 : st.damage() - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, 1.0 - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
        s.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return Math.max(0, Math.min(amount, s.getMaxDamage() - 1 - s.getDamageValue()));
    }

    @Override
    public Component getName(ItemStack s) {
        return Component.translatable("item.craftsmithing.repair_hammer.named", Component.translatable("material.craftsmithing." + parts(s).blade()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        if (left(s) < healCost(p.bladeMat())) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("tooltip.craftsmithing.hammer_heal", Math.round(HEAL / 2), healCost(p.bladeMat())).withStyle(ChatFormatting.BLUE));
        tip.add(Component.translatable("tooltip.craftsmithing.head", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.binding", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.rod", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", left(s), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.hammer_help").withStyle(ChatFormatting.DARK_GRAY));
    }
}
