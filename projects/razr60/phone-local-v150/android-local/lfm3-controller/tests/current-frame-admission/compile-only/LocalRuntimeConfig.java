package org.trillionnium.hepta.local;

/** Compile-only declaration. The frame tests never instantiate or call this type. */
final class LocalRuntimeConfig {
    private LocalRuntimeConfig() { throw new AssertionError("compile-only type"); }
}
