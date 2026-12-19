package dev.rinchan.structuredfucache.cache;

import dev.rinchan.structuredfucache.compat.McCompat;

/**
 * Thread-local scope marking structure loads that originate from a mounted
 * {@code StructureOverlayResourceManager}.
 *
 * <p>Because every valid structure template in the mounted resource packs has already been
 * processed through {@code DataFixTypes.STRUCTURE.update} (including any third-party
 * {@code MixinDataFixTypes} fixers) when building {@code manifest.v3}, runtime reads within
 * this scope whose {@code DataVersion >= currentDataVersion} can safely skip redundant
 * {@code DataFixTypes.STRUCTURE.updateToCurrentVersion} invocations.
 *
 * <p>Structures loaded from {@code world/generated/}, {@code .snbt} test fixtures, direct
 * {@code readStructure(CompoundTag)} calls, or when the cache is disabled/fallback never
 * enter an active skip scope and always execute the full vanilla + mod DFU pipeline.
 */
public final class StructureDfuSkipScope {
    private static final ThreadLocal<State> STATE = new ThreadLocal<>();

    private static final class State {
        int depth;
        int skipBits;
    }

    private StructureDfuSkipScope() {
    }

    public static void push(boolean skip) {
        State state = STATE.get();
        if (state == null) {
            state = new State();
            STATE.set(state);
        }
        int d = state.depth;
        if (d < 32) {
            if (skip) {
                state.skipBits |= (1 << d);
            } else {
                state.skipBits &= ~(1 << d);
            }
        }
        state.depth = d + 1;
    }

    public static void pop() {
        State state = STATE.get();
        if (state == null || state.depth <= 0) {
            return;
        }
        int d = state.depth - 1;
        state.depth = d;
        if (d < 32) {
            state.skipBits &= ~(1 << d);
        }
        if (d == 0) {
            STATE.remove();
        }
    }

    public static boolean isActive() {
        State state = STATE.get();
        if (state == null || state.depth <= 0) {
            return false;
        }
        int top = state.depth - 1;
        return top < 32 && (state.skipBits & (1 << top)) != 0;
    }

    public static boolean shouldSkipDfu(int dataVersion) {
        return isActive() && dataVersion >= McCompat.currentDataVersion();
    }
}
