package net.mebahel.zombiehorde.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Mob.class)
public interface MobEntityAccessor {

    @Accessor("goalSelector")
    GoalSelector getGoalSelector();

    // dans MobEntityAccessor.java
    @Accessor("persistenceRequired")
    void zombiehorde$setPersistentFlag(boolean value);

    @Accessor("persistenceRequired")
    boolean zombiehorde$getPersistentFlag();
}