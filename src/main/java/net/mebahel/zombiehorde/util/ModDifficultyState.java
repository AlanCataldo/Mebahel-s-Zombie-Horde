package net.mebahel.zombiehorde.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

public class ModDifficultyState extends SavedData {
    private int difficultyLevel;

    public ModDifficultyState(int difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public int getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(int difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
        this.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        nbt.putInt("difficultyLevel", difficultyLevel);
        return nbt;
    }

    public static ModDifficultyState fromNbt(CompoundTag nbt) {
        return new ModDifficultyState(nbt.getInt("difficultyLevel"));
    }
}
