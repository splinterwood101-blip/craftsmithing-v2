package com.craftsmithing.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Raw cactoid meat: still prickly, so eating it raw pricks you for half a heart. */
public class RawCactoidMeatItem extends Item {
    public RawCactoidMeatItem(Properties p) { super(p); }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity who) {
        if (!level.isClientSide) who.hurt(level.damageSources().cactus(), 1);
        return super.finishUsingItem(stack, level, who);
    }
}
