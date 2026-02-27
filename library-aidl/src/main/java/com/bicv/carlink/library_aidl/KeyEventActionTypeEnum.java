package com.bicv.carlink.library_aidl;

/**
 * Created by Vergil on 2025/1/15.
 */
public enum KeyEventActionTypeEnum {
    KEY_EVENT_ACTION_UNDEFINED(-1),
    KEY_EVENT_ACTION_DOWN(0),
    KEY_EVENT_ACTION_UP(1),
    KEY_EVENT_ACTION_PRESS(2);

    private final int value;

    KeyEventActionTypeEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static KeyEventActionTypeEnum fromInt(int value) {
        for (KeyEventActionTypeEnum type : KeyEventActionTypeEnum.values()) {
            if (type.value == value) {
                return type;
            }
        }
        return KEY_EVENT_ACTION_UNDEFINED;
    }
}
