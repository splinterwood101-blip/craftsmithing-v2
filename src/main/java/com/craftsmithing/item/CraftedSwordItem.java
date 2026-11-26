package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SwordParts;
import com.craftsmithing.part.SwordStats;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * A sword put together at the combination station from a blade, a hilt and a grip. Its damage and durability come
 * from the parts. It never breaks: at 0 durability it stops working (hits like a fist) until it's repaired.
 */
public class CraftedSwordItem extends Item {
    public CraftedSwordItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial blade, PartMaterial hilt, PartMaterial grip) {
        ItemStack s = new ItemStack(ModRegistry.CRAFTED_SWORD.get());
        s.set(ModRegistry.SWORD_PARTS.get(), new SwordParts(blade.id, hilt.id, grip.id));
        // one extra point: the last one is "worn out" rather than broken
        s.set(DataComponents.MAX_DAMAGE, SwordStats.of(blade, hilt, grip).durability() + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        return s;
    }

    public static SwordParts parts(ItemStack s) {
        return s.getOrDefault(ModRegistry.SWORD_PARTS.get(), new SwordParts("wood", "wood", "wood"));
    }

    /** Worn out: 0 durability left (shown as the last point on the bar). */
    public static boolean broken(ItemStack s) { return s.isDamageableItem() && s.getDamageValue() >= s.getMaxDamage() - 1; }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        SwordStats st = parts(s).stats();
        float dmg = broken(s) ? 0 : st.damage() - 1; // the player's hand already does 1
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, dmg, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, st.speed() - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
        s.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack s, Level level, BlockState state, BlockPos pos, LivingEntity e) {
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0) s.hurtAndBreak(2, e, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) { return !player.isCreative(); }

    /** Never lets the sword reach the point where it would break. */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        int room = s.getMaxDamage() - 1 - s.getDamageValue();
        return Math.max(0, Math.min(amount, room));
    }

    @Override
    public Component getName(ItemStack s) {
        SwordParts p = parts(s);
        if (p.blade().equals(p.hilt()) && p.hilt().equals(p.grip()))
            return Component.translatable("item.craftsmithing.crafted_sword.named", Component.translatable("material.craftsmithing." + p.blade()));
        return Component.translatable("item.craftsmithing.crafted_sword.mixed", Component.translatable("material.craftsmithing." + p.blade()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("tooltip.craftsmithing.blade", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.hilt", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.grip", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
