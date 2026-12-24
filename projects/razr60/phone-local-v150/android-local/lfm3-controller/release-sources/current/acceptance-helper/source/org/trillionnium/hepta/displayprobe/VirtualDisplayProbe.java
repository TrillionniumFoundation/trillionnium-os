package org.trillionnium.hepta.displayprobe;

import android.hardware.display.DisplayManager;
import java.util.Arrays;
import org.json.JSONObject;

/**
 * Only the declared methods are donor production code. Fields and powerScopeOnce
 * are link declarations; the merger retains the actual 310da DEX implementations.
 */
final class VirtualDisplayProbe {
    private static int displayId;
    private static int boundGroup;
    private static volatile PolicyObservationExchange policyExchange;

    private static OwnedDisplayPowerLease.Scope powerScope(DisplayManager dm) throws Exception {
        try {
            return powerScopeOnce(dm);
        } catch (CensusSnapshotChanged first) {
            PolicyObservationExchange exchange = policyExchange;
            if (exchange == null) throw first;
            long originalStarted = exchange.beginCensusRetry();
            // Exactly one complete original scope read. No sleep or renewed deadline.
            OwnedDisplayPowerLease.Scope scope = powerScopeOnce(dm);
            exchange.requireCensusRetryCurrent(originalStarted);
            return scope;
        }
    }

    private static boolean censusRetryEligible(int[] ids, int[] groups, int[] types,
                                                boolean identityMatched, int ownState) {
        if (!identityMatched || ownState != 2 || ids == null || groups == null ||
                types == null || ids.length < 3 || ids.length > 4096 ||
                groups.length != ids.length || types.length != ids.length ||
                displayId <= 1 || boundGroup <= 0) return false;
        int[] sorted = ids.clone();
        Arrays.sort(sorted);
        if (!protectedIdsPresent(sorted)) return false;
        boolean main = false, cover = false, own = false;
        for (int i = 0; i < ids.length; i++) {
            if (groups[i] < 0) return false;
            if (ids[i] == 0 || ids[i] == 1) {
                if (types[i] != 1 || groups[i] < 0 || groups[i] == boundGroup) return false;
                if (ids[i] == 0) main = true; else cover = true;
            } else if (types[i] != 5) {
                return false;
            }
            if (ids[i] == displayId) {
                if (groups[i] != boundGroup) return false;
                own = true;
            }
        }
        return main && cover && own;
    }

    private static boolean censusEqual(int[] firstSorted, int[] secondSorted,
                                       boolean eligible, JSONObject originalReadback,
                                       int ownState) throws Exception {
        if (Arrays.equals(firstSorted, secondSorted)) return true;
        if (!eligible || ownState != 2 || originalReadback == null ||
                originalReadback.getInt("state") != ownState ||
                !protectedIdsPresent(firstSorted) || !protectedIdsPresent(secondSorted)) return false;
        throw new CensusSnapshotChanged();
    }

    private static boolean protectedIdsPresent(int[] sorted) {
        if (sorted == null || sorted.length < 3 || sorted.length > 4096 || displayId <= 1) return false;
        boolean main = false, cover = false, own = false;
        int previous = -1;
        for (int id : sorted) {
            if (id < 0 || id <= previous) return false;
            previous = id;
            if (id == 0) main = true;
            if (id == 1) cover = true;
            if (id == displayId) own = true;
        }
        return main && cover && own;
    }

    private static OwnedDisplayPowerLease.Scope powerScopeOnce(DisplayManager dm) throws Exception {
        throw new AssertionError("EXCLUDED_ORIGINAL_POWER_SCOPE");
    }
}
