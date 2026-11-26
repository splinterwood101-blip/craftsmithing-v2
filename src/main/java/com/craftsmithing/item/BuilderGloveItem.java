package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * The builder's glove. Placing with it puts down a block taken from the hotbar slots to its LEFT, chosen by its mode:
 * random (each block equally likely), weighted (bigger stacks more often) or in order (one after another, for patterns).
 * Sneak + right-click in the air changes mode. Uses up the blocks in survival.
 */
public class BuilderGloveItem extends Item {
    public static final String[] MODES = {"random", "weighted", "in_order"};

    public BuilderGloveItem(Properties p) { super(p); }

    public static int mode(ItemStack s) { return s.getOrDefault(ModRegistry.GLOVE_MODE.get(), 0); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(s);
        int m = (mode(s) + 1) % MODES.length;
        s.set(ModRegistry.GLOVE_MODE.get(), m);
        s.set(ModRegistry.GLOVE_NEXT.get(), 0);
        if (level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.craftsmithing.glove_mode",
                    Component.translatable("glove.craftsmithing." + MODES[m]).withStyle(ChatFormatting.YELLOW)), true);
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.4f);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        ItemStack glove = ctx.getItemInHand();
        Inventory inv = player.getInventory();
        // the glove has to be in the hotbar (main hand); the blocks it uses sit to its left
        int gloveSlot = ctx.getHand() == InteractionHand.MAIN_HAND ? inv.selected : 9;
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < Math.min(gloveSlot, 9); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.getItem() instanceof BlockItem) slots.add(i);
        }
        if (slots.isEmpty()) {
            if (ctx.getLevel().isClientSide) player.displayClientMessage(Component.translatable("message.craftsmithing.glove_empty"), true);
            return InteractionResult.FAIL;
        }
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS; // the server picks the block, so both sides agree
        int slot = pick(glove, inv, slots, ctx.getLevel());
        ItemStack block = inv.getItem(slot);
        BlockPlaceContext place = new BlockPlaceContext(ctx.getLevel(), player, ctx.getHand(), block,
                new BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), ctx.getClickedPos(), ctx.isInside()));
        InteractionResult r = ((BlockItem) block.getItem()).place(place);
        if (r.consumesAction() && mode(glove) == 2) glove.set(ModRegistry.GLOVE_NEXT.get(), glove.getOrDefault(ModRegistry.GLOVE_NEXT.get(), 0) + 1);
        return r;
    }

    private static int pick(ItemStack glove, Inventory inv, List<Integer> slots, Level level) {
        switch (mode(glove)) {
            case 1 -> { // weighted by stack size
                int total = 0;
                for (int i : slots) total += inv.getItem(i).getCount();
                int r = level.random.nextInt(total);
                for (int i : slots) { r -= inv.getItem(i).getCount(); if (r < 0) return i; }
                return slots.get(slots.size() - 1);
            }
            case 2 -> { return slots.get(Math.floorMod(glove.getOrDefault(ModRegistry.GLOVE_NEXT.get(), 0), slots.size())); }
            default -> { return slots.get(level.random.nextInt(slots.size())); }
        }
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.glove1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.glove2").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("message.craftsmithing.glove_mode",
                Component.translatable("glove.craftsmithing." + MODES[mode(s)]).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY));
    }
}
