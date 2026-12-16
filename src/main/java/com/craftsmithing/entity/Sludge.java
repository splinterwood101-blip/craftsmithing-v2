package com.craftsmithing.entity;

import com.craftsmithing.Craftsmithing;
import com.craftsmithing.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;
import java.util.List;

/**
 * The Sludge: a slime that knows only one thing: "eat?". Neutral to players (bites back with acid when hit).
 * Once it hasn't eaten for 2 minutes it turns hungry and hunts farm animals, swallowing them whole. It goes for items
 * on the ground when hungry, at sunrise (undead leftovers) or when a player throws it something, and you can feed it
 * by right-clicking with any item. Whatever it eats is dissolved in a second or two. Organic, Corrupted Amber faction.
 */
public class Sludge extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> HUNGRY = SynchedEntityData.defineId(Sludge.class, EntityDataSerializers.BOOLEAN);
    /** farm animals it swallows whole */
    public static final TagKey<EntityType<?>> FOOD = TagKey.create(Registries.ENTITY_TYPE, Craftsmithing.id("sludge_food"));
    public static final int HUNGRY_AFTER = 2400, EAT_TICKS = 20, DIGEST_TICKS = 30;
    private int sinceMeal;
    private int digest;
    private ItemStack digesting = ItemStack.EMPTY;
    /** client only: ticks left of the eating animation */
    public int eatAnim;

    public Sludge(EntityType<? extends PathfinderMob> type, Level level) { super(type, level); xpReward = 5; }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(HUNGRY, false); }
    public boolean hungry() { return entityData.get(HUNGRY); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
        goalSelector.addGoal(3, new EatItemsGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Animal.class, 10, true, false,
                a -> hungry() && a.getType().is(FOOD) && !a.isBaby()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) { if (eatAnim > 0) eatAnim--; return; }
        if (++sinceMeal >= HUNGRY_AFTER && !hungry()) entityData.set(HUNGRY, true);
        if (digest > 0 && --digest == 0) {
            if (level() instanceof ServerLevel sl && !digesting.isEmpty())
                sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, digesting), getX(), getY() + 0.5, getZ(), 8, 0.25, 0.2, 0.25, 0.05);
            playSound(SoundEvents.PLAYER_BURP, 0.6f, 0.6f + random.nextFloat() * 0.2f);
            digesting = ItemStack.EMPTY;
        }
    }

    /** a meal: the eating animation, no longer hungry, and the item (if any) dissolves over a second and a half */
    private void ate(ItemStack what) {
        level().broadcastEntityEvent(this, (byte) 4);
        playSound(SoundEvents.GENERIC_EAT, 1, 0.7f);
        sinceMeal = 0;
        entityData.set(HUNGRY, false);
        digesting = what;
        digest = DIGEST_TICKS;
        if (getTarget() instanceof Animal) setTarget(null);
    }

    public boolean digesting() { return digest > 0; }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof Animal a && a.getType().is(FOOD)) { // swallowed whole: nothing left behind
            if (level() instanceof ServerLevel sl)
                sl.sendParticles(ParticleTypes.ITEM_SLIME, a.getX(), a.getY() + a.getBbHeight() / 2, a.getZ(), 12, 0.3, 0.3, 0.3, 0.1);
            a.discard();
            ate(ItemStack.EMPTY);
            return true;
        }
        level().broadcastEntityEvent(this, (byte) 4);
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(ModRegistry.ACID, 30), this);
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) eatAnim = EAT_TICKS;
        else super.handleEntityEvent(id);
    }

    /** right-click with anything: it eats one */
    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand);
        if (held.isEmpty() || digesting()) return super.mobInteract(p, hand);
        if (!level().isClientSide) {
            ate(held.copyWithCount(1));
            held.consume(1, p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** sunrise: undead burn and leave their scraps behind */
    private boolean dawn() {
        long t = level().getDayTime() % 24000;
        return t >= 23000 || t < 1500;
    }

    private boolean wants(ItemEntity i) {
        if (!i.isAlive() || i.getItem().isEmpty()) return false;
        boolean thrown = i.getOwner() instanceof Player && i.getAge() < 600;
        return thrown || hungry() || dawn();
    }

    /** walks to an item on the ground and eats one of it */
    class EatItemsGoal extends Goal {
        private ItemEntity item;
        private int recheck;

        EatItemsGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private ItemEntity find() {
            List<ItemEntity> near = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(8, 3, 8), Sludge.this::wants);
            ItemEntity best = null;
            for (ItemEntity i : near) if (best == null || distanceToSqr(i) < distanceToSqr(best)) best = i;
            return best;
        }

        @Override public boolean canUse() {
            if (digesting() || getTarget() != null || --recheck > 0) return false;
            recheck = 10;
            item = find();
            return item != null;
        }

        @Override public boolean canContinueToUse() { return item != null && item.isAlive() && !digesting() && getTarget() == null; }
        @Override public void start() { getNavigation().moveTo(item, 1.0); }
        @Override public void stop() { item = null; getNavigation().stop(); }

        @Override
        public void tick() {
            getLookControl().setLookAt(item);
            if (distanceToSqr(item) < 2.0) {
                ItemStack s = item.getItem();
                ItemStack one = s.split(1);
                if (s.isEmpty()) item.discard(); else item.setItem(s);
                ate(one);
                item = null;
            } else if (getNavigation().isDone()) getNavigation().moveTo(item, 1.0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SinceMeal", sinceMeal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sinceMeal = tag.getInt("SinceMeal");
        entityData.set(HUNGRY, sinceMeal >= HUNGRY_AFTER);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SLIME_SQUISH; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.SLIME_SQUISH, 0.3f, 0.8f); }

    /** rare, anywhere in the Overworld with ground to sit on; it doesn't mind daylight */
    public static boolean canSpawn(EntityType<Sludge> type, LevelAccessor level, MobSpawnType why, BlockPos pos, RandomSource r) {
        return Mob.checkMobSpawnRules(type, level, why, pos, r);
    }
}
