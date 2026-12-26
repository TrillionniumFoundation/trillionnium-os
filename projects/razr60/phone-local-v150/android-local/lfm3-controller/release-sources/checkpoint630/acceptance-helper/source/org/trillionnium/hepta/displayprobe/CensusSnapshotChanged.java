package org.trillionnium.hepta.displayprobe;

/** Thrown only by the typed, fully bounded census comparison hook. */
final class CensusSnapshotChanged extends SecurityException {
    CensusSnapshotChanged() {
        super("display census changed during read");
    }
}
