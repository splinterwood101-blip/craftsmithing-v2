package com.craftsmithing.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** An invisible seat the player sits on at the bounding station during Treat Time. Gone once nobody's on it. */
public class BondSeat extends Entity {
    public BondSeat(EntityType<? extends BondSeat> type, Level level) { super(type, level); noPhysics = true; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 5 && getPassengers().isEmpty()) discard();
    }
}
