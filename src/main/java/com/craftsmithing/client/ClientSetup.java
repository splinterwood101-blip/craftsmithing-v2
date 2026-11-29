package com.craftsmithing.client;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.HealingPotionItem;
import com.craftsmithing.item.PartItem;
import com.craftsmithing.item.QuiverItem;
import com.craftsmithing.part.StringMaterial;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import com.craftsmithing.playerclass.PlayerClass;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = Craftsmithing.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            // parts look different per material; the healing potion has an empty look
            for (Item part : new Item[]{ModRegistry.SWORD_BLADE.get(), ModRegistry.SWORD_HILT.get(), ModRegistry.TOOL_ROD.get(),
                    ModRegistry.PICKAXE_HEAD.get(), ModRegistry.TOOL_BINDING.get(), ModRegistry.BOW_LIMBS.get(),
                    ModRegistry.STAFF_FOCUS_HOLDER.get(), ModRegistry.STAFF_FOCUS.get(), ModRegistry.MINION_MIND.get(),
                    ModRegistry.MINION_FOUNDATION.get(), ModRegistry.MINION_LIMBS.get(),
                    ModRegistry.SMALL_GOLEM_CORE.get(), ModRegistry.REPAIR_HAMMER_HEAD.get()})
                ItemProperties.register(part, Craftsmithing.id("material"), (s, l, en, seed) -> PartItem.material(s).ordinal());
            ItemProperties.register(ModRegistry.QUIVER.get(), Craftsmithing.id("full"), (s, l, en, seed) -> QuiverItem.arrowCount(s) > 0 ? 1 : 0);
            ItemProperties.register(ModRegistry.HEALING_POTION.get(), Craftsmithing.id("empty"), (s, l, en, seed) -> HealingPotionItem.empty(s) ? 1 : 0);
        });
        NeoForge.EVENT_BUS.addListener(ClientSetup::inventoryButton);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent e) {
        e.register(ModRegistry.MELEE_MENU.get(), ClassStationScreen::new);
        e.register(ModRegistry.TOOL_MENU.get(), ClassStationScreen::new);
        e.register(ModRegistry.RANGED_MENU.get(), ClassStationScreen::new);
        e.register(ModRegistry.SUMMON_MENU.get(), ClassStationScreen::new);
        e.register(ModRegistry.ALTAR_MENU.get(), ClassStationScreen::new);
        e.register(ModRegistry.ALTAR_BIND_MENU.get(), AltarBindScreen::new);
        e.register(ModRegistry.QUIVER_MENU.get(), QuiverScreen::new);
        e.register(ModRegistry.BACKPACK_MENU.get(), BackpackScreen::new);
        e.register(ModRegistry.COMBINATION_MENU.get(), CombinationStationScreen::new);
        e.register(ModRegistry.BUILDER_MENU.get(), ClassStationScreen::new);
        e.register(ModRegistry.WORKSHOP_MENU.get(), GolemWorkshopScreen::new);
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional e) { PartsItemRenderer.allModels().forEach(e::register); }

    @SubscribeEvent
    public static void items(RegisterClientExtensionsEvent e) {
        e.registerItem(new IClientItemExtensions() {
            private PartsItemRenderer r;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (r == null) r = new PartsItemRenderer();
                return r;
            }
        }, ModRegistry.CRAFTED_SWORD.get(), ModRegistry.CRAFTED_PICKAXE.get(), ModRegistry.CRAFTED_BOW.get(), ModRegistry.SUMMON_STAFF.get(), ModRegistry.REPAIR_HAMMER.get());
    }

    @SubscribeEvent
    public static void entities(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModRegistry.MATERIAL_MAN.get(), MaterialManRenderer::new);
        e.registerEntityRenderer(ModRegistry.LESSER_GOLEM.get(), LesserGolemRenderer::new);
    }

    /** loose bow strings take their wool colour */
    @SubscribeEvent
    public static void colours(RegisterColorHandlersEvent.Item e) {
        e.register((s, tint) -> tint == 0 ? 0xFF000000 | StringMaterial.colour(PartItem.stringMaterial(s)) : -1, ModRegistry.BOW_STRING.get());
    }

    /** the quiver on players' backs */
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (PlayerSkin.Model skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer r) r.addLayer(new QuiverLayer(r));
        }
    }

    /** A small "Class" button above the inventory that shows your class card again. */
    private static void inventoryButton(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof InventoryScreen inv)) return;
        PlayerClass c = PlayerClass.byId(ClientClass.classId);
        if (c == null) return;
        e.addListener(Button.builder(Component.translatable("screen.craftsmithing.class_button"),
                        b -> net.minecraft.client.Minecraft.getInstance().setScreen(new ClassPickerScreen(false, c.ordinal())))
                .bounds(inv.getGuiLeft() + 126, inv.getGuiTop() - 16, 44, 14).build());
    }

    private ClientSetup() {}
}
