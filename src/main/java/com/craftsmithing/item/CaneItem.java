package com.craftsmithing.item;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SwordParts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * The alchemist's cane: a grip and two tool rods. A weak, blunt last resort with extra knockback; it does no damage at
 * all to slimes (entity tag craftsmithing:slimes) and just pushes them back without making them angry. Held in the
 * off hand it's a walking stick: 12% faster. Parts stored as SwordParts: blade = grip, hilt = upper rod, grip = rod.
 */
public class CaneItem extends Item {
    public static final TagKey<EntityType<?>> SLIMES = TagKey.create(Registries.ENTITY_TYPE, Craftsmithing.id("slimes"));
    public static final float WALK_BONUS = 0.12f;

    public CaneItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial grip, PartMaterial upper, PartMaterial rod) {
        ItemStack s = new ItemStack(ModRegistry.CRAFTED_CANE.get());
        s.set(ModRegistry.CANE_PARTS.get(), new SwordParts(grip.id, upper.id, rod.id));
        s.set(DataComponents.MAX_DAMAGE, durability(grip, upper, rod) + 1); // the last point is "worn out"
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        return s;
    }

    public static int durability(PartMaterial grip, PartMaterial upper, PartMaterial rod) {
        return (grip.durability + upper.durability + rod.durability) / 2 + 20;
    }

    /** total damage of a hit: barely more than a fist */
    public static float damage(PartMaterial grip) { return 2.0f + 0.25f * grip.grade(); }

    public static SwordParts parts(ItemStack s) { return s.getOrDefault(ModRegistry.CANE_PARTS.get(), new SwordParts("wood", "wood", "wood")); }
    public static boolean broken(ItemStack s) { return s.isDamageableItem() && s.getDamageValue() >= s.getMaxDamage() - 1; }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        SwordParts p = parts(s);
        float dmg = broken(s) ? 0 : damage(p.bladeMat()) - 1; // the hand already does 1
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, dmg, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, 1.6 - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(Craftsmithing.id("cane_push"), 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(Craftsmithing.id("cane_walk"), WALK_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.OFFHAND)
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
        s.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        return true;
    }

    /** slimes get a gentle push instead of a hit (no damage, so they don't get angry) */
    public static void hurt(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof LivingEntity a) || e.getSource().getDirectEntity() != a) return;
        if (!(a.getMainHandItem().getItem() instanceof CaneItem) || !e.getEntity().getType().is(SLIMES)) return;
        e.setCanceled(true);
        LivingEntity t = e.getEntity();
        t.knockback(0.9, a.getX() - t.getX(), a.getZ() - t.getZ());
        t.hurtMarked = true;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("tooltip.craftsmithing.cane_grip", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.upper_rod", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.rod", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.cane_slimes").withStyle(ChatFormatting.GREEN));
        tip.add(Component.translatable("tooltip.craftsmithing.cane_walk", Math.round(WALK_BONUS * 100)).withStyle(ChatFormatting.GREEN));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
