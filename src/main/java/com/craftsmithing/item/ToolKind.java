package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.part.PartType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.Set;
import java.util.function.Supplier;

/**
 * The harvester's tools: each is a head, a tool binding and a tool rod, put together at the combination station.
 * They all work the same way (see CraftedPickaxeItem); the kind decides what it digs and how it hits.
 */
public enum ToolKind {
    PICKAXE("pickaxe", BlockTags.MINEABLE_WITH_PICKAXE, ItemAbilities.DEFAULT_PICKAXE_ACTIONS, () -> PartType.PICKAXE_HEAD, () -> ModRegistry.CRAFTED_PICKAXE.get()),
    AXE("axe", BlockTags.MINEABLE_WITH_AXE, ItemAbilities.DEFAULT_AXE_ACTIONS, () -> PartType.AXE_HEAD, () -> ModRegistry.CRAFTED_AXE.get()),
    SHOVEL("shovel", BlockTags.MINEABLE_WITH_SHOVEL, ItemAbilities.DEFAULT_SHOVEL_ACTIONS, () -> PartType.SHOVEL_HEAD, () -> ModRegistry.CRAFTED_SHOVEL.get()),
    HOE("hoe", BlockTags.MINEABLE_WITH_HOE, ItemAbilities.DEFAULT_HOE_ACTIONS, () -> PartType.HOE_HEAD, () -> ModRegistry.CRAFTED_HOE.get()),
    /** the demolitionist's: a head and two tool rods; smashes stone and wood in a plus shape and drops nothing (see item/SledgeSmash) */
    SLEDGEHAMMER("sledgehammer", SledgeSmash.SMASHES, java.util.Set.of(), () -> PartType.SLEDGEHAMMER_HEAD, () -> ModRegistry.CRAFTED_SLEDGEHAMMER.get());

    public final String id;
    public final TagKey<Block> mines;
    public final Set<ItemAbility> actions;
    private final Supplier<PartType> head;
    private final Supplier<Item> item;

    ToolKind(String id, TagKey<Block> mines, Set<ItemAbility> actions, Supplier<PartType> head, Supplier<Item> item) {
        this.id = id; this.mines = mines; this.actions = actions; this.head = head; this.item = item;
    }

    public PartType head() { return head.get(); }
    public Item item() { return item.get(); }

    /** the part models a finished one is drawn from (client/PartsItemRenderer): head, binding, rod (the sledgehammer: head, upper rod, rod) */
    public String[] models() {
        return this == PICKAXE ? new String[]{"pickaxe_head", "tool_binding", "tool_rod"}
                : new String[]{id + "_head", id + "_binding", id + "_rod"};
    }

    /** the kind whose head this is, or null */
    public static ToolKind ofHead(net.minecraft.world.item.ItemStack s) {
        for (ToolKind k : values()) if (s.is(k.head().item())) return k;
        return null;
    }
}
