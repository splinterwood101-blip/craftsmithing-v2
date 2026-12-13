package com.craftsmithing.client;

import com.craftsmithing.combat.Physical;
import com.craftsmithing.net.Packets;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The bestiary on the player's side: which creatures they've seen (sent by the server) and the book's pages, read
 * from assets/<mod>/bestiary/<name>.json:
 *   {"entity": "craftsmithing:living_rock", "faction": "corrupted_amber", "drops": ["minecraft:cobblestone", ...]}
 * Its words come from the language file: bestiary.<mod>.<name>.habitat, bestiary.<mod>.<name>.lore and
 * faction.<mod>.<faction>, so pages can be added with a resource pack.
 */
public final class ClientBestiary {
    public record Entry(ResourceLocation id, EntityType<?> type, String faction, List<ResourceLocation> drops) {
        public String key(String what) { return "bestiary." + id.getNamespace() + "." + id.getPath() + "." + what; }
        public Component name() { return type.getDescription(); }
    }

    static final Set<String> SEEN = new HashSet<>();

    public static void receive(Packets.BestiarySeen p) {
        if (!p.fresh()) SEEN.clear();
        SEEN.addAll(p.ids());
        if (!p.fresh()) return;
        Minecraft mc = Minecraft.getInstance();
        for (Entry e : entries()) {
            if (!p.ids().contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.type()).toString())) continue;
            if (mc.player != null) mc.player.displayClientMessage(Component.translatable("bestiary.craftsmithing.new", e.name()).withStyle(ChatFormatting.GOLD), true);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        }
    }

    public static boolean seen(Entry e) { return SEEN.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.type()).toString()); }

    /** the book's pages, sorted by name */
    public static List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        Map<ResourceLocation, Resource> files = Minecraft.getInstance().getResourceManager().listResources("bestiary", rl -> rl.getPath().endsWith(".json"));
        for (var f : files.entrySet()) {
            String path = f.getKey().getPath();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(f.getKey().getNamespace(), path.substring("bestiary/".length(), path.length() - 5));
            try (Reader r = f.getValue().openAsReader()) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                ResourceLocation ent = ResourceLocation.parse(o.get("entity").getAsString());
                if (!BuiltInRegistries.ENTITY_TYPE.containsKey(ent)) continue;
                List<ResourceLocation> drops = new ArrayList<>();
                if (o.has("drops")) for (JsonElement d : o.getAsJsonArray("drops")) drops.add(ResourceLocation.parse(d.getAsString()));
                out.add(new Entry(id, BuiltInRegistries.ENTITY_TYPE.get(ent), o.has("faction") ? o.get("faction").getAsString() : "unknown", drops));
            } catch (Exception ex) {
                com.mojang.logging.LogUtils.getLogger().warn("Bad bestiary page {}: {}", f.getKey(), ex.toString());
            }
        }
        out.sort((a, b) -> a.name().getString().compareToIgnoreCase(b.name().getString()));
        return out;
    }

    /** a weapon's damage type id (slash, blunt, pierce, blast), or null */
    public static String damageType(net.minecraft.world.item.ItemStack s) {
        if (s.is(com.craftsmithing.combat.Blast.WEAPONS)) return "blast";
        Physical t = Physical.of(s);
        return t == null ? null : t.id;
    }

    /** how hard a damage type hits a kind of creature */
    public static float multiplier(String type, com.craftsmithing.combat.MobKind kind) {
        if ("blast".equals(type)) return com.craftsmithing.combat.Blast.multiplier(kind);
        for (Physical p : Physical.values()) if (p.id.equals(type)) return Physical.multiplier(kind, p, null);
        return 1;
    }

    /** the mod's weapons, for the bestiary's Weapons pages: every item of ours with a damage type */
    public static List<net.minecraft.world.item.Item> weapons() {
        List<net.minecraft.world.item.Item> out = new ArrayList<>();
        for (var item : BuiltInRegistries.ITEM) {
            if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(com.craftsmithing.Craftsmithing.MODID)) continue;
            if (damageType(new net.minecraft.world.item.ItemStack(item)) != null) out.add(item);
        }
        out.sort((a, b) -> a.getDescription().getString().compareToIgnoreCase(b.getDescription().getString()));
        return out;
    }

    /** weapons say what kind of hit they do */
    public static void tooltip(ItemTooltipEvent e) {
        String t = damageType(e.getItemStack());
        if (t != null) e.getToolTip().add(Component.translatable("damage_type.craftsmithing.tooltip",
                Component.translatable("damage_type.craftsmithing." + t)).withStyle(ChatFormatting.DARK_GRAY));
    }

    private ClientBestiary() {}
}
