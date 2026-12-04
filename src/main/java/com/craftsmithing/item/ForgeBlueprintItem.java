package com.craftsmithing.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Tier 1 Station Blueprints: right-click the air to pick a station (forge, training yard), right-click the ground
 * to see its outline (client/StationGhost), crouch + right-click to hide it.
 */
public class ForgeBlueprintItem extends Item {
    public ForgeBlueprintItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) com.craftsmithing.client.StationGhost.openPicker();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide) {
            if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) com.craftsmithing.client.StationGhost.hide();
            else {
                BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
                com.craftsmithing.client.StationGhost.show(at, ctx.getHorizontalDirection().getOpposite());
            }
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag f) {
        tip.add(Component.translatable("tooltip.craftsmithing.station_blueprints.0").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.station_blueprints.1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.station_blueprints.2").withStyle(ChatFormatting.GOLD));
    }
}
