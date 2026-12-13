package com.craftsmithing.harvest;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.block.AmberGeneratorBlock;
import com.craftsmithing.block.GeneratorPartBlock;
import com.craftsmithing.net.Packets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Harvesting at the amber resource generator: the amber grows a block between the pillars, which ripens and glows.
 * Break it with the right tool while it's ripe to get it (and 1 XP on the tool); right as it ripens is a perfect hit,
 * with a chance of something lucky too. Too early, too late or the wrong tool and it crumbles away.
 * What grows depends on the tool in your hand. Each block costs 2 max mana until you sleep, a miss 10. No durability.
 */
public final class Harvesting {
    public static final int GROW_COST = 2, MISS_COST = 10;

    /** the tools that can harvest, and what grows for each (shovels, axes and hoes go here when they're added) */
    public enum Tool {
        PICKAXE(List.of(Items.STONE, Items.COBBLESTONE, Items.DEEPSLATE, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.TUFF),
                List.of(Items.COAL, Items.RAW_IRON, Items.RAW_COPPER)),
        SHOVEL(List.of(Items.DIRT, Items.GRAVEL, Items.SAND, Items.CLAY),
                List.of(Items.FLINT, Items.GUNPOWDER)),
        AXE(List.of(Items.OAK_LOG, Items.BIRCH_LOG, Items.SPRUCE_LOG, Items.JUNGLE_LOG, Items.ACACIA_LOG, Items.DARK_OAK_LOG),
                List.of(Items.APPLE)),
        HOE(List.of(Items.WHEAT, Items.CARROT, Items.POTATO, Items.BEETROOT),
                List.of(Items.WHEAT_SEEDS, Items.GOLDEN_CARROT)),
        /** smashes whatever grows: nothing drops, it's all for the sledgehammer's XP */
        SLEDGEHAMMER(List.of(Items.STONE, Items.COBBLESTONE, Items.DEEPSLATE, Items.ANDESITE, Items.GRANITE, Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG),
                List.of());

        public final List<Item> grows, lucky;
        Tool(List<Item> grows, List<Item> lucky) { this.grows = grows; this.lucky = lucky; }

        @Nullable public static Tool of(ItemStack s) {
            com.craftsmithing.item.ToolKind k = com.craftsmithing.item.CraftedPickaxeItem.kind(s);
            return k == null ? null : valueOf(k.name());
        }
    }

    private static final Map<UUID, BlockPos> SESSIONS = new HashMap<>();

    /** how a grown resource looks in the generator: its block, or for crops the fully grown plant */
    public static BlockState shown(Item it) {
        if (it == Items.WHEAT) return net.minecraft.world.level.block.Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
        if (it == Items.CARROT) return net.minecraft.world.level.block.Blocks.CARROTS.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
        if (it == Items.POTATO) return net.minecraft.world.level.block.Blocks.POTATOES.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
        if (it == Items.BEETROOT) return net.minecraft.world.level.block.Blocks.BEETROOTS.defaultBlockState().setValue(net.minecraft.world.level.block.BeetrootBlock.AGE, 3);
        return net.minecraft.world.level.block.Block.byItem(it).defaultBlockState();
    }

    public static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.craftsmithing.harvest." + key, args), true);
    }

    public static void sayLoud(Player p, String key) {
        p.displayClientMessage(Component.translatable("message.craftsmithing.harvest." + key).withStyle(ChatFormatting.GOLD), false);
    }

    public static void begin(Player p, BlockPos node) {
        SESSIONS.put(p.getUUID(), node);
        if (p instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new Packets.TrainingState(true));
    }

    public static void end(Player p) {
        SESSIONS.remove(p.getUUID());
        if (p instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new Packets.TrainingState(false));
    }

    /** Escape was pressed */
    public static void stop(ServerPlayer p) {
        BlockPos node = SESSIONS.get(p.getUUID());
        if (node == null) return;
        if (p.level().getBlockEntity(node) instanceof AmberGeneratorBlock.Entity be) be.stop();
        else end(p);
    }

    @Nullable private static BlockPos node(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(ModRegistry.AMBER_GENERATOR.get())) return pos;
        if (s.is(ModRegistry.GENERATOR_PART.get())) return GeneratorPartBlock.node(level, pos);
        return null;
    }

    /** a swing at the generator while harvesting: a harvest attempt instead of mining it */
    public static void leftClick(PlayerInteractEvent.LeftClickBlock e) {
        Player p = e.getEntity();
        Level level = e.getLevel();
        BlockPos node = node(level, e.getPos());
        if (node == null || !(level.getBlockEntity(node) instanceof AmberGeneratorBlock.Entity be) || !p.getUUID().equals(be.player)) return;
        e.setCanceled(true);
        if (level.isClientSide || e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        p.swing(InteractionHand.MAIN_HAND, true);
        be.hit(p);
    }

    /** +1 XP on the tool in hand; returns the new total */
    public static int reward(ItemStack tool) {
        int xp = tool.getOrDefault(ModRegistry.TRAINING_XP.get(), 0) + 1;
        tool.set(ModRegistry.TRAINING_XP.get(), xp);
        return xp;
    }

    private Harvesting() {}
}
