package net.mebahel.zombiehorde.util;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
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
        this.setDirty(); // toujours utile pour forcer la sauvegarde
    }

    // ✅ nouvelle signature (MC 1.21+)
    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider lookup) {
        nbt.putInt("difficultyLevel", difficultyLevel);
        return nbt;
    }

    public static ModDifficultyState fromNbt(CompoundTag nbt) {
        return new ModDifficultyState(nbt.getInt("difficultyLevel"));
    }

    public static final Factory<ModDifficultyState> TYPE = new Factory<>(
            () -> new ModDifficultyState(1),
            (nbt, lookup) -> ModDifficultyState.fromNbt(nbt),
            null
    );
}
