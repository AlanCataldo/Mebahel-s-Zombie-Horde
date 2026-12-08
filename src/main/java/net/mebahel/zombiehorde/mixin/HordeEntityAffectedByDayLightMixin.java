package net.mebahel.zombiehorde.mixin;

import net.mebahel.zombiehorde.util.IPatrolData;
import net.minecraft.world.entity.Mob;
import net.mebahel.zombiehorde.config.ZombieHordeModConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class HordeEntityAffectedByDayLightMixin {

    // Injecte la logique avant le retour de isAffectedByDaylight
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void modifyIsAffectedByDaylight(CallbackInfoReturnable<Boolean> cir) {
        // Vérifie si l'entité implémente IPatrolData et fait partie d'une patrouille
        if (this instanceof IPatrolData patrolData && patrolData.isHordeEntityPatrolling()) {
            // Si la configuration "spawnInDaylight" est true, retourne false
            if (ZombieHordeModConfig.spawnInDaylight) {
                cir.setReturnValue(false);
            }
        }
    }
}
