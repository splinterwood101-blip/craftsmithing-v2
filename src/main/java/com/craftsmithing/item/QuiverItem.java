package com.craftsmithing.item;

import com.craftsmithing.menu.QuiverMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The ranged class's quiver: right-click to open 5 arrow slots. Any bow or crossbow takes its arrows from here
 * (after arrows held in your hands). Works from anywhere in your inventory, or from the Curios back slot.
 */
public class QuiverItem extends Item {
    public static final int SIZE = 5;

    public QuiverItem(Properties p) { super(p); }

    public static NonNullList<ItemStack> contents(ItemStack quiver) {
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(list);
        return list;
    }

    public static void setContents(ItemStack quiver, NonNullList<ItemStack> list) {
        quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    }

    public static int arrowCount(ItemStack quiver) {
        int n = 0;
        for (ItemStack s : contents(quiver)) n += s.getCount();
        return n;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new QuiverMenu(id, inv, hand), s.getHoverName()), buf -> buf.writeEnum(hand));
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 1.3f);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public boolean canFitInsideContainerItems() { return false; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.quiver", arrowCount(s)).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.quiver.help").withStyle(ChatFormatting.DARK_GRAY));
    }
}
