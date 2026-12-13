package com.craftsmithing.combat;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.forge.MetalEffects;
import com.craftsmithing.part.PartMaterial;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Physical damage types. A weapon's type comes from the item tags craftsmithing:slash_weapons, blunt_weapons and
 * pierce_weapons (pickaxe = pierce, axe and hoe = slash, shovel = blunt, plus swords, hammers, maces and tridents).
 *
 * Concrete creatures shrug off slashes but crack under blunt and piercing hits; organic ones are cut by slashes;
 * non-physical ones take half from physical hits, except blunt (shovel-like) weapons and silver.
 */
public enum Physical {
    SLASH("slash"), BLUNT("blunt"), PIERCE("pierce");

    public final String id;
    public final TagKey<Item> tag;

    Physical(String id) { this.id = id; tag = TagKey.create(Registries.ITEM, Craftsmithing.id(id + "_weapons")); }

    public static final float RESIST = 0.5f, WEAK = 1.5f, CUT = 1.25f;

    @Nullable
    public static Physical of(ItemStack s) {
        if (s.isEmpty()) return null;
        for (Physical p : new Physical[]{PIERCE, BLUNT, SLASH}) if (s.is(p.tag)) return p;
        return null;
    }

    /** how much of a hit of this type a creature of this kind takes (type null = a bare-handed or unknown hit) */
    public static float multiplier(MobKind kind, @Nullable Physical type, @Nullable PartMaterial metal) {
        if (kind == null) return 1;
        return switch (kind) {
            case CONCRETE -> type == SLASH ? RESIST : type == BLUNT || type == PIERCE ? WEAK : 1;
            case ORGANIC -> type == SLASH ? CUT : 1;
            case NON_PHYSICAL -> type == BLUNT || metal == PartMaterial.SILVER ? 1 : RESIST;
        };
    }

    /** melee hits only: arrows, spells, fire, falling and so on are left alone */
    public static void hurt(LivingIncomingDamageEvent e) {
        DamageSource src = e.getSource();
        if (src.is(Blast.TYPE)) { float b = Blast.multiplier(MobKind.of(e.getEntity())); if (b != 1) e.setAmount(e.getAmount() * b); return; }
        if (!src.is(DamageTypes.PLAYER_ATTACK) && !src.is(DamageTypes.MOB_ATTACK)) return;
        Entity attacker = src.getEntity();
        if (attacker == null || src.getDirectEntity() != attacker) return;
        MobKind kind = MobKind.of(e.getEntity());
        if (kind == null) return;
        ItemStack weapon = src.getWeaponItem();
        if ((weapon == null || weapon.isEmpty()) && attacker instanceof LivingEntity l) weapon = l.getMainHandItem();
        Physical type = weapon == null ? null : of(weapon);
        float m = multiplier(kind, type, MetalEffects.striking(attacker));
        if (m != 1) e.setAmount(e.getAmount() * m);
    }
}
