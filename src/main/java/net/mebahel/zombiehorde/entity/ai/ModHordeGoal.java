package net.mebahel.zombiehorde.entity.ai;

import net.mebahel.zombiehorde.util.IPatrolData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

public class ModHordeGoal extends Goal {
    private final Mob entity;
    private final double baseSpeed;
    private final double leaderSpeed;
    private final double followSpeed;
    private Mob assignedLeader;

    public ModHordeGoal(Mob entity, double leaderSpeed, double followSpeed) {
        if (!(entity instanceof IPatrolData)) {
            throw new IllegalArgumentException("Entity must implement IPatrolData");
        }
        this.entity = entity;
        this.baseSpeed = Objects.requireNonNull(this.entity.getAttribute(Attributes.MOVEMENT_SPEED)).getBaseValue();
        this.leaderSpeed = leaderSpeed;
        this.followSpeed = followSpeed;
        this.setFlags(EnumSet.of(Flag.MOVE));
        this.assignedLeader = null;
    }

    @Override
    public void start() {
        super.start();
        Objects.requireNonNull(this.entity.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(0.27D);
    }

    @Override
    public void stop() {
        super.stop();
        Objects.requireNonNull(this.entity.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(this.baseSpeed);
    }

    @Override
    public boolean canUse() {
        IPatrolData patrolData = (IPatrolData) entity;

        // Check if the entity is patrolling
        if (!patrolData.isHordeEntityPatrolling()) {
            return false;
        }

        // If this entity or any horde member has a target, we want to start
        if (entity.getTarget() != null && entity.getTarget().isAlive()) {
            shareTargetWithHorde(entity.getTarget());
            return false; // No need to start this goal if we already have a target
        }
        // If the assigned leader is invalid, try to find a new one
        if (this.assignedLeader == null || !this.assignedLeader.isAlive()) {
            this.assignedLeader = findNewLeader();
        }
        return this.assignedLeader != null && this.assignedLeader.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.entity.getTarget();
        if (target != null && target.isAlive()) {
            shareTargetWithHorde(target);
            this.stop();
            return false; // No need to start this goal if we already have a target
        }
        return true;
    }

    @Override
    public void tick() {
        boolean hasNearbyPlayer = this.entity.level().players().stream()
                .anyMatch(player -> player.distanceToSqr(this.entity.getX(), this.entity.getY(), this.entity.getZ()) <= 60000);

        // If no players are nearby, discard the entity
        if (!hasNearbyPlayer && this.entity.tickCount > 20) {
            entity.discard();
            return; // Stop further execution of tick if entity is discarded
        }
        IPatrolData patrolData = (IPatrolData) entity;
        PathNavigation navigation = this.entity.getNavigation();

        if (navigation.isDone()) {
            // Ensure the leader is valid
            if (this.assignedLeader == null || !this.assignedLeader.isAlive()) {
                this.assignedLeader = findNewLeader();
            }

            // If a target is acquired, share it with the horde
            LivingEntity currentTarget = this.assignedLeader != null ? this.assignedLeader.getTarget() : null;
            if (currentTarget != null && currentTarget.isAlive()) {
                shareTargetWithHorde(currentTarget);
                return; // No need to continue patrolling if we have a target
            }

            // Set patrol target and navigate if there's no target
            BlockPos targetPos = this.assignedLeader != null ? ((IPatrolData) assignedLeader).getHordeEntityPatrolTarget() : null;
            if (!patrolData.isHordeEntityPatrolLeader() && targetPos != null && !targetPos.equals(patrolData.getHordeEntityPatrolTarget())) {
                patrolData.setHordeEntityPatrolTarget(targetPos);
            }

            if (targetPos != null) {
                Path path = navigation.createPath(targetPos, 0);
                if (path != null) {
                    navigation.moveTo(path, patrolData.isHordeEntityPatrolLeader() ? leaderSpeed : followSpeed);
                } else if (patrolData.isHordeEntityPatrolLeader()) {
                    BlockPos newTarget = setRandomPatrolTarget((ServerLevel) entity.level(), entity.blockPosition());
                    patrolData.setHordeEntityPatrolTarget(newTarget);
                }
            } else {
                this.wander();
            }
        }
    }

    public static BlockPos setRandomPatrolTarget(ServerLevel world, BlockPos pos) {
        RandomSource random = world.random;
        int x = 150 + random.nextInt(150);
        int z = 150 + random.nextInt(150);

        if (random.nextBoolean()) x = -x;
        if (random.nextBoolean()) z = -z;

        BlockPos roughTargetPos = new BlockPos(pos.getX() + x, world.getHeight(), pos.getZ() + z);
        return findTopSolidBlock(world, roughTargetPos);
    }

    private static BlockPos findTopSolidBlock(ServerLevel world, BlockPos pos) {
        return world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private Mob findNewLeader() {
        List<Mob> patrolMembers = entity.level().getEntitiesOfClass(
                Mob.class, entity.getBoundingBox().inflate(64.0),
                e -> e instanceof IPatrolData && ((IPatrolData) e).isHordeEntityPatrolling() && ((IPatrolData) e).isHordeEntityPartOfSamePatrol((IPatrolData) entity)
        );

        for (Mob member : patrolMembers) {
            if (member.isAlive() && ((IPatrolData) member).isHordeEntityPatrolLeader()) {
                return member;
            }
        }

        for (Mob member : patrolMembers) {
            if (member.isAlive() && !((IPatrolData) member).isHordeEntityPatrolLeader()) {
                ((IPatrolData) member).setHordeEntityPatrolLeader(true);
                return member;
            }
        }

        return null;
    }

    private void shareTargetWithHorde(LivingEntity target) {
        List<Mob> patrolMembers = entity.level().getEntitiesOfClass(
                Mob.class, entity.getBoundingBox().inflate(64.0),
                e -> e instanceof IPatrolData && ((IPatrolData) e).isHordeEntityPatrolling() && ((IPatrolData) e).isHordeEntityPartOfSamePatrol((IPatrolData) entity)
        );

        for (Mob member : patrolMembers) {
            if (member.getTarget() == null) {
                member.setTarget(target); // Share the target
            } else if (!member.getTarget().isAlive()) {
                member.setTarget(target);
            }
        }
    }

    private void wander() {
        RandomSource random = this.entity.getRandom();
        BlockPos blockPos = this.entity.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                this.entity.blockPosition().offset(-8 + random.nextInt(16), 0, -8 + random.nextInt(16)));
        this.entity.getNavigation().moveTo(blockPos.getX(), blockPos.getY(), blockPos.getZ(), this.leaderSpeed);
    }
}