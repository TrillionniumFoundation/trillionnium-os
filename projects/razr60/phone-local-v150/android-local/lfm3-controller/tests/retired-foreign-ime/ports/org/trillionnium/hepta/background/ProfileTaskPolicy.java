package org.trillionnium.hepta.background;

/** Test-only exception type. Does not implement or qualify ProfileTaskPolicy. */
public final class ProfileTaskPolicy {
    private ProfileTaskPolicy() {}
    public static final class Refusal extends Exception {
        private static final long serialVersionUID = 1L;
        public final String code;
        public Refusal(String code) { super(code); this.code = code; }
    }
}
