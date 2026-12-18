package com.craftsmithing;

import com.craftsmithing.block.StationBlock;
import com.craftsmithing.item.BackpackItem;
import com.craftsmithing.item.BlueprintItem;
import com.craftsmithing.item.CraftedBowItem;
import com.craftsmithing.item.SummonStaffItem;
import com.craftsmithing.item.SummonerRingItem;
import com.craftsmithing.entity.MaterialMan;
import com.craftsmithing.item.CraftedPickaxeItem;
import com.craftsmithing.item.QuiverItem;
import com.craftsmithing.menu.QuiverMenu;
import com.craftsmithing.part.StringMaterial;
import com.craftsmithing.item.BuilderGloveItem;
import com.craftsmithing.item.CraftedSwordItem;
import com.craftsmithing.item.HealingPotionItem;
import com.craftsmithing.item.PartItem;
import com.craftsmithing.item.PlaceholderItem;
import com.craftsmithing.menu.CombinationStationMenu;
import com.craftsmithing.menu.BackpackMenu;
import com.craftsmithing.menu.ClassStationMenu;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PartType;
import com.craftsmithing.part.SwordParts;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

public final class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Craftsmithing.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Craftsmithing.MODID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Craftsmithing.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Craftsmithing.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Craftsmithing.MODID);
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Craftsmithing.MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Craftsmithing.MODID);
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Craftsmithing.MODID);
    /** rot: like wither, for living and organic undead things (see Concept.canRot) */
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> ROT = MOB_EFFECTS.register("rot", com.craftsmithing.spell.RotEffect::new);
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> ACID = MOB_EFFECTS.register("acid", com.craftsmithing.spell.AcidEffect::new);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Craftsmithing.MODID);

    // ---------- data stored on items ----------
    /** On a part: what it's made of ("wood", "stone"). */
    /** training XP a weapon has earned at the training yard */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TRAINING_XP = COMPONENTS.register("training_xp",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MATERIAL = COMPONENTS.register("material",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    /** On a finished sword: its three parts. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> SWORD_PARTS = COMPONENTS.register("sword_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** On a finished pickaxe: head, binding, rod. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> PICKAXE_PARTS = COMPONENTS.register("pickaxe_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** a cane's grip (blade), upper rod (hilt) and rod (grip) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> CANE_PARTS = COMPONENTS.register("cane_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** a spewer's fan (blade), body (hilt) and tank (grip) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> SPEWER_PARTS = COMPONENTS.register("spewer_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** what's in a spewer's tank, how much, and whether it's set to fire (else suck) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.craftsmithing.item.SpewerItem.Tank>> SPEWER_TANK_CONTENTS = COMPONENTS.register("spewer_tank",
            () -> DataComponentType.<com.craftsmithing.item.SpewerItem.Tank>builder().persistent(com.craftsmithing.item.SpewerItem.Tank.CODEC).networkSynchronized(com.craftsmithing.item.SpewerItem.Tank.STREAM).build());
    /** a grenade's base (blade), trigger (hilt) and filling (grip: gunpowder or redstone) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> GRENADE_PARTS = COMPONENTS.register("grenade_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** On a finished bow: limbs, string, grip (rod). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> BOW_PARTS = COMPONENTS.register("bow_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** On a summon staff: focus holder, focus, grip (rod). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> STAFF_PARTS = COMPONENTS.register("staff_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** On a summon staff with a minion bound to it: the minion's mind, foundation and limbs. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.craftsmithing.part.MinionParts>> MINION = COMPONENTS.register("minion",
            () -> DataComponentType.<com.craftsmithing.part.MinionParts>builder().persistent(com.craftsmithing.part.MinionParts.CODEC)
                    .networkSynchronized(com.craftsmithing.part.MinionParts.STREAM).build());
    /** On the healing potion: drunk, waiting for a sleep to refill. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> EMPTY = COMPONENTS.register("empty",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    /** On the builder glove: 0 random, 1 weighted, 2 in order. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GLOVE_MODE = COMPONENTS.register("glove_mode",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** On the builder glove in "in order" mode: which block comes next. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GLOVE_NEXT = COMPONENTS.register("glove_next",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** On a repair hammer: head, binding, rod. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> HAMMER_PARTS = COMPONENTS.register("hammer_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());

    /** On a psyco-netic glove: core, frame, cover. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> GLOVE_PARTS = COMPONENTS.register("glove_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** On a casting tool: its spell slots, each "spell:concept" or "" */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> GLOVE_SPELLS = COMPONENTS.register("glove_spells",
            () -> DataComponentType.<List<String>>builder().persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())).build());
    /** On a casting tool: which slot is selected */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GLOVE_SLOT = COMPONENTS.register("glove_slot",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** On a concept or a spell page made with one: the research rank (0 unclear, 1 clear, 2 focused) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CONCEPT_RANK = COMPONENTS.register("concept_rank",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** On a spell page: the concept powering it ("none" for a plain spell) */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CONCEPT = COMPONENTS.register("concept",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    // ---------- the player's class ----------
    /** "" until the player picks one on the class screen. Kept through death. */
    /** When each dead minion's respawn cooldown ends (game time). */
    public static final Supplier<AttachmentType<List<Long>>> MINION_COOLDOWNS = ATTACHMENTS.register("minion_cooldowns",
            () -> AttachmentType.<List<Long>>builder(() -> List.of()).serialize(Codec.LONG.listOf()).copyOnDeath().build());
    /** the player's mana (-1 = full) */
    public static final Supplier<AttachmentType<Float>> MANA = ATTACHMENTS.register("mana",
            () -> AttachmentType.builder(() -> -1f).serialize(Codec.FLOAT).build());
    public static final Supplier<AttachmentType<Float>> FATIGUE = ATTACHMENTS.register("fatigue",
            () -> AttachmentType.builder(() -> 0f).serialize(Codec.FLOAT).build());
    /** entity ids of every creature this player has seen (for the bestiary) */
    public static final Supplier<AttachmentType<List<String>>> BESTIARY = ATTACHMENTS.register("bestiary",
            () -> AttachmentType.<List<String>>builder(() -> List.of()).serialize(Codec.STRING.listOf()).copyOnDeath().build());
    public static final Supplier<AttachmentType<Boolean>> GOT_BESTIARY = ATTACHMENTS.register("got_bestiary",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());
    public static final Supplier<AttachmentType<String>> PLAYER_CLASS = ATTACHMENTS.register("player_class",
            () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().build());

    // ---------- blocks ----------
    public static final DeferredBlock<StationBlock> SMITHING_STATION = BLOCKS.register("smithing_station", () -> new StationBlock(StationBlock.Kind.SMITHING,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> SMITHING_STATION_ITEM = ITEMS.registerSimpleBlockItem("smithing_station", SMITHING_STATION);
    public static final DeferredBlock<StationBlock> SUMMONING_ALTAR = BLOCKS.register("summoning_altar", () -> new StationBlock(StationBlock.Kind.ALTAR,
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().noOcclusion().lightLevel(st -> 4)));
    public static final DeferredItem<BlockItem> SUMMONING_ALTAR_ITEM = ITEMS.registerSimpleBlockItem("summoning_altar", SUMMONING_ALTAR);
    public static final DeferredBlock<StationBlock> GOLEM_WORKSHOP = BLOCKS.register("golem_workshop", () -> new StationBlock(StationBlock.Kind.WORKSHOP,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> GOLEM_WORKSHOP_ITEM = ITEMS.registerSimpleBlockItem("golem_workshop", GOLEM_WORKSHOP);
    public static final DeferredBlock<StationBlock> COMBINATION_STATION = BLOCKS.register("combination_station", () -> new StationBlock(StationBlock.Kind.COMBINATION,
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredBlock<com.craftsmithing.block.SpellStationBlock> SPELL_STATION = BLOCKS.register("spell_station", () -> new com.craftsmithing.block.SpellStationBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion().lightLevel(st -> 3)));
    public static final DeferredItem<BlockItem> SPELL_STATION_ITEM = ITEMS.registerSimpleBlockItem("spell_station", SPELL_STATION);
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.SpellStationBlock.Entity>> SPELL_STATION_BE =
            BLOCK_ENTITIES.register("spell_station", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.SpellStationBlock.Entity::new, SPELL_STATION.get()).build(null));
    public static final DeferredBlock<StationBlock> SKILL_STATION = BLOCKS.register("skill_station", () -> new StationBlock(StationBlock.Kind.SKILL,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredBlock<StationBlock> CONCEPT_RESEARCH_STATION = BLOCKS.register("concept_research_station", () -> new StationBlock(StationBlock.Kind.RESEARCH,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> CONCEPT_RESEARCH_STATION_ITEM = ITEMS.registerSimpleBlockItem("concept_research_station", CONCEPT_RESEARCH_STATION);
    public static final DeferredItem<BlockItem> SKILL_STATION_ITEM = ITEMS.registerSimpleBlockItem("skill_station", SKILL_STATION);
    /** the class banners: each class has a standing and a wall banner, placed from one item */
    public static final java.util.Map<String, DeferredBlock<com.craftsmithing.block.ClassBannerBlock>> BANNERS = new java.util.LinkedHashMap<>(), WALL_BANNERS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, DeferredItem<BlockItem>> BANNER_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (String cls : List.of("warrior", "ranger", "psyco", "summoner", "builder", "scavenger")) {
            var standing = BLOCKS.register(cls + "_banner", () -> new com.craftsmithing.block.ClassBannerBlock(cls, false,
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
            var wall = BLOCKS.register(cls + "_wall_banner", () -> new com.craftsmithing.block.ClassBannerBlock(cls, true,
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD).noOcclusion().noCollission().ignitedByLava()
                            .dropsLike(BANNERS.get(cls).get())));
            BANNERS.put(cls, standing); WALL_BANNERS.put(cls, wall);
            BANNER_ITEMS.put(cls, ITEMS.register(cls + "_banner", () -> new net.minecraft.world.item.StandingAndWallBlockItem(standing.get(), wall.get(), new Item.Properties(), net.minecraft.core.Direction.DOWN)));
        }
    }
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.ClassBannerBlock.Entity>> BANNER_BE =
            BLOCK_ENTITIES.register("class_banner", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.ClassBannerBlock.Entity::new,
                    java.util.stream.Stream.concat(BANNERS.values().stream(), WALL_BANNERS.values().stream()).map(DeferredBlock::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
    // ---------- metals: tin, lead and silver (copper, iron and gold are Minecraft's) ----------
    public static final List<String> NEW_METALS = List.of("tin", "lead", "silver");
    public static final java.util.Map<String, DeferredBlock<net.minecraft.world.level.block.Block>> ORES = new java.util.LinkedHashMap<>(), DEEPSLATE_ORES = new java.util.LinkedHashMap<>(),
            METAL_BLOCKS = new java.util.LinkedHashMap<>(), RAW_BLOCKS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, DeferredItem<Item>> RAW = new java.util.LinkedHashMap<>(), INGOTS = new java.util.LinkedHashMap<>(), NUGGETS = new java.util.LinkedHashMap<>();
    static {
        for (String m : NEW_METALS) {
            ORES.put(m, BLOCKS.registerSimpleBlock(m + "_ore", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_ORE)));
            DEEPSLATE_ORES.put(m, BLOCKS.registerSimpleBlock("deepslate_" + m + "_ore", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DEEPSLATE_IRON_ORE)));
            METAL_BLOCKS.put(m, BLOCKS.registerSimpleBlock(m + "_block", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_BLOCK)));
            RAW_BLOCKS.put(m, BLOCKS.registerSimpleBlock("raw_" + m + "_block", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.RAW_IRON_BLOCK)));
            for (var b : List.of(ORES.get(m), DEEPSLATE_ORES.get(m), METAL_BLOCKS.get(m), RAW_BLOCKS.get(m))) ITEMS.registerSimpleBlockItem(b);
            RAW.put(m, ITEMS.registerSimpleItem("raw_" + m));
            INGOTS.put(m, ITEMS.registerSimpleItem(m + "_ingot"));
            NUGGETS.put(m, ITEMS.registerSimpleItem(m + "_nugget"));
        }
    }

    // ---------- gems: ruby, topaz, sapphire, amber (deepslate ores only; used later for socketing and armour trims) ----------
    public static final List<String> GEMS = List.of("ruby", "topaz", "sapphire", "amber");
    public static final java.util.Map<String, DeferredBlock<net.minecraft.world.level.block.Block>> GEM_ORES = new java.util.LinkedHashMap<>(), GEM_BLOCKS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, DeferredItem<Item>> GEM_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (String g : GEMS) {
            GEM_ORES.put(g, BLOCKS.register("deepslate_" + g + "_ore", () -> new net.minecraft.world.level.block.DropExperienceBlock(
                    net.minecraft.util.valueproviders.UniformInt.of(3, 7), BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE))));
            GEM_BLOCKS.put(g, BLOCKS.registerSimpleBlock(g + "_block", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK)));
            ITEMS.registerSimpleBlockItem(GEM_ORES.get(g));
            ITEMS.registerSimpleBlockItem(GEM_BLOCKS.get(g));
            GEM_ITEMS.put(g, ITEMS.registerSimpleItem(g));
        }
    }

    // ---------- the tier 1 forge (a multiblock: see forge/ForgeLayout) ----------
    public static final DeferredBlock<com.craftsmithing.block.ForgeBlock> FORGE = BLOCKS.register("forge", () -> new com.craftsmithing.block.ForgeBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f, 6f).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion()
                    .lightLevel(st -> st.getValue(com.craftsmithing.block.ForgeBlock.LIT) ? 13 : 0)));
    public static final DeferredBlock<com.craftsmithing.block.ForgePartBlock> FORGE_PART = BLOCKS.register("forge_part", () -> new com.craftsmithing.block.ForgePartBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f, 6f).sound(SoundType.DEEPSLATE_BRICKS).noOcclusion()));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.ForgeBlock.Entity>> FORGE_BE =
            BLOCK_ENTITIES.register("forge", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.ForgeBlock.Entity::new, FORGE.get()).build(null));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.ForgePartBlock.Entity>> FORGE_PART_BE =
            BLOCK_ENTITIES.register("forge_part", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.ForgePartBlock.Entity::new, FORGE_PART.get()).build(null));
    // ---------- the tier 1 resource generator (see harvest/GenLayout) ----------
    public static final DeferredBlock<com.craftsmithing.block.AmberGeneratorBlock> AMBER_GENERATOR = BLOCKS.register("resource_generator", () -> new com.craftsmithing.block.AmberGeneratorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3f).sound(SoundType.POLISHED_DEEPSLATE).noOcclusion().lightLevel(s -> 6)));
    public static final DeferredBlock<com.craftsmithing.block.GeneratorPartBlock> GENERATOR_PART = BLOCKS.register("resource_generator_part", () -> new com.craftsmithing.block.GeneratorPartBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3f).sound(SoundType.POLISHED_DEEPSLATE).noOcclusion()));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.AmberGeneratorBlock.Entity>> AMBER_GENERATOR_BE =
            BLOCK_ENTITIES.register("resource_generator", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.AmberGeneratorBlock.Entity::new, AMBER_GENERATOR.get()).build(null));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.GeneratorPartBlock.Entity>> GENERATOR_PART_BE =
            BLOCK_ENTITIES.register("resource_generator_part", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.GeneratorPartBlock.Entity::new, GENERATOR_PART.get()).build(null));
    // ---------- the tier 1 bounding station (see bonding/BondLayout) ----------
    public static final DeferredBlock<com.craftsmithing.block.BoundingStationBlock> BOUNDING_STATION = BLOCKS.register("bounding_station", () -> new com.craftsmithing.block.BoundingStationBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final DeferredBlock<com.craftsmithing.block.BoundingSeatBlock> BOUNDING_SEAT = BLOCKS.register("bounding_seat", () -> new com.craftsmithing.block.BoundingSeatBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8f).sound(SoundType.WOOL).noOcclusion()));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.BoundingStationBlock.Entity>> BOUNDING_STATION_BE =
            BLOCK_ENTITIES.register("bounding_station", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.BoundingStationBlock.Entity::new, BOUNDING_STATION.get()).build(null));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.BoundingSeatBlock.Entity>> BOUNDING_SEAT_BE =
            BLOCK_ENTITIES.register("bounding_seat", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.BoundingSeatBlock.Entity::new, BOUNDING_SEAT.get()).build(null));
    // ---------- the tier 1 training yard (see training/YardLayout) ----------
    public static final DeferredBlock<com.craftsmithing.block.TrainingYardBlock> TRAINING_YARD = BLOCKS.register("training_yard", () -> new com.craftsmithing.block.TrainingYardBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<com.craftsmithing.block.YardPartBlock> YARD_PART = BLOCKS.register("training_dummy_part", () -> new com.craftsmithing.block.YardPartBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1f).sound(SoundType.GRASS).noOcclusion()));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.TrainingYardBlock.Entity>> TRAINING_YARD_BE =
            BLOCK_ENTITIES.register("training_yard", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.TrainingYardBlock.Entity::new, TRAINING_YARD.get()).build(null));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.craftsmithing.block.YardPartBlock.Entity>> YARD_PART_BE =
            BLOCK_ENTITIES.register("training_dummy_part", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(com.craftsmithing.block.YardPartBlock.Entity::new, YARD_PART.get()).build(null));
    public static final DeferredItem<com.craftsmithing.item.PartMouldItem> PART_MOULD = ITEMS.register("part_mould",
            () -> new com.craftsmithing.item.PartMouldItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<com.craftsmithing.item.ForgeBlueprintItem> FORGE_BLUEPRINT = ITEMS.register("forge_blueprint",
            () -> new com.craftsmithing.item.ForgeBlueprintItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final DeferredItem<BlockItem> COMBINATION_STATION_ITEM = ITEMS.registerSimpleBlockItem("combination_station", COMBINATION_STATION);

    // ---------- parts, blueprints, weapons ----------
    public static final DeferredItem<PartItem> SWORD_BLADE = ITEMS.register("sword_blade", () -> new PartItem("sword_blade", new Item.Properties()));
    public static final DeferredItem<PartItem> SWORD_HILT = ITEMS.register("sword_hilt", () -> new PartItem("sword_hilt", new Item.Properties()));
    public static final DeferredItem<PartItem> TOOL_ROD = ITEMS.register("tool_rod", () -> new PartItem("tool_rod", new Item.Properties()));
    public static final DeferredItem<PartItem> PICKAXE_HEAD = ITEMS.register("pickaxe_head", () -> new PartItem("pickaxe_head", new Item.Properties()));
    public static final DeferredItem<PartItem> AXE_HEAD = ITEMS.register("axe_head", () -> new PartItem("axe_head", new Item.Properties()));
    public static final DeferredItem<PartItem> SHOVEL_HEAD = ITEMS.register("shovel_head", () -> new PartItem("shovel_head", new Item.Properties()));
    public static final DeferredItem<PartItem> HOE_HEAD = ITEMS.register("hoe_head", () -> new PartItem("hoe_head", new Item.Properties()));
    public static final DeferredItem<PartItem> TOOL_BINDING = ITEMS.register("tool_binding", () -> new PartItem("tool_binding", new Item.Properties()));
    public static final DeferredItem<PartItem> BOW_LIMBS = ITEMS.register("bow_limbs", () -> new PartItem("bow_limbs", new Item.Properties()));
    public static final DeferredItem<PartItem> BOW_STRING = ITEMS.register("bow_string", () -> new PartItem("bow_string", new Item.Properties()));
    public static final DeferredItem<PartItem> STAFF_FOCUS_HOLDER = ITEMS.register("staff_focus_holder", () -> new PartItem("staff_focus_holder", new Item.Properties()));
    public static final DeferredItem<PartItem> STAFF_FOCUS = ITEMS.register("staff_focus", () -> new PartItem("staff_focus", new Item.Properties()));
    public static final DeferredItem<PartItem> MINION_MIND = ITEMS.register("minion_mind", () -> new PartItem("minion_mind", new Item.Properties()));
    public static final DeferredItem<PartItem> MINION_FOUNDATION = ITEMS.register("minion_foundation", () -> new PartItem("minion_foundation", new Item.Properties()));
    public static final DeferredItem<PartItem> MINION_LIMBS = ITEMS.register("minion_limbs", () -> new PartItem("minion_limbs", new Item.Properties()));
    public static final DeferredItem<BlueprintItem> SUMMON_STAFF_BLUEPRINT = ITEMS.register("summon_staff_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.SUMMON, List.of(PartType.STAFF_FOCUS_HOLDER, PartType.STAFF_FOCUS), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlueprintItem> RUNE_SLAB_MOLD = ITEMS.register("rune_slab_mold",
            () -> new BlueprintItem(StationBlock.Kind.ALTAR, List.of(PartType.MINION_MIND, PartType.MINION_FOUNDATION, PartType.MINION_LIMBS), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SummonStaffItem> SUMMON_STAFF = ITEMS.register("summon_staff", () -> new SummonStaffItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SummonerRingItem> SUMMONER_RING = ITEMS.register("summoner_ring", () -> new SummonerRingItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<MaterialMan>> MATERIAL_MAN = ENTITIES.register("material_man",
            () -> net.minecraft.world.entity.EntityType.Builder.of(MaterialMan::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.6f, 1.1f).clientTrackingRange(10).build("material_man"));
    public static final DeferredItem<PartItem> SMALL_GOLEM_CORE = ITEMS.register("small_golem_core", () -> new PartItem("small_golem_core", new Item.Properties()));
    public static final DeferredItem<PartItem> REPAIR_HAMMER_HEAD = ITEMS.register("repair_hammer_head", () -> new PartItem("repair_hammer_head", new Item.Properties()));
    public static final DeferredItem<BlueprintItem> BUILDER_BLUEPRINT = ITEMS.register("builder_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.BUILDER, List.of(PartType.SMALL_GOLEM_CORE, PartType.REPAIR_HAMMER_HEAD, PartType.TOOL_BINDING), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.craftsmithing.item.RepairHammerItem> REPAIR_HAMMER = ITEMS.register("repair_hammer",
            () -> new com.craftsmithing.item.RepairHammerItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.LesserGolem>> LESSER_GOLEM = ENTITIES.register("lesser_golem",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.LesserGolem::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.8f, 2.0f).clientTrackingRange(10).build("lesser_golem"));
    public static final DeferredItem<BlueprintItem> COMMON_SWORD_BLUEPRINT = ITEMS.register("common_sword_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.MELEE, List.of(PartType.SWORD_BLADE, PartType.SWORD_HILT), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlueprintItem> COMMON_PICKAXE_BLUEPRINT = ITEMS.register("common_pickaxe_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.TOOL, List.of(PartType.PICKAXE_HEAD, PartType.TOOL_BINDING), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CraftedSwordItem> CRAFTED_SWORD = ITEMS.register("crafted_sword",
            () -> new CraftedSwordItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CraftedPickaxeItem> CRAFTED_PICKAXE = ITEMS.register("crafted_pickaxe",
            () -> new CraftedPickaxeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CraftedPickaxeItem> CRAFTED_AXE = ITEMS.register("crafted_axe",
            () -> new CraftedPickaxeItem(com.craftsmithing.item.ToolKind.AXE, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CraftedPickaxeItem> CRAFTED_SHOVEL = ITEMS.register("crafted_shovel",
            () -> new CraftedPickaxeItem(com.craftsmithing.item.ToolKind.SHOVEL, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CraftedPickaxeItem> CRAFTED_HOE = ITEMS.register("crafted_hoe",
            () -> new CraftedPickaxeItem(com.craftsmithing.item.ToolKind.HOE, new Item.Properties().stacksTo(1)));
    /** the harvester's upgrade: all four tool heads (found in the failed workshop, by the scavenger banner) */
    public static final DeferredItem<BlueprintItem> HARVESTER_KIT_BLUEPRINT = ITEMS.register("harvester_kit_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.TOOL, List.of(PartType.PICKAXE_HEAD, PartType.AXE_HEAD, PartType.SHOVEL_HEAD, PartType.HOE_HEAD, PartType.TOOL_BINDING), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CraftedBowItem> CRAFTED_BOW = ITEMS.register("crafted_bow",
            () -> new CraftedBowItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlueprintItem> BOW_PARTS_BLUEPRINT = ITEMS.register("bow_parts_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.RANGED, List.of(PartType.BOW_LIMBS, PartType.BOW_STRING), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<QuiverItem> QUIVER = ITEMS.register("quiver", () -> new QuiverItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BackpackItem> BACKPACK = ITEMS.register("backpack", () -> new BackpackItem(new Item.Properties().stacksTo(1)));

    // ---------- class starter items ----------
    public static final DeferredItem<HealingPotionItem> HEALING_POTION = ITEMS.register("healing_potion",
            () -> new HealingPotionItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BuilderGloveItem> BUILDER_GLOVE = ITEMS.register("builder_glove",
            () -> new BuilderGloveItem(new Item.Properties().stacksTo(1)));
    // placeholders until their classes are built
    public static final DeferredItem<PartItem> GLOVE_CORE = ITEMS.register("glove_core", () -> new PartItem("glove_core", new Item.Properties()));
    public static final DeferredItem<PartItem> GLOVE_FRAME = ITEMS.register("glove_frame", () -> new PartItem("glove_frame", new Item.Properties()));
    public static final DeferredItem<PartItem> GLOVE_COVER = ITEMS.register("glove_cover", () -> new PartItem("glove_cover", new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.SpellBaseItem> BOLT_BASE = ITEMS.register("bolt_base", () -> new com.craftsmithing.item.SpellBaseItem("bolt_base", new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.SpellBaseItem> BLAST_BASE = ITEMS.register("blast_base", () -> new com.craftsmithing.item.SpellBaseItem("blast_base", new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.SpellPageItem> BOLT_SPELL = ITEMS.register("bolt_spell", () -> new com.craftsmithing.item.SpellPageItem(com.craftsmithing.spell.Spell.BOLT, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<com.craftsmithing.item.SpellPageItem> BLAST_SPELL = ITEMS.register("blast_spell", () -> new com.craftsmithing.item.SpellPageItem(com.craftsmithing.spell.Spell.BLAST, new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BlueprintItem> PSYCO_BLUEPRINT = ITEMS.register("psyco_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.PSYCO, List.of(PartType.GLOVE_CORE, PartType.GLOVE_FRAME, PartType.GLOVE_COVER, PartType.BOLT_BASE, PartType.BLAST_BASE), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.craftsmithing.item.ConceptItem> EARTH_CONCEPT = ITEMS.register("earth_concept", () -> new com.craftsmithing.item.ConceptItem(com.craftsmithing.spell.Concept.EARTH, new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.ConceptItem> ROT_CONCEPT = ITEMS.register("rot_concept", () -> new com.craftsmithing.item.ConceptItem(com.craftsmithing.spell.Concept.ROT, new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.GloveItem> PSYCO_GLOVE = ITEMS.register("psyco_glove", () -> new com.craftsmithing.item.GloveItem(new Item.Properties().stacksTo(1)));
    /** helps mana come back (in a Curios charm slot, or anywhere in the inventory without Curios) */
    public static final DeferredItem<Item> DREAM_CHARM = ITEMS.register("dream_charm", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override public void appendHoverText(ItemStack s, TooltipContext ctx, List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag f) {
            tip.add(net.minecraft.network.chat.Component.translatable("tooltip.craftsmithing.dream_charm").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        }
    });
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.BondSeat>> BOND_SEAT = ENTITIES.register("bond_seat",
            () -> net.minecraft.world.entity.EntityType.Builder.<com.craftsmithing.entity.BondSeat>of(com.craftsmithing.entity.BondSeat::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.01f, 0.01f).noSummon().clientTrackingRange(8).build("bond_seat"));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.SpellBolt>> SPELL_BOLT = ENTITIES.register("spell_bolt",
            () -> net.minecraft.world.entity.EntityType.Builder.<com.craftsmithing.entity.SpellBolt>of(com.craftsmithing.entity.SpellBolt::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(5).build("spell_bolt"));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.SpellBlast>> SPELL_BLAST = ENTITIES.register("spell_blast",
            () -> net.minecraft.world.entity.EntityType.Builder.<com.craftsmithing.entity.SpellBlast>of(com.craftsmithing.entity.SpellBlast::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(20).noSave().build("spell_blast"));

    private static DeferredItem<PlaceholderItem> placeholder(String name) {
        return ITEMS.register(name, () -> new PlaceholderItem(new Item.Properties().stacksTo(1)));
    }

    // ---------- enemies and the bestiary ----------
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.LivingRock>> LIVING_ROCK = ENTITIES.register("living_rock",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.LivingRock::new, net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.9f, 0.85f).eyeHeight(0.6f).clientTrackingRange(8).build("living_rock"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LIVING_ROCK_SPAWN_EGG = ITEMS.register("living_rock_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(LIVING_ROCK, 0x7A7A7A, 0xE8741C, new Item.Properties()));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.LesserCactoid>> LESSER_CACTOID = ENTITIES.register("lesser_cactoid",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.LesserCactoid::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.5f, 1.45f).eyeHeight(1.15f).clientTrackingRange(8).build("lesser_cactoid"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LESSER_CACTOID_SPAWN_EGG = ITEMS.register("lesser_cactoid_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(LESSER_CACTOID, 0x4E8A2E, 0xC8D878, new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.RawCactoidMeatItem> CACTOID_MEAT = ITEMS.register("cactoid_meat",
            () -> new com.craftsmithing.item.RawCactoidMeatItem(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).build())));
    public static final DeferredItem<Item> COOKED_CACTOID_MEAT = ITEMS.register("cooked_cactoid_meat",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build())));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.Ghosty>> GHOSTY = ENTITIES.register("ghosty",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.Ghosty::new, net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.6f, 1.2f).eyeHeight(0.9f).clientTrackingRange(8).build("ghosty"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GHOSTY_SPAWN_EGG = ITEMS.register("ghosty_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(GHOSTY, 0xEDEDED, 0x2A2A2A, new Item.Properties()));
    /** for the ranger class, later */
    public static final DeferredItem<Item> GHOSTY_CLOTH = ITEMS.register("ghosty_cloth", () -> new Item(new Item.Properties()));
    // ---------- demolitionist ----------
    public static final DeferredItem<PartItem> SLEDGEHAMMER_HEAD = ITEMS.register("sledgehammer_head", () -> new PartItem("sledgehammer_head", new Item.Properties()));
    public static final DeferredItem<CraftedPickaxeItem> CRAFTED_SLEDGEHAMMER = ITEMS.register("crafted_sledgehammer",
            () -> new CraftedPickaxeItem(com.craftsmithing.item.ToolKind.SLEDGEHAMMER, new Item.Properties().stacksTo(1)));
    // ---------- alchemist ----------
    public static final DeferredItem<PartItem> CANE_GRIP = ITEMS.register("cane_grip", () -> new PartItem("cane_grip", new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.CaneItem> CRAFTED_CANE = ITEMS.register("crafted_cane",
            () -> new com.craftsmithing.item.CaneItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<PartItem> SPEWER_BODY = ITEMS.register("spewer_body", () -> new PartItem("spewer_body", new Item.Properties()));
    public static final DeferredItem<PartItem> SPEWER_FAN = ITEMS.register("spewer_fan", () -> new PartItem("spewer_fan", new Item.Properties()));
    public static final DeferredItem<PartItem> SPEWER_TANK = ITEMS.register("spewer_tank", () -> new PartItem("spewer_tank", new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.SpewerItem> PRIMITIVE_SPEWER = ITEMS.register("primitive_spewer",
            () -> new com.craftsmithing.item.SpewerItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.SpewerShot>> SPEWER_SHOT = ENTITIES.register("spewer_shot",
            () -> net.minecraft.world.entity.EntityType.Builder.<com.craftsmithing.entity.SpewerShot>of(com.craftsmithing.entity.SpewerShot::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(4).updateInterval(2).noSave().build("spewer_shot"));
    /** the alchemist's kit: the cane grip and the spewer's body, fan and tank */
    public static final DeferredItem<BlueprintItem> ALCHEMIST_KIT_BLUEPRINT = ITEMS.register("alchemist_kit_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.TOOL, List.of(PartType.CANE_GRIP, PartType.SPEWER_BODY, PartType.SPEWER_FAN, PartType.SPEWER_TANK), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<PartItem> GRENADE_BASE = ITEMS.register("grenade_base", () -> new PartItem("grenade_base", new Item.Properties()));
    public static final DeferredItem<PartItem> GRENADE_TRIGGER = ITEMS.register("grenade_trigger", () -> new PartItem("grenade_trigger", new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.PrimitiveGrenadeItem> PRIMITIVE_GRENADE = ITEMS.register("primitive_grenade",
            () -> new com.craftsmithing.item.PrimitiveGrenadeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.PrimitiveGrenade>> PRIMITIVE_GRENADE_ENTITY = ENTITIES.register("primitive_grenade",
            () -> net.minecraft.world.entity.EntityType.Builder.<com.craftsmithing.entity.PrimitiveGrenade>of(com.craftsmithing.entity.PrimitiveGrenade::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("primitive_grenade"));
    /** the demolitionist's kit: grenade base and trigger (the sledgehammer joins it later) */
    public static final DeferredItem<BlueprintItem> DEMOLITION_KIT_BLUEPRINT = ITEMS.register("demolition_kit_blueprint",
            () -> new BlueprintItem(StationBlock.Kind.TOOL, List.of(PartType.SLEDGEHAMMER_HEAD, PartType.GRENADE_BASE, PartType.GRENADE_TRIGGER), new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.Lurker>> LURKER = ENTITIES.register("lurker",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.Lurker::new, net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.8f, 1.95f).eyeHeight(1.6f).clientTrackingRange(8).build("lurker"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LURKER_SPAWN_EGG = ITEMS.register("lurker_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(LURKER, 0x467F44, 0x1F301F, new Item.Properties()));
    /** a material (PartMaterial.HORN): sturdy parts that survive explosions */
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.Sludge>> SLUDGE = ENTITIES.register("sludge",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.Sludge::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.95f, 0.95f).eyeHeight(0.6f).clientTrackingRange(8).build("sludge"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SLUDGE_SPAWN_EGG = ITEMS.register("sludge_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(SLUDGE, 0x5E8C2E, 0x2C4415, new Item.Properties()));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.Dreep>> DREEP = ENTITIES.register("dreep",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.Dreep::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.9f, 1.1f).eyeHeight(0.85f).clientTrackingRange(10).build("dreep"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DREEP_SPAWN_EGG = ITEMS.register("dreep_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(DREEP, 0xE6E6E6, 0x2A2A2A, new Item.Properties()));
    /** Dreep Wool (the item) and its fall-proof blocks, one of each per dye colour */
    public static final java.util.Map<net.minecraft.world.item.DyeColor, DeferredItem<Item>> DREEP_WOOL = new java.util.EnumMap<>(net.minecraft.world.item.DyeColor.class);
    public static final java.util.Map<net.minecraft.world.item.DyeColor, net.neoforged.neoforge.registries.DeferredBlock<com.craftsmithing.block.DreepWoolBlock>> DREEP_WOOL_BLOCK = new java.util.EnumMap<>(net.minecraft.world.item.DyeColor.class);
    static {
        for (net.minecraft.world.item.DyeColor c : net.minecraft.world.item.DyeColor.values()) {
            DREEP_WOOL.put(c, ITEMS.register("dreep_wool_" + c.getName(), () -> new Item(new Item.Properties())));
            var b = BLOCKS.register("dreep_wool_block_" + c.getName(), () -> new com.craftsmithing.block.DreepWoolBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.WHITE_WOOL).mapColor(c.getMapColor())));
            DREEP_WOOL_BLOCK.put(c, b);
            ITEMS.registerSimpleBlockItem("dreep_wool_block_" + c.getName(), b);
        }
    }
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<com.craftsmithing.entity.TerraTortoise>> TERRA_TORTOISE = ENTITIES.register("terra_tortoise",
            () -> net.minecraft.world.entity.EntityType.Builder.of(com.craftsmithing.entity.TerraTortoise::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(1.2f, 0.9f).eyeHeight(0.8f).clientTrackingRange(10).build("terra_tortoise"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> TERRA_TORTOISE_SPAWN_EGG = ITEMS.register("terra_tortoise_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(TERRA_TORTOISE, 0x6F8F3A, 0xC8B27A, new Item.Properties()));
    /** shed by terra tortoises; for armour later */
    public static final DeferredItem<Item> TERRA_TORTOISE_SHELL_PIECE = ITEMS.register("terra_tortoise_shell_piece", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LURKER_HORN = ITEMS.register("lurker_horn", () -> new Item(new Item.Properties()));
    public static final DeferredItem<com.craftsmithing.item.BestiaryItem> BESTIARY_BOOK = ITEMS.register("bestiary_book",
            () -> new com.craftsmithing.item.BestiaryItem(new Item.Properties().stacksTo(1)));

    // ---------- menus ----------
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> SMITHING_MENU = MENUS.register("smithing_station",
            () -> new MenuType<>(ClassStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.AltarBindMenu>> ALTAR_BIND_MENU = MENUS.register("summoning_altar_bind",
            () -> new MenuType<>(com.craftsmithing.menu.AltarBindMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.GolemWorkshopMenu>> WORKSHOP_MENU = MENUS.register("golem_workshop",
            () -> new MenuType<>(com.craftsmithing.menu.GolemWorkshopMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.SpellStationMenu>> SPELL_STATION_MENU = MENUS.register("spell_station",
            () -> new MenuType<>(com.craftsmithing.menu.SpellStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.SkillStationMenu>> SKILL_STATION_MENU = MENUS.register("skill_station",
            () -> new MenuType<>(com.craftsmithing.menu.SkillStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.ResearchMenu>> RESEARCH_MENU = MENUS.register("concept_research_station",
            () -> new MenuType<>(com.craftsmithing.menu.ResearchMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<QuiverMenu>> QUIVER_MENU = MENUS.register("quiver",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(QuiverMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BackpackMenu>> BACKPACK_MENU = MENUS.register("backpack",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(BackpackMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<CombinationStationMenu>> COMBINATION_MENU = MENUS.register("combination_station",
            () -> new MenuType<>(CombinationStationMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.CastingMenu>> CASTING_MENU = MENUS.register("casting",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.craftsmithing.menu.CastingMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.ForgeMenu>> FORGE_MENU = MENUS.register("forge",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.craftsmithing.menu.ForgeMenu::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.craftsmithing")).icon(() -> CraftedSwordItem.make(PartMaterial.STONE, PartMaterial.WOOD, PartMaterial.WOOD))
            .displayItems((p, out) -> {
                out.accept(SMITHING_STATION_ITEM.get()); out.accept(SUMMONING_ALTAR_ITEM.get()); out.accept(GOLEM_WORKSHOP_ITEM.get());
                out.accept(COMBINATION_STATION_ITEM.get());
                out.accept(BESTIARY_BOOK.get()); out.accept(LIVING_ROCK_SPAWN_EGG.get()); out.accept(LESSER_CACTOID_SPAWN_EGG.get()); out.accept(GHOSTY_SPAWN_EGG.get()); out.accept(LURKER_SPAWN_EGG.get()); out.accept(SLUDGE_SPAWN_EGG.get()); out.accept(DREEP_SPAWN_EGG.get()); out.accept(TERRA_TORTOISE_SPAWN_EGG.get()); out.accept(TERRA_TORTOISE_SHELL_PIECE.get()); for (var w : DREEP_WOOL.values()) out.accept(w.get()); for (var w : DREEP_WOOL_BLOCK.values()) out.accept(w.get()); out.accept(LURKER_HORN.get()); out.accept(GHOSTY_CLOTH.get());
                for (PartMaterial m : PartMaterial.values()) out.accept(com.craftsmithing.item.CaneItem.make(m, m, m));
                for (PartMaterial m : PartMaterial.values()) out.accept(com.craftsmithing.item.SpewerItem.make(m, m, m));
                out.accept(com.craftsmithing.item.PrimitiveGrenadeItem.make("iron", "iron", "gunpowder", 1));
                out.accept(com.craftsmithing.item.PrimitiveGrenadeItem.make("copper", "copper", "redstone", 1));
                out.accept(CACTOID_MEAT.get()); out.accept(COOKED_CACTOID_MEAT.get());
                out.accept(PART_MOULD.get());
                out.accept(COMMON_SWORD_BLUEPRINT.get()); out.accept(COMMON_PICKAXE_BLUEPRINT.get()); out.accept(HARVESTER_KIT_BLUEPRINT.get()); out.accept(DEMOLITION_KIT_BLUEPRINT.get()); out.accept(ALCHEMIST_KIT_BLUEPRINT.get()); out.accept(BOW_PARTS_BLUEPRINT.get());
                out.accept(SUMMON_STAFF_BLUEPRINT.get()); out.accept(RUNE_SLAB_MOLD.get()); out.accept(BUILDER_BLUEPRINT.get());
                for (PartMaterial m : PartMaterial.values()) for (PartType t : PartType.values()) if (!t.stringPart) out.accept(t.make(m).copyWithCount(1));
                out.accept(PartType.BOW_STRING.make(StringMaterial.PLAIN));
                for (net.minecraft.world.item.DyeColor d : net.minecraft.world.item.DyeColor.values()) out.accept(PartType.BOW_STRING.make(d.getName()));
                for (PartMaterial m : PartMaterial.values()) out.accept(CraftedSwordItem.make(m, m, m));
                out.accept(CraftedSwordItem.make(PartMaterial.STONE, PartMaterial.WOOD, PartMaterial.WOOD));
                for (com.craftsmithing.item.ToolKind k : com.craftsmithing.item.ToolKind.values())
                    for (PartMaterial m : PartMaterial.values()) out.accept(CraftedPickaxeItem.make(k, m, m, m));
                for (PartMaterial m : PartMaterial.values()) out.accept(CraftedBowItem.make(m, StringMaterial.PLAIN, m));
                out.accept(CraftedBowItem.make(PartMaterial.STONE, "red", PartMaterial.WOOD));
                out.accept(QUIVER.get());
                for (PartMaterial m : PartMaterial.values()) out.accept(SummonStaffItem.make(m, m, m));
                ItemStack bound = SummonStaffItem.make(PartMaterial.STONE, PartMaterial.STONE, PartMaterial.WOOD);
                bound.set(MINION.get(), new com.craftsmithing.part.MinionParts("stone", "wood", "stone"));
                out.accept(bound);
                out.accept(SUMMONER_RING.get());
                for (PartMaterial m : PartMaterial.values()) out.accept(com.craftsmithing.item.RepairHammerItem.make(m, m, m));
                out.accept(BACKPACK.get());
                out.accept(HEALING_POTION.get()); out.accept(BUILDER_GLOVE.get());
                out.accept(PSYCO_BLUEPRINT.get()); out.accept(DREAM_CHARM.get());
                out.accept(SPELL_STATION_ITEM.get()); out.accept(SKILL_STATION_ITEM.get()); out.accept(CONCEPT_RESEARCH_STATION_ITEM.get());
                for (int r = 0; r < 3; r++) { out.accept(com.craftsmithing.item.ConceptItem.make(com.craftsmithing.spell.Concept.EARTH, r)); out.accept(com.craftsmithing.item.ConceptItem.make(com.craftsmithing.spell.Concept.ROT, r)); }
                for (var b : BANNER_ITEMS.values()) out.accept(b.get());
                for (PartMaterial m : PartMaterial.values()) out.accept(com.craftsmithing.item.GloveItem.make(m, m, m));
                for (com.craftsmithing.spell.Spell sp : com.craftsmithing.spell.Spell.values()) out.accept(com.craftsmithing.item.SpellPageItem.make(sp, "none"));
                out.accept(FORGE_BLUEPRINT.get());
                for (String g : GEMS) { out.accept(GEM_ORES.get(g).get()); out.accept(GEM_ITEMS.get(g).get()); out.accept(GEM_BLOCKS.get(g).get()); }
                for (String m : NEW_METALS) {
                    out.accept(ORES.get(m).get()); out.accept(DEEPSLATE_ORES.get(m).get()); out.accept(RAW.get(m).get()); out.accept(RAW_BLOCKS.get(m).get());
                    out.accept(INGOTS.get(m).get()); out.accept(NUGGETS.get(m).get()); out.accept(METAL_BLOCKS.get(m).get());
                }
            }).build());

    static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); COMPONENTS.register(bus); MENUS.register(bus); ATTACHMENTS.register(bus); TABS.register(bus); ENTITIES.register(bus); BLOCK_ENTITIES.register(bus); MOB_EFFECTS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(MATERIAL_MAN.get(), MaterialMan.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(LESSER_GOLEM.get(), com.craftsmithing.entity.LesserGolem.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(LIVING_ROCK.get(), com.craftsmithing.entity.LivingRock.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(LURKER.get(), com.craftsmithing.entity.Lurker.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(LURKER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.craftsmithing.entity.Lurker::canSpawn, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(TERRA_TORTOISE.get(), com.craftsmithing.entity.TerraTortoise.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(TERRA_TORTOISE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(DREEP.get(), com.craftsmithing.entity.Dreep.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(DREEP.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.minecraft.world.entity.animal.Animal::checkAnimalSpawnRules, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(SLUDGE.get(), com.craftsmithing.entity.Sludge.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(SLUDGE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.craftsmithing.entity.Sludge::canSpawn, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(GHOSTY.get(), com.craftsmithing.entity.Ghosty.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(GHOSTY.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.craftsmithing.entity.Ghosty::canSpawn, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(LESSER_CACTOID.get(), com.craftsmithing.entity.LesserCactoid.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(LESSER_CACTOID.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.craftsmithing.entity.LesserCactoid::canSpawn, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(LIVING_ROCK.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.craftsmithing.entity.LivingRock::canSpawn, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    private ModRegistry() {}
}
