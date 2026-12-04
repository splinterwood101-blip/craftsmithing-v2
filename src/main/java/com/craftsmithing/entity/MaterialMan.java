package com.craftsmithing.entity;

import com.craftsmithing.part.MinionParts;
import com.craftsmithing.part.PartMaterial;
import com.craftsmithing.part.SummonStats;
import com.craftsmithing.summon.Minions;
import com.craftsmithing.item.SummonStaffItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Material Man: the summoner's first minion. Built from a mind (head), foundation (body) and limbs, each wood or stone,
 * and each part shows its material on him. He follows his owner, fights what the owner fights or what attacks the
 * owner, and sneak + right-click with the staff makes him sit or follow. He doesn't drop anything.
 */
public class MaterialMan extends TamableAnimal {
    private static final EntityDataAccessor<String> MIND = SynchedEntityData.defineId(MaterialMan.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> FOUNDATION = SynchedEntityData.defineId(MaterialMan.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> LIMBS = SynchedEntityData.defineId(MaterialMan.class, EntityDataSerializers.STRING);
    /** Treat Time at the bounding station: 0 not playing, else BoundingStationBlock.Entity's phase */
    private static final EntityDataAccessor<Integer> BOND = SynchedEntityData.defineId(MaterialMan.class, EntityDataSerializers.INT);
    /** client: ticks since the bond phase last changed, for its animation */
    public int bondTicks;
    private int lastBond;
    public int bond() { return entityData.get(BOND); }
    public void setBond(int s) { entityData.set(BOND, s); }
    private int attackTicks = 20, respawnTicks = 600;
    /** client: counts down while the attack animation plays */
    public int attackAnim;

    public MaterialMan(EntityType<? extends MaterialMan> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(MIND, "wood").define(FOUNDATION, "wood").define(LIMBS, "wood").define(BOND, 0);
    }

    /** called once when summoned: who owns him and what he's made of */
    public void setup(ServerPlayer owner, MinionParts parts, float damageBonus) {
        setTame(true, false);
        setOwnerUUID(owner.getUUID());
        entityData.set(MIND, parts.mind()); entityData.set(FOUNDATION, parts.foundation()); entityData.set(LIMBS, parts.limbs());
        SummonStats.Minion st = parts.stats(damageBonus);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(st.health());
        getAttribute(Attributes.ARMOR).setBaseValue(st.armor());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(st.damage());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(st.speed());
        attackTicks = st.attackTicks();
        respawnTicks = st.respawnTicks();
        setHealth(getMaxHealth());
    }

    public PartMaterial mind() { return PartMaterial.byId(entityData.get(MIND)); }
    public PartMaterial foundation() { return PartMaterial.byId(entityData.get(FOUNDATION)); }
    public PartMaterial limbs() { return PartMaterial.byId(entityData.get(LIMBS)); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true) {
            @Override protected int getAttackInterval() { return adjustedTickDelay(attackTicks); }
        });
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 6.0f, 2.0f));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (attackAnim > 0) attackAnim--;
            if (bond() != lastBond) { lastBond = bond(); bondTicks = 0; } else bondTicks++;
            return;
        }
        // summons only stay while their owner is here and still carries a bound staff
        if (tickCount % 20 == 0) {
            LivingEntity owner = getOwner();
            if (!(owner instanceof Player p) || p.level() != level() || !Minions.hasBoundStaff(p)) discard();
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) level().broadcastEntityEvent(this, (byte) 4);
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) attackAnim = 20; else super.handleEntityEvent(id);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.getEntity() != null && src.getEntity() == getOwner()) return false; // no hitting your own minion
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
        if (isOwnedBy(player) && player.isShiftKeyDown() && held.getItem() instanceof SummonStaffItem) {
            if (!level().isClientSide) {
                setOrderedToSit(!isOrderedToSit());
                setInSittingPose(isOrderedToSit());
                getNavigation().stop();
                setTarget(null);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        isOrderedToSit() ? "message.craftsmithing.minion.sit" : "message.craftsmithing.minion.follow"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void die(DamageSource src) {
        if (!level().isClientSide && getOwner() instanceof ServerPlayer p) Minions.addCooldown(p, respawnTicks);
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
        t.putString("Mind", entityData.get(MIND)); t.putString("Foundation", entityData.get(FOUNDATION)); t.putString("Limbs", entityData.get(LIMBS));
        t.putInt("AttackTicks", attackTicks); t.putInt("RespawnTicks", respawnTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(MIND, t.getString("Mind")); entityData.set(FOUNDATION, t.getString("Foundation")); entityData.set(LIMBS, t.getString("Limbs"));
        attackTicks = Math.max(5, t.getInt("AttackTicks")); respawnTicks = t.getInt("RespawnTicks");
    }
}
