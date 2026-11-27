package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.StringMaterial;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A weapon or tool part (blade, hilt, tool rod). Its look and name come from the material it was made of. */
public class PartItem extends Item {
    private final String partId;

    public PartItem(String partId, Properties p) { super(p); this.partId = partId; }

    public static PartMaterial material(ItemStack s) { return PartMaterial.byId(s.getOrDefault(ModRegistry.MATERIAL.get(), "wood")); }

    /** for a bow string: "string" or a wool colour */
    public static String stringMaterial(ItemStack s) { return s.getOrDefault(ModRegistry.MATERIAL.get(), StringMaterial.PLAIN); }

    @Override
    public Component getName(ItemStack s) {
        if (partId.equals("bow_string")) {
            String m = stringMaterial(s);
            return StringMaterial.dye(m) == null ? Component.translatable("item.craftsmithing.bow_string")
                    : Component.translatable("item.craftsmithing.bow_string.named", StringMaterial.displayName(m));
        }
        return Component.translatable("item.craftsmithing." + partId + ".named", Component.translatable("material.craftsmithing." + material(s).id));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.craftsmithing.part").withStyle(ChatFormatting.GRAY));
    }
}
