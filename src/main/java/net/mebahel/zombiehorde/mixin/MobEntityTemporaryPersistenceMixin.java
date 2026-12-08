package net.mebahel.zombiehorde.mixin;

import net.mebahel.zombiehorde.util.TemporaryPersistentMob;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobEntityTemporaryPersistenceMixin implements TemporaryPersistentMob {

    @Unique
    private long zombiehorde$persistentUntil = -1L;

    @Override
    public void zombiehorde$setPersistentUntil(long tick) {
        this.zombiehorde$persistentUntil = tick;
    }

    @Override
    public long zombiehorde$getPersistentUntil() {
        return this.zombiehorde$persistentUntil;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void zombiehorde$writeCustomDataToNbt(CompoundTag nbt, CallbackInfo ci) {
        if (this.zombiehorde$persistentUntil > 0) {
            nbt.putLong("MebahelPersistentUntil", this.zombiehorde$persistentUntil);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void zombiehorde$readCustomDataFromNbt(CompoundTag nbt, CallbackInfo ci) {
        if (nbt.contains("MebahelPersistentUntil")) {
            this.zombiehorde$persistentUntil = nbt.getLong("MebahelPersistentUntil");
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void zombiehorde$tick(CallbackInfo ci) {
        if (this.zombiehorde$persistentUntil <= 0) return;

        Mob self = (Mob) (Object) this;
        long time = self.level().getGameTime();

        if (time >= this.zombiehorde$persistentUntil) {
            // ✅ enlever le "persistent" (via accessor)
            ((MobEntityAccessor) self).zombiehorde$setPersistentFlag(false);

            // ✅ clear timer
            this.zombiehorde$persistentUntil = -1L;
        }
    }
}