package org.trillionnium.hepta.local;

/** Explicit synthetic memory IO for the existing automatic-settings asset port. */
final class MemoryFeedbackInput {
    static MemoryAvailability next;
    static int calls;
    private MemoryFeedbackInput(){}
    static MemoryAvailability read(){
        calls++;
        if(next==null)throw new AssertionError("memory sample must be supplied by the host case");
        return next;
    }
}
