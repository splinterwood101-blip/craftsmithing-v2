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
                List.of(Items.COAL, Items.RAW_IRON, Items.RAW_COPPER));

        public final List<Item> grows, lucky;
        Tool(List<Item> grows, List<Item> lucky) { this.grows = grows; this.lucky = lucky; }

        @Nullable public static Tool of(ItemStack s) {
            if (s.getItem() instanceof com.craftsmithing.item.CraftedPickaxeItem) return PICKAXE;
            return null;
        }
    }

    private static final Map<UUID, BlockPos> SESSIONS = new HashMap<>();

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
