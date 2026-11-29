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
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Craftsmithing.MODID);

    // ---------- data stored on items ----------
    /** On a part: what it's made of ("wood", "stone"). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MATERIAL = COMPONENTS.register("material",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    /** On a finished sword: its three parts. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> SWORD_PARTS = COMPONENTS.register("sword_parts",
            () -> DataComponentType.<SwordParts>builder().persistent(SwordParts.CODEC).networkSynchronized(SwordParts.STREAM).build());
    /** On a finished pickaxe: head, binding, rod. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordParts>> PICKAXE_PARTS = COMPONENTS.register("pickaxe_parts",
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

    // ---------- the player's class ----------
    /** "" until the player picks one on the class screen. Kept through death. */
    /** When each dead minion's respawn cooldown ends (game time). */
    public static final Supplier<AttachmentType<List<Long>>> MINION_COOLDOWNS = ATTACHMENTS.register("minion_cooldowns",
            () -> AttachmentType.<List<Long>>builder(() -> List.of()).serialize(Codec.LONG.listOf()).copyOnDeath().build());
    public static final Supplier<AttachmentType<String>> PLAYER_CLASS = ATTACHMENTS.register("player_class",
            () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().build());

    // ---------- blocks ----------
    public static final DeferredBlock<StationBlock> MELEE_STATION = BLOCKS.register("melee_station", () -> new StationBlock(StationBlock.Kind.MELEE,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<StationBlock> COMBINATION_STATION = BLOCKS.register("combination_station", () -> new StationBlock(StationBlock.Kind.COMBINATION,
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredBlock<StationBlock> TOOL_STATION = BLOCKS.register("tool_station", () -> new StationBlock(StationBlock.Kind.TOOL,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<StationBlock> RANGED_STATION = BLOCKS.register("ranged_station", () -> new StationBlock(StationBlock.Kind.RANGED,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<StationBlock> SUMMON_STATION = BLOCKS.register("summon_station", () -> new StationBlock(StationBlock.Kind.SUMMON,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> SUMMON_STATION_ITEM = ITEMS.registerSimpleBlockItem("summon_station", SUMMON_STATION);
    public static final DeferredBlock<StationBlock> SUMMONING_ALTAR = BLOCKS.register("summoning_altar", () -> new StationBlock(StationBlock.Kind.ALTAR,
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.5f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().noOcclusion().lightLevel(st -> 4)));
    public static final DeferredItem<BlockItem> SUMMONING_ALTAR_ITEM = ITEMS.registerSimpleBlockItem("summoning_altar", SUMMONING_ALTAR);
    public static final DeferredBlock<StationBlock> BUILDER_STATION = BLOCKS.register("builder_station", () -> new StationBlock(StationBlock.Kind.BUILDER,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> BUILDER_STATION_ITEM = ITEMS.registerSimpleBlockItem("builder_station", BUILDER_STATION);
    public static final DeferredBlock<StationBlock> GOLEM_WORKSHOP = BLOCKS.register("golem_workshop", () -> new StationBlock(StationBlock.Kind.WORKSHOP,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5f).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredItem<BlockItem> GOLEM_WORKSHOP_ITEM = ITEMS.registerSimpleBlockItem("golem_workshop", GOLEM_WORKSHOP);
    public static final DeferredItem<BlockItem> RANGED_STATION_ITEM = ITEMS.registerSimpleBlockItem("ranged_station", RANGED_STATION);
    public static final DeferredItem<BlockItem> TOOL_STATION_ITEM = ITEMS.registerSimpleBlockItem("tool_station", TOOL_STATION);
    public static final DeferredItem<BlockItem> MELEE_STATION_ITEM = ITEMS.registerSimpleBlockItem("melee_station", MELEE_STATION);
    public static final DeferredItem<BlockItem> COMBINATION_STATION_ITEM = ITEMS.registerSimpleBlockItem("combination_station", COMBINATION_STATION);

    // ---------- parts, blueprints, weapons ----------
    public static final DeferredItem<PartItem> SWORD_BLADE = ITEMS.register("sword_blade", () -> new PartItem("sword_blade", new Item.Properties()));
    public static final DeferredItem<PartItem> SWORD_HILT = ITEMS.register("sword_hilt", () -> new PartItem("sword_hilt", new Item.Properties()));
    public static final DeferredItem<PartItem> TOOL_ROD = ITEMS.register("tool_rod", () -> new PartItem("tool_rod", new Item.Properties()));
    public static final DeferredItem<PartItem> PICKAXE_HEAD = ITEMS.register("pickaxe_head", () -> new PartItem("pickaxe_head", new Item.Properties()));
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
    public static final DeferredItem<PlaceholderItem> NOVICE_WAND_BLUEPRINT = placeholder("novice_wand_blueprint");
    public static final DeferredItem<PlaceholderItem> MIND_CLEANSER = placeholder("mind_cleanser");

    private static DeferredItem<PlaceholderItem> placeholder(String name) {
        return ITEMS.register(name, () -> new PlaceholderItem(new Item.Properties().stacksTo(1)));
    }

    // ---------- menus ----------
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> MELEE_MENU = MENUS.register("melee_station",
            () -> new MenuType<>((id, inv) -> new ClassStationMenu(StationBlock.Kind.MELEE, id, inv), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> TOOL_MENU = MENUS.register("tool_station",
            () -> new MenuType<>((id, inv) -> new ClassStationMenu(StationBlock.Kind.TOOL, id, inv), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> RANGED_MENU = MENUS.register("ranged_station",
            () -> new MenuType<>((id, inv) -> new ClassStationMenu(StationBlock.Kind.RANGED, id, inv), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> SUMMON_MENU = MENUS.register("summon_station",
            () -> new MenuType<>((id, inv) -> new ClassStationMenu(StationBlock.Kind.SUMMON, id, inv), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> ALTAR_MENU = MENUS.register("summoning_altar",
            () -> new MenuType<>((id, inv) -> new ClassStationMenu(StationBlock.Kind.ALTAR, id, inv), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.AltarBindMenu>> ALTAR_BIND_MENU = MENUS.register("summoning_altar_bind",
            () -> new MenuType<>(com.craftsmithing.menu.AltarBindMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<ClassStationMenu>> BUILDER_MENU = MENUS.register("builder_station",
            () -> new MenuType<>((id, inv) -> new ClassStationMenu(StationBlock.Kind.BUILDER, id, inv), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<com.craftsmithing.menu.GolemWorkshopMenu>> WORKSHOP_MENU = MENUS.register("golem_workshop",
            () -> new MenuType<>(com.craftsmithing.menu.GolemWorkshopMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<QuiverMenu>> QUIVER_MENU = MENUS.register("quiver",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(QuiverMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BackpackMenu>> BACKPACK_MENU = MENUS.register("backpack",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(BackpackMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<CombinationStationMenu>> COMBINATION_MENU = MENUS.register("combination_station",
            () -> new MenuType<>(CombinationStationMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.craftsmithing")).icon(() -> CraftedSwordItem.make(PartMaterial.STONE, PartMaterial.WOOD, PartMaterial.WOOD))
            .displayItems((p, out) -> {
                out.accept(MELEE_STATION_ITEM.get()); out.accept(TOOL_STATION_ITEM.get()); out.accept(RANGED_STATION_ITEM.get());
                out.accept(SUMMON_STATION_ITEM.get()); out.accept(SUMMONING_ALTAR_ITEM.get());
                out.accept(BUILDER_STATION_ITEM.get()); out.accept(GOLEM_WORKSHOP_ITEM.get());
                out.accept(COMBINATION_STATION_ITEM.get());
                out.accept(COMMON_SWORD_BLUEPRINT.get()); out.accept(COMMON_PICKAXE_BLUEPRINT.get()); out.accept(BOW_PARTS_BLUEPRINT.get());
                out.accept(SUMMON_STAFF_BLUEPRINT.get()); out.accept(RUNE_SLAB_MOLD.get()); out.accept(BUILDER_BLUEPRINT.get());
                for (PartMaterial m : PartMaterial.values()) for (PartType t : PartType.values()) if (!t.stringPart) out.accept(t.make(m));
                out.accept(PartType.BOW_STRING.make(StringMaterial.PLAIN));
                for (net.minecraft.world.item.DyeColor d : net.minecraft.world.item.DyeColor.values()) out.accept(PartType.BOW_STRING.make(d.getName()));
                for (PartMaterial m : PartMaterial.values()) out.accept(CraftedSwordItem.make(m, m, m));
                out.accept(CraftedSwordItem.make(PartMaterial.STONE, PartMaterial.WOOD, PartMaterial.WOOD));
                for (PartMaterial m : PartMaterial.values()) out.accept(CraftedPickaxeItem.make(m, m, m));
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
                for (var it : List.of(NOVICE_WAND_BLUEPRINT, MIND_CLEANSER)) out.accept(it.get());
            }).build());

    static void register(net.neoforged.bus.api.IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); COMPONENTS.register(bus); MENUS.register(bus); ATTACHMENTS.register(bus); TABS.register(bus); ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(MATERIAL_MAN.get(), MaterialMan.createAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put(LESSER_GOLEM.get(), com.craftsmithing.entity.LesserGolem.createAttributes().build()));
    }

    private ModRegistry() {}
}
