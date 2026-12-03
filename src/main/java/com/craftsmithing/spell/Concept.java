package com.craftsmithing.spell;

import com.craftsmithing.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.phys.Vec3;

/**
 * Concepts power spells. A concept is made at the concept research station (the "steady the thought" mini game),
 * which also gives it a rank: unclear (-25% damage and effect), clear (normal) or focused (+25%).
 *  - none: a plain spell (purple)
 *  - earth: hits harder and knocks back further (brown)
 *  - rot: puts the rot effect on what it hits (green); constructs and spirits can't rot
 */
public enum Concept {
    NONE("none", 0, 0.0f, ChatFormatting.LIGHT_PURPLE),
    EARTH("earth", 1, 0.15f, ChatFormatting.GOLD),
    ROT("rot", 2, 0.25f, ChatFormatting.DARK_GREEN);

    public static final String[] RANKS = {"unclear", "clear", "focused"};
    private static final float[] RANK_POWER = {0.75f, 1.0f, 1.25f};
    /** golems, robots, elementals, ghosts, revenants and spirits: they can't rot */
    public static final TagKey<EntityType<?>> ROT_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("craftsmithing", "rot_immune"));

    public final String id;
    /** how hard the research mini game is (1 = earth, 2 = rot) */
    public final int difficulty;
    /** the item-model value that picks the page's colours */
    public final float model;
    public final ChatFormatting colour;

    Concept(String id, int difficulty, float model, ChatFormatting colour) { this.id = id; this.difficulty = difficulty; this.model = model; this.colour = colour; }

    /** what one research attempt costs: an amount of items matching a test (shown as {@code icon}) */
    public record Need(String key, net.minecraft.world.item.Item icon, java.util.function.Predicate<net.minecraft.world.item.ItemStack> test, int count) {}

    /** the materials for researching this concept (none for the plain concept, which can't be researched) */
    public java.util.List<Need> needs() {
        return switch (this) {
            case EARTH -> java.util.List.of(
                    new Need("dirt", net.minecraft.world.item.Items.DIRT, s -> s.is(net.minecraft.world.item.Items.DIRT), 10),
                    new Need("stone", net.minecraft.world.item.Items.STONE, s -> s.is(net.minecraft.world.item.Items.STONE) || s.is(net.minecraft.world.item.Items.COBBLESTONE), 10));
            case ROT -> java.util.List.of(new Need("rotten_flesh", net.minecraft.world.item.Items.ROTTEN_FLESH, s -> s.is(net.minecraft.world.item.Items.ROTTEN_FLESH), 20));
            default -> java.util.List.of();
        };
    }

    /** the concepts the research station lists */
    public static java.util.List<Concept> researchable() { return java.util.Arrays.stream(values()).filter(c -> !c.needs().isEmpty()).toList(); }

    public static Concept byId(String id) {
        for (Concept c : values()) if (c.id.equals(id)) return c;
        return NONE;
    }

    public static float power(int rank) { return RANK_POWER[Math.max(0, Math.min(2, rank))]; }

    public static Component rankName(int rank) {
        ChatFormatting f = rank <= 0 ? ChatFormatting.GRAY : rank == 1 ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
        return Component.translatable("concept.craftsmithing.rank." + RANKS[Math.max(0, Math.min(2, rank))]).withStyle(f);
    }

    public static boolean canRot(LivingEntity e) {
        return !e.getType().is(ROT_IMMUNE) && !(e instanceof AbstractGolem) && !(e instanceof com.craftsmithing.entity.LesserGolem)
                && !(e instanceof com.craftsmithing.entity.MaterialMan);
    }

    /** what the concept does to something a spell hit; knockback comes from {@code from} */
    public void onHit(LivingEntity target, int rank, double knock, Vec3 from, boolean blast) {
        float p = power(rank);
        switch (this) {
            case EARTH -> {
                Vec3 d = target.position().subtract(from).multiply(1, 0, 1);
                if (d.lengthSqr() > 1e-4) { d = d.normalize(); target.knockback(knock * 1.8 * p, -d.x, -d.z); }
            }
            case ROT -> {
                if (canRot(target)) target.addEffect(new MobEffectInstance(ModRegistry.ROT, Math.round((blast ? 80 : 100) * p), 0));
            }
            default -> { if (blast && knock > 0) { Vec3 d = target.position().subtract(from).multiply(1, 0, 1); if (d.lengthSqr() > 1e-4) { d = d.normalize(); target.knockback(knock * p, -d.x, -d.z); } } }
        }
    }
}
