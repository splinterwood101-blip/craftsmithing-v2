package com.craftsmithing.entity;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.ModRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * The Terra Tortoise: a displaced little drake in a shell. Peaceful. When hurt, or when a monster comes close, it hides
 * in its shell (scared face, can't move, takes 80% less damage) and comes out once it's been calm for 5 seconds.
 * Eats fruit only (holding fruit makes it follow you; feeding heals it and grows babies). Brush it and it's happy, and
 * every 5 minutes a brushing gives a Shell Piece; it also sheds one on its own every 10-15 minutes. Killing it gives
 * nothing. Can't swim: it sinks and walks along the bottom and never drowns, but floats up while hiding in its shell.
 * No breeding yet (that waits for its egg). Organic, Dragons faction.
 */
public class TerraTortoise extends Animal {
    private static final EntityDataAccessor<Boolean> HIDING = SynchedEntityData.defineId(TerraTortoise.class, EntityDataSerializers.BOOLEAN);
    public static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, Craftsmithing.id("terra_tortoise_food"));
    public static final int CALM_TICKS = 100, BRUSH_COOLDOWN = 6000, HAPPY_TICKS = 40, EAT_TICKS = 40, SHAKE_TICKS = 40;
    private int calm, brushCooldown, shedIn = 12000;
    /** client only */
    public int happyAnim, eatAnim, shakeAnim, hiddenFor;

    public TerraTortoise(EntityType<? extends Animal> type, Level level) {
        super(type, level);
        shedIn = 12000 + random.nextInt(6000);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 8).add(Attributes.MOVEMENT_SPEED, 0.12);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(HIDING, false); }
    public boolean hiding() { return entityData.get(HIDING); }

    private void hide() {
        calm = CALM_TICKS;
        if (!hiding()) { entityData.set(HIDING, true); getNavigation().stop(); playSound(SoundEvents.TURTLE_SHAMBLE, 1, 0.7f); }
    }

    @Override
    protected void registerGoals() {
        // no FloatGoal: it can't swim, so it sinks and walks along the bottom
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, s -> s.is(FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public boolean isImmobile() { return super.isImmobile() || hiding(); }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isPushedByFluid() { return !hiding(); }
    @Override public boolean isFood(ItemStack s) { return s.is(FOOD); }
    @Override public boolean canFallInLove() { return false; } // no breeding until it has an egg

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (isInvulnerableTo(src)) return false;
        if (hiding()) amount *= 0.2f; // the shell takes most of it
        boolean hurt = super.hurt(src, amount);
        if (hurt && !level().isClientSide) hide();
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (happyAnim > 0) happyAnim--;
            if (eatAnim > 0) eatAnim--;
            if (shakeAnim > 0) shakeAnim--;
            hiddenFor = hiding() ? hiddenFor + 1 : 0;
            return;
        }
        if (brushCooldown > 0) brushCooldown--;
        // a monster close by: into the shell
        if (tickCount % 10 == 0 && !level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(4),
                m -> m instanceof Enemy && m.isAlive()).isEmpty()) hide();
        if (hiding()) {
            getNavigation().stop();
            if (isInWater()) setDeltaMovement(getDeltaMovement().multiply(0.6, 1, 0.6).add(0, 0.04, 0)); // the shell floats
            if (--calm <= 0) entityData.set(HIDING, false);
        } else if (isInWater()) {
            setDeltaMovement(getDeltaMovement().add(0, -0.02, 0)); // sinks
        }
        if (!isBaby() && --shedIn <= 0) {
            shedIn = 12000 + random.nextInt(6000);
            level().broadcastEntityEvent(this, (byte) 62);
            dropShell();
        }
    }

    private void dropShell() {
        spawnAtLocation(new ItemStack(ModRegistry.TERRA_TORTOISE_SHELL_PIECE.get()), 0.5f);
        playSound(SoundEvents.TURTLE_SHAMBLE_BABY, 1, 0.8f);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 61) happyAnim = HAPPY_TICKS;
        else if (id == 62) shakeAnim = SHAKE_TICKS;
        else if (id == 63) eatAnim = EAT_TICKS;
        else super.handleEntityEvent(id);
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (held.is(Items.BRUSH) && !hiding()) {
            if (!level().isClientSide) {
                level().broadcastEntityEvent(this, (byte) 61);
                level().playSound(null, this, SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1, 1);
                if (brushCooldown <= 0 && !isBaby()) { dropShell(); brushCooldown = BRUSH_COOLDOWN; }
                held.hurtAndBreak(1, p, getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isFood(held) && !isBaby() && !hiding()) {
            if (!level().isClientSide) {
                usePlayerItem(p, hand, held);
                level().broadcastEntityEvent(this, (byte) 63);
                playSound(SoundEvents.GENERIC_EAT, 1, 1.1f);
                heal(4);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isFood(held) && isBaby() && !level().isClientSide) level().broadcastEntityEvent(this, (byte) 63);
        return super.mobInteract(p, hand); // babies: fruit makes them grow
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return ModRegistry.TERRA_TORTOISE.get().create(level); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BrushCooldown", brushCooldown);
        tag.putInt("ShedIn", shedIn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        brushCooldown = tag.getInt("BrushCooldown");
        if (tag.contains("ShedIn")) shedIn = tag.getInt("ShedIn");
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
}
