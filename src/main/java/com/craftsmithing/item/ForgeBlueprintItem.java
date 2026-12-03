package com.craftsmithing.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** Right-click the ground to see an outline of the tier 1 forge (client/ForgeGhost); crouch + right-click to hide it. */
public class ForgeBlueprintItem extends Item {
    public ForgeBlueprintItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide) {
            if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) com.craftsmithing.client.ForgeGhost.hide();
            else {
                BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
                com.craftsmithing.client.ForgeGhost.show(at, ctx.getHorizontalDirection().getOpposite());
            }
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag f) {
        tip.add(Component.translatable("tooltip.craftsmithing.forge_blueprint.0").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.forge_blueprint.1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.forge_blueprint.2").withStyle(ChatFormatting.GOLD));
    }
}
