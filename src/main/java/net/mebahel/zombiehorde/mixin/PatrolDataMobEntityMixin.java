package net.mebahel.zombiehorde.mixin;

import net.mebahel.zombiehorde.util.IPatrolData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public class PatrolDataMobEntityMixin {
        @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
        public void writeCustomDataToNbt(CompoundTag nbt, CallbackInfo ci) {
            ((IPatrolData) this).writeToNbt(nbt);
        }

        @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
        public void readCustomDataFromNbt(CompoundTag nbt, CallbackInfo ci) {
            ((IPatrolData) this).readFromNbt(nbt);
        }
}
