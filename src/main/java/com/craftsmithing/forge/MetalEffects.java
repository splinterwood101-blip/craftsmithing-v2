package com.craftsmithing.forge;

import com.craftsmithing.entity.LesserGolem;
import com.craftsmithing.entity.MaterialMan;
import com.craftsmithing.item.CraftedBowItem;
import com.craftsmithing.item.CraftedPickaxeItem;
import com.craftsmithing.item.CraftedSwordItem;
import com.craftsmithing.item.GloveItem;
import com.craftsmithing.item.RepairHammerItem;
import com.craftsmithing.item.SummonStaffItem;
import com.craftsmithing.part.PartMaterial;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What metal parts do in a fight: gold hurts constructs (golems) more, silver hurts paranormal and magic creatures
 * (the undead, witches, spellcasting illagers, vexes, blazes, endermen, ghasts) more. It goes by the part that does
 * the hitting: a sword's blade, a tool's head, a bow's limbs, a glove's core, a golem's arms, a Material Man's limbs.
 */
public final class MetalEffects {
    public static final float BONUS = 1.5f;

    @Nullable
    public static PartMaterial striking(Entity attacker) {
        if (attacker instanceof LesserGolem g) return g.arms();
        if (attacker instanceof MaterialMan m) return m.limbs();
        if (!(attacker instanceof Player p)) return null;
        ItemStack s = p.getMainHandItem();
        if (s.getItem() instanceof CraftedSwordItem) return CraftedSwordItem.parts(s).bladeMat();
        if (s.getItem() instanceof CraftedPickaxeItem) return CraftedPickaxeItem.parts(s).bladeMat();
        if (s.getItem() instanceof CraftedBowItem) return CraftedBowItem.parts(s).bladeMat();
        if (s.getItem() instanceof GloveItem) return GloveItem.parts(s).bladeMat();
        if (s.getItem() instanceof SummonStaffItem) return SummonStaffItem.parts(s).bladeMat();
        if (s.getItem() instanceof RepairHammerItem) return RepairHammerItem.parts(s).bladeMat();
        return null;
    }

    public static boolean construct(LivingEntity e) { return e instanceof AbstractGolem || e instanceof LesserGolem || e.getType().is(com.craftsmithing.combat.MobKind.CONCRETE.tag); }

    public static boolean paranormal(LivingEntity e) {
        return e.getType().is(EntityTypeTags.UNDEAD) || e.getType().is(com.craftsmithing.combat.MobKind.NON_PHYSICAL.tag) || e instanceof Witch || e instanceof SpellcasterIllager || e instanceof Vex
                || e instanceof Blaze || e instanceof EnderMan || e instanceof Ghast;
    }

    public static void hurt(LivingIncomingDamageEvent e) {
        Entity src = e.getSource().getEntity();
        if (src == null || e.getSource().is(com.craftsmithing.combat.Blast.TYPE)) return; // a grenade's casing decides that, not what's in your hand
        PartMaterial m = striking(src);
        if (m == PartMaterial.GOLD && construct(e.getEntity())) e.setAmount(e.getAmount() * BONUS);
        else if (m == PartMaterial.SILVER && paranormal(e.getEntity())) e.setAmount(e.getAmount() * BONUS);
    }

    private MetalEffects() {}
}
