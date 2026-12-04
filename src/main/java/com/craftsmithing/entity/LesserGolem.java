package com.craftsmithing.entity;

import com.craftsmithing.ModRegistry;
import com.craftsmithing.item.PartItem;
import com.craftsmithing.item.RepairHammerItem;
import com.craftsmithing.part.GolemStats;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.PartType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The builder's lesser golem. Its body is built in the golem workshop from one block per part (lower body, torso,
 * arms, legs) and it waits there powered down until someone puts a Small Golem Core in it. The one who powers it up
 * owns it. Each player has one party golem that follows them; the rest guard the spot they were left at.
 * Death is for good: it drops only its core.
 */
public class LesserGolem extends TamableAnimal {
    private static final EntityDataAccessor<String> LOWER = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> TORSO = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> ARMS = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> LEGS = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.STRING);
    /** "" while it has no core (powered down) */
    private static final EntityDataAccessor<String> CORE = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> GUARDING = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.BOOLEAN);
    /** how far a guard goes from its spot to fight, and how far it looks for monsters */
    private static final double GUARD_RANGE = 16;
    /** attack animation lengths in ticks: attacking, attacking_2, attack_3 */
    public static final int[] ATTACK_TICKS = {15, 10, 20};
    /** Treat Time at the bounding station: 0 not playing, else BoundingStationBlock.Entity's phase */
    private static final EntityDataAccessor<Integer> BOND = SynchedEntityData.defineId(LesserGolem.class, EntityDataSerializers.INT);
    /** client: ticks since the bond phase last changed, for its animation */
    public int bondTicks;
    private int lastBond;
    public int bond() { return entityData.get(BOND); }
    public void setBond(int s) { entityData.set(BOND, s); }
    /** XP its core has earned at the bounding station; it goes with the core when it drops */
    private int coreXp;
    public int addCoreXp(int n) { coreXp += n; return coreXp; }
    private int attackTicks = 20;
    @Nullable private BlockPos home;
    /** client: which attack animation is playing and how many ticks are left */
    public int attackAnim, attackKind;

    public LesserGolem(EntityType<? extends LesserGolem> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ARMOR, 3).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOWER, "wood").define(TORSO, "wood").define(ARMS, "wood").define(LEGS, "wood").define(CORE, "").define(GUARDING, false).define(BOND, 0);
    }

    /** a fresh body from the workshop: powered down until it gets a core */
    public void setBody(PartMaterial lower, PartMaterial torso, PartMaterial arms, PartMaterial legs) {
        entityData.set(LOWER, lower.id); entityData.set(TORSO, torso.id); entityData.set(ARMS, arms.id); entityData.set(LEGS, legs.id);
        setPersistenceRequired();
        applyStats();
        setHealth(getMaxHealth());
    }

    public PartMaterial lower() { return PartMaterial.byId(entityData.get(LOWER)); }
    public PartMaterial torso() { return PartMaterial.byId(entityData.get(TORSO)); }
    public PartMaterial arms() { return PartMaterial.byId(entityData.get(ARMS)); }
    public PartMaterial legs() { return PartMaterial.byId(entityData.get(LEGS)); }
    @Nullable public PartMaterial core() { String c = entityData.get(CORE); return c.isEmpty() ? null : PartMaterial.byId(c); }
    public boolean powered() { return !entityData.get(CORE).isEmpty(); }
    public boolean guarding() { return entityData.get(GUARDING); }
    public boolean following() { return powered() && !guarding(); }

    public GolemStats stats() { return GolemStats.of(lower(), torso(), arms(), legs(), core()); }

    private void applyStats() {
        GolemStats st = stats();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(st.health());
        getAttribute(Attributes.ARMOR).setBaseValue(st.armor());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(st.damage());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(st.speed());
        attackTicks = st.attackTicks();
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }

    /** the player's golem that follows them around, if it's loaded */
    @Nullable
    public static LesserGolem partyGolem(Player p) {
        List<LesserGolem> list = p.level().getEntitiesOfClass(LesserGolem.class, p.getBoundingBox().inflate(256), g -> g.isOwnedBy(p) && g.following() && g.isAlive());
        return list.isEmpty() ? null : list.get(0);
    }

    /** the repair hammer's sneak + right-click: comes to the owner (and stands back up) */
    public void callTo(Player p) {
        setOrderedToSit(false); setInSittingPose(false);
        getNavigation().stop();
        setTarget(null);
        moveTo(p.getX() + p.getLookAngle().x * -1.5, p.getY(), p.getZ() + p.getLookAngle().z * -1.5, getYRot(), getXRot());
        level().playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.5f, 1.2f);
    }

    private void setGuarding(boolean guard) {
        entityData.set(GUARDING, guard);
        home = guard ? blockPosition() : null;
        getNavigation().stop();
        setTarget(null);
    }

    // ---------- AI: nothing runs while it's powered down ----------
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, when(new FloatGoal(this), this::powered));
        goalSelector.addGoal(2, when(new SitWhenOrderedToGoal(this), this::powered));
        goalSelector.addGoal(3, when(new MeleeAttackGoal(this, 1.2, true) {
            @Override protected int getAttackInterval() { return adjustedTickDelay(attackTicks); }
        }, this::powered));
        goalSelector.addGoal(4, when(new FollowOwnerGoal(this, 1.1, 6.0f, 2.0f), this::following));
        goalSelector.addGoal(4, when(new ReturnHomeGoal(), () -> powered() && guarding()));
        goalSelector.addGoal(5, when(new LookAtPlayerGoal(this, Player.class, 8.0f), this::powered));
        goalSelector.addGoal(6, when(new RandomLookAroundGoal(this), this::powered));
        targetSelector.addGoal(1, when(new OwnerHurtByTargetGoal(this), this::powered));
        targetSelector.addGoal(2, when(new OwnerHurtTargetGoal(this), this::powered));
        targetSelector.addGoal(3, when(new HurtByTargetGoal(this), this::powered));
        targetSelector.addGoal(4, when(new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> e instanceof Enemy && home != null && e.distanceToSqr(home.getCenter()) < GUARD_RANGE * GUARD_RANGE), () -> powered() && guarding() && !isOrderedToSit()));
    }

    private static Goal when(Goal g, BooleanSupplier ok) { return new When(g, ok); }

    /** runs a goal only while a condition holds */
    private static final class When extends Goal {
        private final Goal goal;
        private final BooleanSupplier ok;
        When(Goal goal, BooleanSupplier ok) { this.goal = goal; this.ok = ok; setFlags(goal.getFlags()); }
        @Override public boolean canUse() { return ok.getAsBoolean() && goal.canUse(); }
        @Override public boolean canContinueToUse() { return ok.getAsBoolean() && goal.canContinueToUse(); }
        @Override public boolean isInterruptable() { return goal.isInterruptable(); }
        @Override public void start() { goal.start(); }
        @Override public void stop() { goal.stop(); }
        @Override public boolean requiresUpdateEveryTick() { return goal.requiresUpdateEveryTick(); }
        @Override public void tick() { goal.tick(); }
    }

    /** a guard walks back to its spot when it has nothing to fight */
    private final class ReturnHomeGoal extends Goal {
        ReturnHomeGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return home != null && getTarget() == null && !isOrderedToSit() && distanceToSqr(home.getCenter()) > 9; }
        @Override public boolean canContinueToUse() { return canUse() && !getNavigation().isDone(); }
        @Override public void start() { getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0); }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (attackAnim > 0) attackAnim--;
            if (bond() != lastBond) { lastBond = bond(); bondTicks = 0; } else bondTicks++;
            return;
        }
        // a guard won't chase too far from its spot
        if (home != null && getTarget() != null && getTarget().distanceToSqr(home.getCenter()) > (GUARD_RANGE + 4) * (GUARD_RANGE + 4)) setTarget(null);
    }

    @Override
    public boolean isImmobile() { return !powered() || super.isImmobile(); }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) level().broadcastEntityEvent(this, (byte) (40 + random.nextInt(3)));
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id >= 40 && id <= 42) { attackKind = id - 40; attackAnim = ATTACK_TICKS[attackKind]; }
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!powered() && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false; // an empty body on the workshop can't be hurt
        if (src.getEntity() != null && src.getEntity() == getOwner()) return false; // no hitting your own golem
        return super.hurt(src, amount);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target == owner) return false;
        if (target instanceof TamableAnimal t && t.getOwner() == owner) return false;
        return !(target instanceof Player p && owner instanceof Player o && !o.canHarmPlayer(p));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean client = level().isClientSide;
        // put a core in: it powers up and belongs to whoever did it
        if (!powered() && held.is(ModRegistry.SMALL_GOLEM_CORE.get())) {
            if (!client) {
                entityData.set(CORE, PartItem.material(held).id);
                coreXp = held.getOrDefault(ModRegistry.TRAINING_XP.get(), 0);
                setTame(true, false);
                setOwnerUUID(player.getUUID());
                applyStats();
                setHealth(getMaxHealth());
                boolean party = partyGolem(player) == null || partyGolem(player) == this;
                setGuarding(!party);
                held.consume(1, player);
                level().playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.6f, 1.5f);
                player.displayClientMessage(Component.translatable(party ? "message.craftsmithing.golem.activated" : "message.craftsmithing.golem.activated_guard"), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (!powered()) {
            if (player.isShiftKeyDown() && held.isEmpty()) { // take an unpowered body apart again
                if (!client) dismantle();
                return InteractionResult.sidedSuccess(client);
            }
            if (!client) player.displayClientMessage(Component.translatable("message.craftsmithing.golem.needs_core"), true);
            return InteractionResult.sidedSuccess(client);
        }
        if (!isOwnedBy(player)) return InteractionResult.PASS;
        if (held.getItem() instanceof RepairHammerItem) {
            if (player.isShiftKeyDown()) {
                if (!client) {
                    if (guarding()) {
                        LesserGolem old = partyGolem(player);
                        if (old != null && old != this) old.setGuarding(true);
                        setGuarding(false);
                    } else setGuarding(true);
                    player.displayClientMessage(Component.translatable(guarding() ? "message.craftsmithing.golem.guarding" : "message.craftsmithing.golem.following"), true);
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (!client) RepairHammerItem.mend(held, player, this);
            return InteractionResult.sidedSuccess(client);
        }
        if (player.isShiftKeyDown() && held.isEmpty()) { // rest (sit) or stand back up
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                setInSittingPose(isOrderedToSit());
                getNavigation().stop();
                setTarget(null);
                player.displayClientMessage(Component.translatable(isOrderedToSit() ? "message.craftsmithing.golem.resting" : "message.craftsmithing.golem.standing"), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return InteractionResult.PASS;
    }

    /** gives back a plank or cobblestone for each part of an unpowered body */
    private void dismantle() {
        for (PartMaterial m : new PartMaterial[]{lower(), torso(), arms(), legs()})
            spawnAtLocation(new ItemStack(m.forgeMetal() != null ? m.forgeMetal().block() : m == PartMaterial.STONE ? Items.COBBLESTONE : Items.OAK_PLANKS));
        level().playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 1f, 0.8f);
        discard();
    }

    @Override
    public void die(DamageSource src) {
        if (!level().isClientSide && core() != null) {
            ItemStack c = PartType.SMALL_GOLEM_CORE.make(core());
            if (coreXp > 0) c.set(ModRegistry.TRAINING_XP.get(), coreXp);
            spawnAtLocation(c);
        }
        skipDropExperience();
        super.die(src);
    }

    @Override
    public boolean isFood(ItemStack s) { return false; }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putString("Lower", entityData.get(LOWER)); t.putString("Torso", entityData.get(TORSO)); t.putString("Arms", entityData.get(ARMS));
        t.putString("Legs", entityData.get(LEGS)); t.putString("Core", entityData.get(CORE)); t.putBoolean("Guarding", guarding()); t.putInt("CoreXp", coreXp);
        if (home != null) t.put("Home", NbtUtils.writeBlockPos(home));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(LOWER, t.getString("Lower")); entityData.set(TORSO, t.getString("Torso")); entityData.set(ARMS, t.getString("Arms"));
        entityData.set(LEGS, t.getString("Legs")); entityData.set(CORE, t.getString("Core")); entityData.set(GUARDING, t.getBoolean("Guarding")); coreXp = t.getInt("CoreXp");
        home = NbtUtils.readBlockPos(t, "Home").orElse(null);
        attackTicks = GolemStats.of(lower(), torso(), arms(), legs(), core()).attackTicks();
    }
}
