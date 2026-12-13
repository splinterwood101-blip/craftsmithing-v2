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
 * A harvester's tool (pickaxe, axe, shovel or hoe: see ToolKind) put together at the combination station from a head, a binding and a tool rod. The head's material
 * decides what it can mine and how fast. Like crafted swords it never breaks: at 0 durability it mines like a
 * bare hand until it's repaired.
 */
public class CraftedPickaxeItem extends Item {
    public final ToolKind kind;

    public CraftedPickaxeItem(Properties p) { this(ToolKind.PICKAXE, p); }
    public CraftedPickaxeItem(ToolKind kind, Properties p) { super(p); this.kind = kind; }

    public static ItemStack make(PartMaterial head, PartMaterial binding, PartMaterial rod) { return make(ToolKind.PICKAXE, head, binding, rod); }

    public static ItemStack make(ToolKind kind, PartMaterial head, PartMaterial binding, PartMaterial rod) {
        ItemStack s = new ItemStack(kind.item());
        s.set(ModRegistry.PICKAXE_PARTS.get(), new SwordParts(head.id, binding.id, rod.id));
        s.set(DataComponents.MAX_DAMAGE, PickaxeStats.of(kind, head, binding, rod).durability() + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        s.set(DataComponents.TOOL, head.tier.createToolProperties(kind.mines));
        return s;
    }

    /** the kind of tool a stack is (null if it isn't one of these) */
    @org.jetbrains.annotations.Nullable
    public static ToolKind kind(ItemStack s) { return s.getItem() instanceof CraftedPickaxeItem c ? c.kind : null; }

    /** head, binding, rod */
    public static SwordParts parts(ItemStack s) {
        return s.getOrDefault(ModRegistry.PICKAXE_PARTS.get(), new SwordParts("wood", "wood", "wood"));
    }

    public static boolean broken(ItemStack s) { return CraftedSwordItem.broken(s); }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack s) {
        PickaxeStats st = parts(s).toolStats(kind);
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
    public boolean canPerformAction(ItemStack s, ItemAbility a) { return !broken(s) && kind.actions.contains(a); }

    @Override
    public boolean mineBlock(ItemStack s, Level level, BlockState state, BlockPos pos, LivingEntity e) {
        if (kind == ToolKind.SLEDGEHAMMER) return true; // SledgeSmash already paid one per block
        if (!level.isClientSide && state.getDestroySpeed(level, pos) != 0) s.hurtAndBreak(1, e, EquipmentSlot.MAINHAND);
        return true;
    }

    /** right-click: axes strip logs (and scrape copper), shovels make paths, hoes till, like the vanilla tools */
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        ItemStack s = ctx.getItemInHand();
        if (broken(s)) return net.minecraft.world.InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        List<ItemAbility> tries = switch (kind) {
            case AXE -> List.of(ItemAbilities.AXE_STRIP, ItemAbilities.AXE_SCRAPE, ItemAbilities.AXE_WAX_OFF);
            case SHOVEL -> List.of(ItemAbilities.SHOVEL_FLATTEN);
            case HOE -> List.of(ItemAbilities.HOE_TILL);
            default -> List.of();
        };
        if (kind == ToolKind.SHOVEL || kind == ToolKind.HOE) {
            if (ctx.getClickedFace() == net.minecraft.core.Direction.DOWN || !level.getBlockState(pos.above()).isAir()) return net.minecraft.world.InteractionResult.PASS;
        }
        for (ItemAbility a : tries) {
            BlockState now = state.getToolModifiedState(ctx, a, false);
            if (now == null || now == state) continue;
            net.minecraft.sounds.SoundEvent sound = switch (kind) {
                case AXE -> a == ItemAbilities.AXE_STRIP ? net.minecraft.sounds.SoundEvents.AXE_STRIP : a == ItemAbilities.AXE_SCRAPE ? net.minecraft.sounds.SoundEvents.AXE_SCRAPE : net.minecraft.sounds.SoundEvents.AXE_WAX_OFF;
                case SHOVEL -> net.minecraft.sounds.SoundEvents.SHOVEL_FLATTEN;
                default -> net.minecraft.sounds.SoundEvents.HOE_TILL;
            };
            level.playSound(ctx.getPlayer(), pos, sound, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
            if (!level.isClientSide) {
                level.setBlock(pos, now, net.minecraft.world.level.block.Block.UPDATE_ALL_IMMEDIATE);
                level.gameEvent(net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE, pos, net.minecraft.world.level.gameevent.GameEvent.Context.of(ctx.getPlayer(), now));
                if (ctx.getPlayer() != null) s.hurtAndBreak(1, ctx.getPlayer(), net.minecraft.world.entity.LivingEntity.getSlotForHand(ctx.getHand()));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        return net.minecraft.world.InteractionResult.PASS;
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
            return Component.translatable("item.craftsmithing.crafted_" + kind.id + ".named", Component.translatable("material.craftsmithing." + p.blade()));
        return Component.translatable("item.craftsmithing.crafted_" + kind.id + ".mixed", Component.translatable("material.craftsmithing." + p.blade()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        if (broken(s)) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        tip.add(Component.translatable("tooltip.craftsmithing.head", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable(kind == ToolKind.SLEDGEHAMMER ? "tooltip.craftsmithing.upper_rod" : "tooltip.craftsmithing.binding", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.rod", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", s.getMaxDamage() - 1 - s.getDamageValue(), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
    }
}
