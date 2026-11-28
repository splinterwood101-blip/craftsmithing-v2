package com.craftsmithing.playerclass;

import com.craftsmithing.ModRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * The six classes you can start as. Goods and bads are only shown on the class screens for now
 * (no real bonuses yet). You can still craft any class's gear later with its blueprints.
 */
public enum PlayerClass {
    MELEE("melee", "Melee", "⚔", 0xFF2200,
            List.of(() -> ModRegistry.COMMON_SWORD_BLUEPRINT.get(), () -> ModRegistry.HEALING_POTION.get()),
            List.of("Up-close fights and duels", "Taking hits: tough and hard to knock back", "Groups of zombies, husks and other mobs that rush you"),
            List.of("Enemies that stay at range (skeletons, blazes, witches)", "Flying mobs like phantoms and ghasts", "Gets worn down when kited or swarmed in the open")),
    RANGED("ranged", "Ranged", "➶", 0x33FF00,
            List.of(() -> ModRegistry.BOW_PARTS_BLUEPRINT.get(), () -> ModRegistry.QUIVER.get()),
            List.of("Damage from a safe distance", "Picking off flying and far-away mobs", "Opening fights before enemies reach you"),
            List.of("Fragile when something gets close", "Tight spaces like caves and corridors", "Runs low without arrows")),
    PSYCO_NETIC("psyco_netic", "Psyco-netic", "✦", 0x7700FF,
            List.of(() -> ModRegistry.NOVICE_WAND_BLUEPRINT.get(), () -> ModRegistry.MIND_CLEANSER.get()),
            List.of("Powers that hit groups and ignore armour", "Controlling the fight (slowing, pushing, stunning)", "Clearing bad effects with the mind cleanser"),
            List.of("Mana dependent: needs mana to cast spells and a good sleep to refill it", "Needs time and focus between casts",
                    "Elements aren't a catch-all: fire spells do badly against fire enemies",
                    "Casting with too little mana still works, but builds up bad effects on body and mind")),
    SUMMONER("summoner", "Summoner", "☗", 0x00E1FF,
            List.of(() -> ModRegistry.SUMMON_STAFF_BLUEPRINT.get(), () -> ModRegistry.RUNE_SLAB_MOLD.get(), () -> ModRegistry.SUMMONER_RING.get()),
            List.of("Minions fight for you, so you stay out of danger", "Outnumbering enemies in long fights", "Protecting an area or another player"),
            List.of("Weak on your own, especially if the minions fall", "Slow to get going at the start of a fight",
                    "Big area attacks and bosses wipe minions out", "Has a limited number of summoning slots")),
    BUILDER("builder", "Builder", "⛏", 0xFBFF00,
            List.of(() -> ModRegistry.LESSER_GOLEM_BLUEPRINT.get(), () -> ModRegistry.BUILDER_GLOVE.get()),
            List.of("Better quality crafting, and sells things for more", "Golems and defences that hold a base", "Fights on your own ground",
                    "Can bring golems along"),
            List.of("Weaker far from home or while exploring", "Set-up takes time before a fight", "Little personal damage",
                    "If your golem dies in a fight, you're at a big disadvantage")),
    SCAVENGER("scavenger", "Scavenger", "⛃", 0xFF7B00,
            List.of(() -> ModRegistry.COMMON_PICKAXE_BLUEPRINT.get(), () -> ModRegistry.BACKPACK.get()),
            List.of("Mining and gathering faster", "Carrying more with the backpack", "Finding extra loot from blocks and chests",
                    "Getting more from killing mobs", "Better buying prices"),
            List.of("Low damage in a straight fight", "Struggles against bosses and elite mobs", "Best at avoiding fights rather than winning them"));

    public final String id, title, icon;
    public final int colour;
    private final List<Supplier<? extends Item>> starters;
    public final List<String> goods, bads;

    PlayerClass(String id, String title, String icon, int colour, List<Supplier<? extends Item>> starters, List<String> goods, List<String> bads) {
        this.id = id; this.title = title; this.icon = icon; this.colour = colour; this.starters = starters; this.goods = goods; this.bads = bads;
    }

    public List<ItemStack> starterItems() { return starters.stream().map(s -> new ItemStack(s.get())).toList(); }

    public static PlayerClass byId(String id) {
        for (PlayerClass c : values()) if (c.id.equals(id)) return c;
        return null;
    }
}
