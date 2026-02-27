package com.bicv.carlink.library_aidl;

/**
 * Created by Vergil on 2025/1/15.
 */
public enum CallState {
    UNKNOWN_STATE(0),
    IDLE(1),
    INCOMING(2),
    DIALING(3),
    ALERTING(4),
    ACTIVE(5),
    HOLDING(6);

    private final int value;

    CallState(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static CallState fromInt(int value) {
        for (CallState state : CallState.values()) {
            if (state.value == value) {
                return state;
            }
        }
        return UNKNOWN_STATE;
    }
}
