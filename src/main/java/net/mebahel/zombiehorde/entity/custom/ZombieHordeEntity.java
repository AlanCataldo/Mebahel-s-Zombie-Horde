package net.mebahel.zombiehorde.entity.custom;

import net.mebahel.zombiehorde.config.ZombieHordeModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public class ZombieHordeEntity extends Zombie {
    public ZombieHordeEntity(EntityType<? extends ZombieHordeEntity> entityType, Level world) {
        super(entityType, world);
        this.setPersistenceRequired();
    }

    public void setGlassBreakingProgress(BlockPos pos, int progress) {
        if (this.level() instanceof ServerLevel) {
            ((ServerLevel) this.level()).getServer().getPlayerList().broadcastAll(
                    new ClientboundBlockDestructionPacket(this.getId(), pos, progress)
            );
        }
    }
    @Nullable
    private BlockPos patrolTarget;
    private boolean patrolLeader;
    private boolean patrolling;
    private boolean wasInitiallyInPatrol = false;
    public static final EntityDataAccessor<String> PATROL_UUID = SynchedEntityData.defineId(ZombieHordeEntity.class,
            EntityDataSerializers.STRING);

    public void setPatrolTarget(BlockPos targetPos) {
        this.patrolTarget = targetPos;
        this.patrolling = true;
    }

    public @Nullable BlockPos getPatrolTarget() {
        return this.patrolTarget;
    }

    public void setPatrolLeader(boolean patrolLeader) {
        this.patrolLeader = patrolLeader;
        this.patrolling = true;
    }

    public boolean isPatrolLeader() {
        return this.patrolLeader;
    }

    public boolean isPatrolling() {
        return this.patrolling && this.getTarget() == null;
    }

    public boolean wasInitiallyInPatrol() {
        return this.wasInitiallyInPatrol;
    }

    public void setWasInitiallyInPatrol(boolean wasInPatrol) {
        this.wasInitiallyInPatrol = wasInPatrol;
    }

    public boolean isAnyMemberAttacking() {
        List<ZombieHordeEntity> patrolMembers = this.level().getEntitiesOfClass(ZombieHordeEntity.class, this.getBoundingBox().inflate(16.0), e -> e.is(this));
        for (ZombieHordeEntity member : patrolMembers) {
            if (member.getTarget() != null) {
                return true;
            }
        }
        return false;
    }

    public void setPatrolling(boolean b) {
        this.patrolling = b;
    }

    public void checkAndResumePatrolling() {
        if (!this.isAnyMemberAttacking()) {
            this.setPatrolling(true);
        }
    }

    public String getPatrolId() {
        return this.entityData.get(PATROL_UUID);
    }

    public void setPatrolId(String patrolId) {
        this.entityData.set(PATROL_UUID, patrolId);
    }

    public boolean isPartOfSamePatrol(ZombieHordeEntity other) {
        return Objects.equals(this.entityData.get(PATROL_UUID), other.getPatrolId());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PATROL_UUID, "");
    }

    @Override
    protected boolean isSunBurnTick() {
        if (ZombieHordeModConfig.spawnInDaylight) {
            return false;
        }
        return super.isSunBurnTick();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BreakDoorGoal(this, zombie -> true));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.addBehaviourGoals();
    }
    @Override
    protected void addBehaviourGoals() {

        this.goalSelector.addGoal(6, new MoveThroughVillageGoal(this, 1.0, true, 4, this::canBreakDoors));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));

        this.targetSelector.addGoal(1, (new HurtByTargetGoal(this, new Class[0])).setAlertOthers(new Class[]{ZombifiedPiglin.class}));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, AbstractVillager.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, IronGolem.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal(this, Turtle.class, 10, true, false, Turtle.BABY_ON_LAND_SELECTOR));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putString("PatrolUUID", this.getPatrolId().toString());
        nbt.putBoolean("PatrolLeader", this.isPatrolLeader());
        nbt.putBoolean("Patrolling", this.isPatrolling());
        nbt.putBoolean("WasPatrolling", this.wasInitiallyInPatrol());

        if (this.getPatrolTarget() != null) {
            nbt.put("PatrolTarget", NbtUtils.writeBlockPos(this.getPatrolTarget()));
        }
    }
    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        this.entityData.set(PATROL_UUID, nbt.getString("PatrolUUID"));
        this.setPatrolLeader(nbt.getBoolean("PatrolLeader"));
        this.setPatrolling(nbt.getBoolean("Patrolling"));
        this.setWasInitiallyInPatrol(nbt.getBoolean("WasPatrolling"));

        NbtUtils.readBlockPos(nbt, "PatrolTarget").ifPresent(this::setPatrolTarget);
    }

    @Override
    public boolean canBreakDoors() {
        return true;
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.FOLLOW_RANGE, 35.0)
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23F)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
    }
}