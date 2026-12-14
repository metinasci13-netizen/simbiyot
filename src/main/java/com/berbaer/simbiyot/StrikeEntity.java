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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Tek bir dokunac saldirisi. 0: kamci, 1: cift supurme, 2: balyoz. */
public class StrikeEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(StrikeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVE =
            SynchedEntityData.defineId(StrikeEntity.class, EntityDataSerializers.INT);

    public StrikeEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public void setup(int owner, int move) {
        entityData.set(OWNER, owner);
        entityData.set(MOVE, move);
    }

    public int getOwnerId() { return entityData.get(OWNER); }
    public int getMove() { return entityData.get(MOVE); }
    public static int duration(int move) { return move == 0 ? 10 : move == 1 ? 11 : 14; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (!(level().getEntity(getOwnerId()) instanceof ServerPlayer owner) || !owner.isAlive()
                || tickCount >= duration(getMove())) {
            discard();
            return;
        }
        setPos(owner.getX(), owner.getY(), owner.getZ());
        if (tickCount == (getMove() == 2 ? 6 : 4)) hit(owner);
    }

    private void hit(ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        int move = getMove();
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        Vec3 slam = owner.position().add(flat.scale(3.2));

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye).inflate(7))) {
            if (target == owner || !target.isAlive() || !owner.hasLineOfSight(target)) continue;
            if (target instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) continue;

            Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(look);
            boolean struck;
            if (move == 0) {
                struck = along > 0 && along < 5.5 && to.subtract(look.scale(along)).length() < 0.6 + target.getBbWidth();
            } else if (move == 1) {
                struck = to.length() < 4.5 && to.normalize().dot(look) > 0.3;
            } else {
                struck = target.position().distanceTo(slam) < 2.5 + target.getBbWidth() / 2;
            }
            if (!struck) continue;

            target.invulnerableTime = 0;
            if (target.hurt(owner.damageSources().playerAttack(owner), move == 0 ? 7 : move == 1 ? 6 : 12)) {
                target.knockback(move == 2 ? 1.2 : 0.5, -flat.x, -flat.z);
                if (move == 2) target.setDeltaMovement(target.getDeltaMovement().add(0, 0.35, 0));
                target.hurtMarked = true;
                level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY(0.6), target.getZ(),
                        8, 0.2, 0.2, 0.2, 0.05);
            }
        }
        if (move == 2) {
            level.sendParticles(ParticleTypes.EXPLOSION, slam.x, slam.y + 0.2, slam.z, 3, 0.6, 0.1, 0.6, 0);
            level.playSound(null, slam.x, slam.y, slam.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.5F);
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, -1);
        entityData.define(MOVE, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
