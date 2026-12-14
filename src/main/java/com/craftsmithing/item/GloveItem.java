package com.craftsmithing.item;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.entity.SpellBlast;
import com.craftsmithing.entity.SpellBolt;
import com.craftsmithing.mana.Mana;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SwordParts;
import com.craftsmithing.spell.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The novice psyco-netic glove: core + frame + cover, put together at the combination station (no tool rod).
 * Held like a weapon; right-click casts the selected spell. The core sets cast speed and spell power (stone hits
 * harder but casts slower); the frame and cover set durability (one cast each). It has 4 spell slots, filled at the
 * skill station; tap R to switch to the next spell, hold R for the spell wheel.
 * Like the other crafted tools it never breaks: at 0 durability it stops casting until it's repaired.
 */
public class GloveItem extends Item {
    public static final int SLOTS = 4;
    /** by core material [wood, stone] */
    private static final int[] CAST_TICKS = {20, 26, 18, 16, 24, 30, 14, 20, 22};
    private static final float[] BOLT_DAMAGE = {3, 4, 4, 4.5f, 5, 5.5f, 6.5f, 5, 3}, BLAST_DAMAGE = {6, 8, 8, 9, 10, 11, 13, 10, 6};
    /** by frame and cover material [wood, stone]: together 150 (wood) to 250 (stone) casts */
    private static final int[] PART_DURABILITY = {75, 125, 110, 90, 180, 220, 50, 150, 240};

    public GloveItem(Properties p) { super(p); }

    public static ItemStack make(PartMaterial core, PartMaterial frame, PartMaterial cover) {
        ItemStack s = new ItemStack(ModRegistry.PSYCO_GLOVE.get());
        s.set(ModRegistry.GLOVE_PARTS.get(), new SwordParts(core.id, frame.id, cover.id));
        s.set(DataComponents.MAX_DAMAGE, durability(frame, cover) + 1);
        s.set(DataComponents.DAMAGE, 0);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        s.set(ModRegistry.GLOVE_SPELLS.get(), List.of("", "", "", ""));
        return s;
    }

    public static int durability(PartMaterial frame, PartMaterial cover) { return PART_DURABILITY[frame.ordinal()] + PART_DURABILITY[cover.ordinal()]; }

    /** core, frame, cover */
    public static SwordParts parts(ItemStack s) { return s.getOrDefault(ModRegistry.GLOVE_PARTS.get(), new SwordParts("wood", "wood", "wood")); }

    public static int castTicks(ItemStack s) { return CAST_TICKS[parts(s).bladeMat().ordinal()]; }

    public static float damage(ItemStack s, Spell sp) { int c = parts(s).bladeMat().ordinal(); return sp == Spell.BLAST ? BLAST_DAMAGE[c] : BOLT_DAMAGE[c]; }

    public static List<String> spells(ItemStack s) {
        List<String> l = new ArrayList<>(s.getOrDefault(ModRegistry.GLOVE_SPELLS.get(), List.of()));
        while (l.size() < SLOTS) l.add("");
        return l;
    }

    public static void setSpell(ItemStack s, int i, String slot) {
        List<String> l = spells(s);
        l.set(i, slot);
        s.set(ModRegistry.GLOVE_SPELLS.get(), List.copyOf(l));
    }

    public static int selected(ItemStack s) { return Math.floorMod(s.getOrDefault(ModRegistry.GLOVE_SLOT.get(), 0), SLOTS); }

    public static void select(ItemStack s, int i) { s.set(ModRegistry.GLOVE_SLOT.get(), Math.floorMod(i, SLOTS)); }

    public static int left(ItemStack s) { return s.getMaxDamage() - 1 - s.getDamageValue(); }

    /** the next slot after the selected one that has a spell in it (or the same one) */
    public static int nextFilled(ItemStack s) {
        List<String> l = spells(s);
        int cur = selected(s);
        for (int k = 1; k <= SLOTS; k++) if (!l.get((cur + k) % SLOTS).isEmpty()) return (cur + k) % SLOTS;
        return cur;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        String slot = spells(s).get(selected(s));
        Spell sp = Spell.ofSlot(slot);
        if (sp == null) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.craftsmithing.glove.empty_slot"), true);
            return InteractionResultHolder.fail(s);
        }
        if (left(s) <= 0) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.craftsmithing.glove.broken").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(s);
        }
        if (!level.isClientSide) {
            if (!Mana.spend(player, sp.mana)) {
                player.displayClientMessage(Component.translatable("message.craftsmithing.glove.no_mana").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                return InteractionResultHolder.fail(s);
            }
            cast(sp, Spell.conceptOfSlot(slot), Spell.rankOfSlot(slot), damage(s, sp), player, (ServerLevel) level);
            if (!player.getAbilities().instabuild) s.setDamageValue(s.getDamageValue() + 1);
        }
        player.getCooldowns().addCooldown(this, castTicks(s));
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    private static void cast(Spell sp, String concept, int rank, float damage, Player p, ServerLevel level) {
        if (!"none".equals(concept)) damage *= com.craftsmithing.spell.Concept.power(rank);
        switch (sp) {
            case BOLT -> {
                SpellBolt b = new SpellBolt(level, p, damage, concept, rank);
                b.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.6f, 0.5f);
                level.addFreshEntity(b);
                level.playSound(null, p.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.6f, 1.6f);
            }
            case BLAST -> SpellBlast.blast(level, p, damage, concept, rank);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack s) { return s.getDamageValue() > 0; }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack s, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return Math.max(0, Math.min(amount, s.getMaxDamage() - 1 - s.getDamageValue()));
    }

    @Override
    public Component getName(ItemStack s) {
        return Component.translatable("item.craftsmithing.psyco_glove.named", Component.translatable("material.craftsmithing." + parts(s).blade()));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        SwordParts p = parts(s);
        if (left(s) <= 0) tip.add(Component.translatable("tooltip.craftsmithing.broken").withStyle(ChatFormatting.RED));
        List<String> l = spells(s);
        int sel = selected(s);
        for (int i = 0; i < SLOTS; i++) {
            Spell sp = Spell.ofSlot(l.get(i));
            Component name = sp == null ? Component.translatable("screen.craftsmithing.empty_slot") : sp.displayName(Spell.conceptOfSlot(l.get(i)));
            tip.add(Component.literal((i == sel ? "▶ " : "   ") + (i + 1) + ". ").append(name).withStyle(i == sel ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        }
        tip.add(Component.translatable("tooltip.craftsmithing.cast_speed", String.format("%.1f", castTicks(s) / 20f)).withStyle(ChatFormatting.BLUE));
        tip.add(Component.translatable("tooltip.craftsmithing.spell_power", (int) damage(s, Spell.BOLT), (int) damage(s, Spell.BLAST)).withStyle(ChatFormatting.BLUE));
        tip.add(Component.translatable("tooltip.craftsmithing.glove_core", p.bladeMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.glove_frame", p.hiltMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.glove_cover", p.gripMat().displayName()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.durability", left(s), s.getMaxDamage() - 1).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.craftsmithing.glove_help").withStyle(ChatFormatting.DARK_GRAY));
    }
}
