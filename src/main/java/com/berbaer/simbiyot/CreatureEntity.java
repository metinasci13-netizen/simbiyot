package com.berbaer.simbiyot;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Sahibi yoksa kraterde bekler; sahibi varsa onun etrafina sarilir. */
public class CreatureEntity extends Entity {
    public static final int BIND_TICKS = 160;
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(CreatureEntity.class, EntityDataSerializers.INT);

    public CreatureEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public void setOwnerId(int id) { entityData.set(OWNER, id); }
    public int getOwnerId() { return entityData.get(OWNER); }
    public boolean isBinding() { return getOwnerId() >= 0; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isBinding()) return;
        Entity owner = level().getEntity(getOwnerId());
        if (owner == null || !owner.isAlive() || tickCount >= BIND_TICKS) {
            discard();
        } else {
            setPos(owner.getX(), owner.getY(), owner.getZ());
        }
    }

    @Override
    protected void defineSynchedData() { entityData.define(OWNER, -1); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public boolean shouldBeSaved() { return !isBinding(); }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
