package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.MinionParts;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SummonStats;
import com.craftsmithing.part.SwordParts;
import com.craftsmithing.summon.Minions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * The summoner's weapon: a focus holder and focus on a tool rod. Bind a Material Man to it at the summoning altar, then
 * hold right-click: every few seconds (set by the focus) one minion is summoned, until your minion slots are full.
 * It also works as a club (the holder sets the damage). Like the other crafted tools it never breaks.
 */
public class SummonStaffItem extends Item {
    public SummonStaffItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial holder, PartMaterial focus, PartMaterial grip) {
        ItemStack s = new ItemStack(ModRegistry.SUMMON_STAFF.get());
        s.set(ModRegistry.STAFF_PARTS.get(), new SwordParts(holder.id, focus.id, grip.id));
        s.set(DataComponents.MAX_DAMAGE, SummonStats.staff(holder, focus, grip).durability() + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        return s;
    }

    /** holder (blade), focus (hilt), grip */
    public static SwordParts parts(ItemStack s) { return s.getOrDefault(ModRegistry.STAFF_PARTS.get(), new SwordParts("wood", "wood", "wood")); }

    public static SummonStats.Staff stats(ItemStack s) { SwordParts p = parts(s); return SummonStats.staff(p.bladeMat(), p.hiltMat(), p.gripMat()); }

    @Nullable
    public static MinionParts minion(ItemStack s) { return s.get(ModRegistry.MINION.get()); }

    public static boolean broken(ItemStack s) { return CraftedSwordItem.broken(s); }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        float dmg = broken(s) ? 0 : stats(s).damage() - 1;
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, dmg, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, 1.0 - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
        s.hurtAndBreak(1, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return Math.max(0, Math.min(amount, s.getMaxDamage() - 1 - s.getDamageValue()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (broken(s)) return InteractionResultHolder.fail(s);
        if (minion(s) == null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.craftsmithing.staff.unbound"), true);
            return InteractionResultHolder.fail(s);
        }
        if (player instanceof ServerPlayer sp && !Minions.canSummon(sp, true)) return InteractionResultHolder.fail(s);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack s, int remaining) {
        if (!(entity instanceof ServerPlayer p)) return;
        int ticks = getUseDuration(s, entity) - remaining;
        if (ticks > 0 && ticks % stats(s).summonTicks() == 0) Minions.summon(p, s);
    }

    @Override
    public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }

    @Override
    public Component getName(ItemStack s) {
        SwordParts p = parts(s);
        return Component.translatable("item.craftsmithing.summon_staff.named", Component.translatable("material.craftsmithing." + p.hilt()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        SummonStats.Staff st = stats(s);
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        MinionParts m = minion(s);
        if (m == null) tip.add(Component.translatable("tooltip.craftsmithing.staff.unbound").withStyle(ChatFormatting.YELLOW));
        else tip.add(Component.translatable("tooltip.craftsmithing.staff.bound", Component.translatable("entity.craftsmithing.material_man"),
                m.mindMat().displayName(), m.foundationMat().displayName(), m.limbsMat().displayName()).withStyle(ChatFormatting.AQUA));
        tip.add(Component.translatable("tooltip.craftsmithing.focus_holder", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.focus", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.grip", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.staff.stats", String.format("%.1f", st.summonTicks() / 20f), Math.round(st.minionDamageBonus() * 100)).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
