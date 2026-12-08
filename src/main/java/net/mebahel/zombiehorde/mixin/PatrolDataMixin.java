package net.mebahel.zombiehorde.mixin;

import net.mebahel.zombiehorde.util.IPatrolData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class PatrolDataMixin extends EntityMixin implements IPatrolData {
    // Déclaration des TrackedData pour les propriétés de patrouille
    private static final EntityDataAccessor<Boolean> ZOMBIEHORDE_PATROL_LEADER = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> ZOMBIEHORDE_PATROL_TARGET = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Boolean> ZOMBIEHORDE_PATROLLING = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> ZOMBIEHORDE_PATROL_ID = SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.STRING);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void initPatrolData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        // Ajoute les données de patrouille au DataTracker Builder
        builder.define(ZOMBIEHORDE_PATROL_LEADER, false);
        builder.define(ZOMBIEHORDE_PATROL_TARGET, BlockPos.ZERO);
        builder.define(ZOMBIEHORDE_PATROLLING, false);
        builder.define(ZOMBIEHORDE_PATROL_ID, ""); // Initialise avec un ID de patrouille vide
    }

    // Implémente les méthodes de IPatrolData
    @Override
    public void setHordeEntityPatrolLeader(boolean isLeader) {
        this.entityData.set(ZOMBIEHORDE_PATROL_LEADER, isLeader);
    }

    @Override
    public boolean isHordeEntityPatrolLeader() {
        return this.entityData.get(ZOMBIEHORDE_PATROL_LEADER);
    }

    @Override
    public void setHordeEntityPatrolTarget(BlockPos target) {
        this.entityData.set(ZOMBIEHORDE_PATROL_TARGET, target);
    }

    @Override
    public BlockPos getHordeEntityPatrolTarget() {
        return this.entityData.get(ZOMBIEHORDE_PATROL_TARGET);
    }

    @Override
    public void setHordeEntityPatrolling(boolean patrolling) {
        this.entityData.set(ZOMBIEHORDE_PATROLLING, patrolling);
    }

    @Override
    public boolean isHordeEntityPatrolling() {
        return this.entityData.get(ZOMBIEHORDE_PATROLLING);
    }

    @Override
    public void setHordeEntityPatrolId(String patrolId) {
        this.entityData.set(ZOMBIEHORDE_PATROL_ID, patrolId);
    }

    @Override
    public String getHordeEntityPatrolId() {
        return this.entityData.get(ZOMBIEHORDE_PATROL_ID);
    }

    @Override
    public boolean isHordeEntityPartOfSamePatrol(IPatrolData other) {
        return this.getHordeEntityPatrolId().equals(other.getHordeEntityPatrolId());
    }
}
