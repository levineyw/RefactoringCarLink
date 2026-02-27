package com.bicv.carlink;

public class Constants {
    public static final int MSG_ON_CONNECT_STATE_CHANGED = 101;
    public static final int MSG_START_ADVERTISE_SCAN_DEVICE = 102;
    public static final int MSG_STOP_ADVERTISE_SCAN_DEVICE = 103;
    public static final int MSG_SHOW_PROGRESS = 104;
    public static final int MSG_CLOSE_PROGRESS = 105;
    public static final int MSG_SHOW_PIN_CODE = 106;
    public static final int MSG_EXIT_GUID_FRAGMENT = 107;
    public static final int MSG_IN_CALL_CLICKED = 108;
    public static final int MSG_ACCEPT_CALL_CLICKED = 109;
    public static final int MSG_END_CALL_CLICKED = 110;
    public static final int MSG_REMOTE_APP_CLICKED = 111;
    public static final int MSG_UPDATE_MUSIC_INFO = 112;
    public static final int MSG_UPDATE_NAVIGATION_INFO = 113;
    public static final int MSG_CONNECT_BLUETOOTH_DEVICE = 114;
    public static final int MSG_UNSUPPORTED_WORK_MODE = 115;
    public static final int MSG_SUPPORTED_WORK_MODE = 116;

    public static final int DISPLAY_MIN_DENSITY_DPI = 120;
    public static final int DISPLAY_MAX_DENSITY_DPI = 640;
    public static final int DISPLAY_DENSITY_DPI = 320;
    public static final int DISPLAY_FPS = 60;
    public static final int DISPLAY_MAX_FPS = 60;
    public static final int DISPLAY_FPS_MULTIPLE = 15;
    public static final int[] DEFAULT_ALLOWED_5G_CHANNELS = {149}/*{36, 40, 44, 48, 149, 153, 157, 161, 165}*/;
    public static final int DEFAULT_SMALL_WINDOW_DISPLAY_WIDTH = 1280;
    public static final int DEFAULT_SMALL_WINDOW_DISPLAY_HEIGHT = 2560;
    public static final String CAR_ID_PREFS = "car_id_prefs";
    public static final String CAR_ID_KEY = "car_id_key";
    public static final String CAMERA_ID = "1";
    public static final String CAMERA_NAME = "Car_Camera_1";
    public static final int CAR_ID_SIZE = 6;
    public static final int ALIGNMENT = 16;
    public static final int FUSION_WINDOW_MODE_NORMAL = 0;
    public static final int FUSION_WINDOW_MODE_MIRROR = 1;
    public static final int FUSION_WINDOW_MODE_CUSTOM = 2;
    public static final int WAIT_DISCONNECT_TIME_MS = 1500;
    public static final String KEY_ID = "ID";
    public static final String KEY_PIN_CODE = "PIN_CODE";
    public static final String KEY_DEVICE_NAME = "DEVICE_NAME";
    public static final String KEY_PROGRESS = "PROGRESS";
    public static final int APP_DETAIL_PAGE_SIZE_LIMIT = 20;
    public static final long DELAY_TIME_MS = 250;

    public static final String CARLINK_CONNECT_STATUS = "CarLinkConnectStatus";
    public static final String CARPLAY_CONNECT_STATUS = "CPConnectStatus";
    public static final String HICAR_CONNECT_STATUS = "HiCarConnectStatus";
    public static final String CARLINK_HFP_CONNECT_STATUS = "CarlinkHFPConnectStatus";
    public static final String CARLINK_HFP_DEVICE_MAC = "CarlinkHFPDeviceMac";
    public static final String CARLINK_IS_CONNECTING= "CarlinkIsConnecting";
    public static final String DLNA_PLAYED_STATUS = "dlna_isPlaying";
    public static final String LIMIT_DRIVING_WATCH_VIDEO = "LIMIT_DRIVING_WATCH_VIDEO";
    public static final String CARLINK_LAST_STARTED_MEDIA_APP_ID = "CarLinkLastStartedMediaAppId";
    public static final String CARLINK_LAST_STARTED_APP_ID = "CarLinkLastStartedAppId";
    public static final String LAST_PHONE_CONNECT_HICAR = "last_phone_connect_hicar";
    public static final String LAST_PHONE_CONNECT_CARLINK = "last_phone_connect_carlink";
    public static final String LAST_PHONE_CONNECT_CARPLAY = "last_phone_connect_carplay";

    // MMKV - KEYS
    ///////////////////////////////////////////////////////////////////////////
    public static  final String MMKV_KEY_IS_CONNECTED = "mmkvKeyIsConnected";
    public static  final String MMKV_KEY_LAST_CALL_INFO = "mmkvKeyLastCallInfo";
    public static  final String MMKV_KEY_VEHICLE_GEAR = "mmkvKeyVehicleGear";
    public static  final String MMKV_KEY_VEHICLE_GEAR_IS_P = "mmkvKeyVehicleGearIsP";
    public static  final String MMKV_KEY_VEHICLE_POWER_IS_ON = "mmkvKeyVehiclePowerIsON";
    public static  final String MMKV_KEY_IS_APP_IN_FOREGROUND = "mkvKeyIsAppInForeground";
    public static  final String MMKV_KEY_DEVICE_ID = "mmkvKeyDeviceId";
    public static  final String MMKV_KEY_LAST_CONNECT_APP = "mmkvKeyLastConnectApp";
    public static  final String MMKV_KEY_NEED_BACK_TO_THE_LINK = "mmkvKeyNeedBackToTheLink";
    public static  final String MMKV_KEY_FORCE_NEED_BACK_TO_THE_LINK = "mmkvKeyForceNeedBackToTheLink";
    public static  final String MMKV_KEY_IS_NAVIGATING = "mmkvKeyIsNavigating";
    public static  final String MMKV_KEY_FIRST_FULL_SCREEN = "mmkvKeyFirstFullScreen";
    public static  final String MMKV_KEY_DONT_RESTRICTION_FOREVER = "mmkvKeyDontRestrictionForever";
    public static  final String MMKV_KEY_ALREADY_BOOT_COMPLATED = "mmkvKeyAlreadyBootCompleted";

    public static final String EVENT_KEY_APP_LIST_UPDATED = "eventKeyAppListUpdated";
    public static final String EVENT_KEY_MEDIA_INFO_UPDATED = "eventKeyMediaInfoUpdated";
    public static final String EVENT_KEY_START_APP = "eventKeyStartApp";
    public static final String EVENT_KEY_GET_APP_LIST = "eventKeyGetAppList";
    public static final String EVENT_KEY_CONNECT_STATUS_CHANGED = "eventKeyConnectStatusChanged";
    public static final String EVENT_KEY_DEVICE_HISTORY_UPDATED = "eventKeyDeviceHistoryUpdated";
    public static final String EVENT_KEY_CALL_INFO_RECEIVED = "eventKetCallInfoReceived";
    public static final String EVENT_KEY_NAV_INFO_RECEIVED = "eventKetNavInfoReceived";
    public static final String EVENT_KEY_MOCK_KEY_EVENT = "eventKeyMockKeyEvent";
    public static final String EVENT_KEY_APP_IN_FOREGROUND = "eventKeyAppInForeground";
    public static final String EVENT_KEY_DISCONNECT = "eventKeyDisconnect";
    public static final String EVENT_KEY_POWER_ON = "eventKeyPowerOn";
    public static final String EVENT_KEY_DISCONNECT_DEVICE = "eventKeyDisconnectDevice";
    public static final String EVENT_KEY_TRAFFIC_RESTRICTION = "eventKeyTrafficRestriction";
    public static final String EVENT_KEY_INIT_CARLINK = "eventKeyInitCarLink";
    public static final String EVENT_KEY_DEINIT_CARLINK = "eventKeyDeInitCarLink";
}
