package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PickaxeStats;
import com.craftsmithing.part.SwordParts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * A pickaxe put together at the combination station from a head, a binding and a tool rod. The head's material
 * decides what it can mine and how fast. Like crafted swords it never breaks: at 0 durability it mines like a
 * bare hand until it's repaired.
 */
public class CraftedPickaxeItem extends Item {
    public CraftedPickaxeItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial head, PartMaterial binding, PartMaterial rod) {
        ItemStack s = new ItemStack(ModRegistry.CRAFTED_PICKAXE.get());
        s.set(ModRegistry.PICKAXE_PARTS.get(), new SwordParts(head.id, binding.id, rod.id));
        s.set(DataComponents.MAX_DAMAGE, PickaxeStats.of(head, binding, rod).durability() + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        s.set(DataComponents.TOOL, head.tier.createToolProperties(BlockTags.MINEABLE_WITH_PICKAXE));
        return s;
    }

    /** head, binding, rod */
    public static SwordParts parts(ItemStack s) {
        return s.getOrDefault(ModRegistry.PICKAXE_PARTS.get(), new SwordParts("wood", "wood", "wood"));
    }

    public static boolean broken(ItemStack s) { return CraftedSwordItem.broken(s); }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        PickaxeStats st = parts(s).pickaxeStats();
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, broken(s) ? 0 : st.damage() - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, st.speed() - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public float getDestroySpeed(ItemStack s, BlockState state) { return broken(s) ? 1.0f : super.getDestroySpeed(s, state); }

    @Override
    public boolean isCorrectToolForDrops(ItemStack s, BlockState state) { return !broken(s) && super.isCorrectToolForDrops(s, state); }

    @Override
    public boolean canPerformAction(ItemStack s, ItemAbility a) { return !broken(s) && ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(a); }

    @Override
    public boolean mineBlock(ItemStack s, Level level, BlockState state, BlockPos pos, LivingEntity e) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0) s.hurtAndBreak(1, e, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
        s.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return Math.max(0, Math.min(amount, s.getMaxDamage() - 1 - s.getDamageValue()));
    }

    @Override
    public Component getName(ItemStack s) {
        SwordParts p = parts(s);
        if (p.blade().equals(p.hilt()) && p.hilt().equals(p.grip()))
            return Component.translatable("item.craftsmithing.crafted_pickaxe.named", Component.translatable("material.craftsmithing." + p.blade()));
        return Component.translatable("item.craftsmithing.crafted_pickaxe.mixed", Component.translatable("material.craftsmithing." + p.blade()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("tooltip.craftsmithing.head", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.binding", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.rod", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
