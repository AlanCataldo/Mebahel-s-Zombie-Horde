// IPatrolData.java
package net.mebahel.zombiehorde.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;

public interface IPatrolData {
    void setHordeEntityPatrolLeader(boolean isLeader);
    boolean isHordeEntityPatrolLeader();

    void setHordeEntityPatrolTarget(BlockPos target);
    BlockPos getHordeEntityPatrolTarget();

    void setHordeEntityPatrolling(boolean patrolling);
    boolean isHordeEntityPatrolling();

    void setHordeEntityPatrolId(String patrolId);
    String getHordeEntityPatrolId();

    boolean isHordeEntityPartOfSamePatrol(IPatrolData other);

    default void writeToNbt(CompoundTag nbt) {
        nbt.putString("PatrolUUID", this.getHordeEntityPatrolId());
        nbt.putBoolean("PatrolLeader", this.isHordeEntityPatrolLeader());
        nbt.putBoolean("Patrolling", this.isHordeEntityPatrolling());

        BlockPos target = this.getHordeEntityPatrolTarget();
        if (target != null) {
            nbt.put("PatrolTarget", NbtUtils.writeBlockPos(target));
        }
    }

    default void readFromNbt(CompoundTag nbt) {
        this.setHordeEntityPatrolId(nbt.getString("PatrolUUID"));
        this.setHordeEntityPatrolLeader(nbt.getBoolean("PatrolLeader"));
        this.setHordeEntityPatrolling(nbt.getBoolean("Patrolling"));

        if (nbt.contains("PatrolTarget")) {
            this.setHordeEntityPatrolTarget(NbtUtils.readBlockPos(nbt.getCompound("PatrolTarget")));
        }
    }
}
