package com.bicv.carlink.library_aidl;

/**
 * Created by Vergil on 2025/1/15.
 */
public enum KeyCodeTypeEnum {
    KEY_CODE_UNDEFINED(0),
    KEY_CODE_BACK(4),
    KEY_CODE_CALL(5),
    KEY_CODE_ENDCALL(6),
    KEY_CODE_NUM_0(7),
    KEY_CODE_NUM_1(8),
    KEY_CODE_NUM_2(9),
    KEY_CODE_NUM_3(10),
    KEY_CODE_NUM_4(11),
    KEY_CODE_NUM_5(12),
    KEY_CODE_NUM_6(13),
    KEY_CODE_NUM_7(14),
    KEY_CODE_NUM_8(15),
    KEY_CODE_NUM_9(16),
    KEY_CODE_DPAD_UP(19),
    KEY_CODE_DPAD_DOWN(20),
    KEY_CODE_DPAD_LEFT(21),
    KEY_CODE_DPAD_RIGHT(22),
    KEY_CODE_DPAD_CENTER(23),
    KEY_CODE_ENTER(66),
    KEY_CODE_MEDIA_NEXT(87),
    KEY_CODE_MEDIA_PREVIOUS(88),
    KEY_CODE_MIC_MUTE(91),
    KEY_CODE_PAGE_UP(92),
    KEY_CODE_PAGE_DOWN(93),
    KEY_CODE_MEDIA_PLAY(126),
    KEY_CODE_MEDIA_PAUSE(127),
    KEY_CODE_VOLUME_MUTE(164),
    KEY_CODE_ANDROID_DIVIDE_MARK(7936),
    KEY_CODE_MAIN(8103),
    KEY_CODE_TEL(8104),
    KEY_CODE_NAVI(8105),
    KEY_CODE_MEDIA(8106),
    KEY_CODE_VR_START(8107),
    KEY_CODE_VR_STOP(8108),
    KEY_CODE_NAVI_QUIT(8113),
    KEY_CODE_NEXT_FOCUS(8114),
    KEY_CODE_PRE_FOCUS(8115),
    KEY_CODE_IN_FOCUS(8116),
    KEY_CODE_OUT_FOCUS(8117),
    KEY_CODE_MEDIA_FAVOR(8118);

    private final int value;

    KeyCodeTypeEnum(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static KeyCodeTypeEnum fromInt(int value) {
        for (KeyCodeTypeEnum type : KeyCodeTypeEnum.values()) {
            if (type.value == value) {
                return type;
            }
        }
        return KEY_CODE_UNDEFINED;
    }
}
