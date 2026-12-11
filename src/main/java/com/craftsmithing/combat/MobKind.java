package com.craftsmithing.combat;

import com.craftsmithing.Craftsmithing;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The three kinds of creature. Which kind a mob is comes from the entity tags craftsmithing:concrete,
 * craftsmithing:organic and craftsmithing:non_physical, so any mob (vanilla or from other mods) can be sorted in with
 * a data pack.
 */
public enum MobKind {
    /** stone, constructs */
    CONCRETE("concrete", 0xFF8F8F8F),
    /** living things, and undead that still have a body */
    ORGANIC("organic", 0xFF6FA83A),
    /** spirits, ghosts and other things without a real body */
    NON_PHYSICAL("non_physical", 0xFF9C8FE0);

    public final String id;
    public final int colour;
    public final TagKey<EntityType<?>> tag;

    MobKind(String id, int colour) { this.id = id; this.colour = colour; tag = TagKey.create(Registries.ENTITY_TYPE, Craftsmithing.id(id)); }

    @Nullable
    public static MobKind of(EntityType<?> type) {
        for (MobKind k : values()) if (type.is(k.tag)) return k;
        return null;
    }

    @Nullable
    public static MobKind of(LivingEntity e) { return of(e.getType()); }
}
