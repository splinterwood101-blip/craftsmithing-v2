package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** The melee class's timed healing potion: heals you to full, then sits empty until you next sleep in a bed. */
public class HealingPotionItem extends Item {
    public HealingPotionItem(Properties p) { super(p); }

    public static boolean empty(ItemStack s) { return s.getOrDefault(ModRegistry.EMPTY.get(), false); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (empty(s)) {
            if (level.isClientSide) player.displayClientMessage(Component.translatable("message.craftsmithing.potion_empty"), true);
            return InteractionResultHolder.fail(s);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
        if (!level.isClientSide && !empty(s)) {
            e.setHealth(e.getMaxHealth());
            s.set(ModRegistry.EMPTY.get(), true);
            level.playSound(null, e.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
        return s;
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 32; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.potion").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable(empty(s) ? "tooltip.craftsmithing.potion_empty" : "tooltip.craftsmithing.potion_ready")
                .withStyle(empty(s) ? ChatFormatting.DARK_GRAY : ChatFormatting.GREEN));
    }
}
