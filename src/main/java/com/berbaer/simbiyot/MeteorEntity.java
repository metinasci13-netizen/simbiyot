package com.berbaer.simbiyot;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

public class MeteorEntity extends Entity {
    public static final int FALL_TICKS = 60;
    private static final EntityDataAccessor<Boolean> LANDED =
            SynchedEntityData.defineId(MeteorEntity.class, EntityDataSerializers.BOOLEAN);
    private UUID owner;

    public MeteorEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public void setOwner(UUID owner) { this.owner = owner; }
    public boolean isLanded() { return entityData.get(LANDED); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || isLanded()) return;

        double left = Math.max(0, 1.0 - (double) tickCount / FALL_TICKS);
        double x = getX() + 20 * left, y = getY() + 40 * left, z = getZ() + 20 * left;
        for (ServerPlayer player : server.players()) {
            server.sendParticles(player, ParticleTypes.SOUL_FIRE_FLAME, true, x, y, z, 25, 0.5, 0.5, 0.5, 0.03);
            server.sendParticles(player, ParticleTypes.LARGE_SMOKE, true, x, y, z, 10, 0.6, 0.6, 0.6, 0.01);
        }
        if (tickCount >= FALL_TICKS) {
            entityData.set(LANDED, true);
            SimbiyotMod.impact(server, this, owner);
        }
    }

    @Override
    protected void defineSynchedData() { entityData.define(LANDED, false); }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(LANDED, tag.getBoolean("landed"));
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("landed", isLanded());
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
