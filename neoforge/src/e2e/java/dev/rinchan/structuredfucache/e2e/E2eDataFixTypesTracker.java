package dev.rinchan.structuredfucache.e2e;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.datafix.DataFixTypes;

/**
 * Simulates a third-party mod's MixinDataFixTypes (such as Create: Steam 'n' Rails) that runs
 * unconditionally on DataFixTypes.STRUCTURE.update without writing a custom mod version tag.
 */
public final class E2eDataFixTypesTracker {
    private static final AtomicInteger STRUCTURE_UPDATES = new AtomicInteger();

    private E2eDataFixTypesTracker() {
    }

    public static CompoundTag onUpdate(DataFixTypes type, CompoundTag result) {
        if (type != DataFixTypes.STRUCTURE || result == null) {
            return result;
        }
        STRUCTURE_UPDATES.incrementAndGet();
        CompoundTag updated = result;
        if (result.get("palette") instanceof ListTag palette) {
            boolean needsRewrite = false;
            for (int i = 0; i < palette.size(); i++) {
                if (palette.get(i) instanceof CompoundTag state
                    && "minecraft:bricks".equals(state.getString("Name"))) {
                    needsRewrite = true;
                    break;
                }
            }
            if (needsRewrite) {
                updated = result.copy();
                ListTag copiedPalette = (ListTag) updated.get("palette");
                for (int i = 0; i < copiedPalette.size(); i++) {
                    if (copiedPalette.get(i) instanceof CompoundTag state
                        && "minecraft:bricks".equals(state.getString("Name"))) {
                        state.putString("Name", "minecraft:stone_bricks");
                    }
                }
            }
        }
        return updated;
    }

    public static int structureUpdateCount() {
        return STRUCTURE_UPDATES.get();
    }

    public static void reset() {
        STRUCTURE_UPDATES.set(0);
    }
}
