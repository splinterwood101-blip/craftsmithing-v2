package com.craftsmithing.block;

import com.craftsmithing.menu.CombinationStationMenu;
import com.craftsmithing.menu.ClassStationMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The smithing station, combination station, summoning altar or golem workshop: right-click to open its menu. Faces the player when placed. */
public class StationBlock extends HorizontalDirectionalBlock {
    /** SMITHING, COMBINATION, ALTAR, WORKSHOP, SPELL and SKILL are blocks; the rest only say which class a blueprint is for */
    public enum Kind { MELEE, TOOL, RANGED, SUMMON, ALTAR, COMBINATION, BUILDER, WORKSHOP, SMITHING, PSYCO, SPELL, SKILL, RESEARCH }

    private static final VoxelShape SHAPE = Shapes.block(), WORKSHOP_SHAPE = Block.box(0, 0, 0, 16, 7, 16);
    public final Kind kind;

    public StationBlock(Kind kind, Properties p) {
        super(p);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new StationBlock(kind, p)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) { return kind == Kind.WORKSHOP ? WORKSHOP_SHAPE : SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.openMenu(state.getMenuProvider(level, pos));
        return InteractionResult.CONSUME;
    }

    public static MenuProvider altarBind(ContainerLevelAccess access) {
        return new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.AltarBindMenu(id, inv, access), Component.translatable("container.craftsmithing.summoning_altar.bind"));
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        return switch (kind) {
            case ALTAR -> altarBind(access);
            case SPELL -> new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.SpellStationMenu(id, inv, access), Component.translatable("container.craftsmithing.spell_station"));
            case RESEARCH -> new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.ResearchMenu(id, inv, access), Component.translatable("container.craftsmithing.concept_research_station"));
            case SKILL -> new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.SkillStationMenu(id, inv, access), Component.translatable("container.craftsmithing.skill_station"));
            case SMITHING, MELEE, TOOL, RANGED, SUMMON, BUILDER, PSYCO -> new SimpleMenuProvider((id, inv, p) -> new ClassStationMenu(id, inv, access), Component.translatable("container.craftsmithing.smithing_station"));
            case WORKSHOP -> new SimpleMenuProvider((id, inv, p) -> new com.craftsmithing.menu.GolemWorkshopMenu(id, inv, access), Component.translatable("container.craftsmithing.golem_workshop"));
            case COMBINATION -> new SimpleMenuProvider((id, inv, p) -> new CombinationStationMenu(id, inv, access), Component.translatable("container.craftsmithing.combination_station"));
        };
    }
}
