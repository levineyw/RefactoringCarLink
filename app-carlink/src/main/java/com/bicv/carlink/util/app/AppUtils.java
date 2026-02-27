package com.bicv.carlink.util.app;

import static com.bicv.carlink.Constants.CARLINK_CONNECT_STATUS;
import static com.bicv.carlink.Constants.CARLINK_HFP_CONNECT_STATUS;
import static com.bicv.carlink.Constants.CARLINK_HFP_DEVICE_MAC;
import static com.bicv.carlink.Constants.CARLINK_IS_CONNECTING;
import static com.bicv.carlink.Constants.CARLINK_LAST_STARTED_APP_ID;
import static com.bicv.carlink.Constants.CARLINK_LAST_STARTED_MEDIA_APP_ID;
import static com.bicv.carlink.Constants.CARPLAY_CONNECT_STATUS;
import static com.bicv.carlink.Constants.DLNA_PLAYED_STATUS;
import static com.bicv.carlink.Constants.HICAR_CONNECT_STATUS;
import static com.bicv.carlink.Constants.LAST_PHONE_CONNECT_CARLINK;
import static com.bicv.carlink.Constants.LAST_PHONE_CONNECT_CARPLAY;
import static com.bicv.carlink.Constants.LAST_PHONE_CONNECT_HICAR;
import static com.bicv.carlink.Constants.LIMIT_DRIVING_WATCH_VIDEO;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import com.bicv.carlink.MainActivity;
import com.bicv.carlink.MyApplication;
import com.bicv.carlink.util.KLog;

public class AppUtils {

    // 私有构造函数防止实例化
    private AppUtils() {
        throw new AssertionError("No instances.");
    }

    /**
     * 根据屏幕分辨率获取屏幕英寸
     */
    public static double getScreenInch(int x, int y) {
        if (x == 1280 && y == 720) {
            KLog.d("屏幕英寸：10.1");
            return 10.1;
        } else if (x == 1920 && y == 720) {
            KLog.d("屏幕英寸：10.25");
            return 10.25;
        } else if (x == 1920 && y == 1080) {
            KLog.d("屏幕英寸：12.8");
            return 12.8;
        } else {
            KLog.d("未知屏幕英寸，使用默认值：12.8");
            return 12.8;
        }
    }

    /**
     * 获取当前主题模式
     */
    public static int getCurrentTheme() {
        try {
            int result = Settings.System.getInt(MyApplication.INSTANCE.getContentResolver(), "settings_ui_night_mode", -1);
            KLog.d("当前主题: " + result);
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    /**
     * 更新HFP连接状态
     */
    public static boolean updateConnectHfpStatus(boolean status) {
        KLog.d("updateConnectHfpStatus: " + status);
        return Settings.Global.putInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_HFP_CONNECT_STATUS, status ? 1 : 0);
    }

    /**
     * 获取HFP连接状态
     */
    public static boolean getConnectHfpStatus() {
        boolean status = Settings.Global.getInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_HFP_CONNECT_STATUS, 0) == 1;
        KLog.d("getConnectHfpStatus: " + status);
        return status;
    }

    /**
     * 更新HFP设备MAC地址
     */
    public static boolean updateHfpDeviceMac(String mac) {
        KLog.d("updateHfpDeviceMac: " + mac);
        return Settings.Global.putString(MyApplication.INSTANCE.getContentResolver(), CARLINK_HFP_DEVICE_MAC, mac);
    }

    /**
     * 获取HFP设备MAC地址
     */
    public static String getHfpDeviceMac() {
        String mac = Settings.Global.getString(MyApplication.INSTANCE.getContentResolver(), CARLINK_HFP_DEVICE_MAC);
        KLog.d("getHfpDeviceMac: " + mac);
        return mac;
    }

    /**
     * 清除HFP设备MAC地址
     */
    public static boolean clearHfpDeviceMac() {
        KLog.d("clearHfpDeviceMac");
        return Settings.Global.putString(MyApplication.INSTANCE.getContentResolver(), CARLINK_HFP_DEVICE_MAC, "");
    }

    /**
     * 更新CarLink连接状态
     */
    public static boolean updateCarlinkIsConnecting(boolean status) {
        KLog.d("updateCarlinkIsConnecting: " + status);
        return Settings.Global.putInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_IS_CONNECTING, status ? 1 : 0);
    }

    /**
     * 获取限制驾驶观看视频开关状态
     */
    public static boolean getLimitDrivingWatchVideoSwitchStatus() {
        int limit = Settings.Global.getInt(MyApplication.INSTANCE.getContentResolver(), LIMIT_DRIVING_WATCH_VIDEO, 1);
        KLog.d("limitDrivingWatchVideoSwitchStatus: " + limit);
        return limit == 1;
    }

    /**
     * 获取DLNA播放状态
     */
    public static boolean getIsDLNAPlayed() {
        boolean isDLNAPlayed = Settings.System.getInt(MyApplication.INSTANCE.getContentResolver(), DLNA_PLAYED_STATUS, 0) == 1;
        KLog.d("getIsDLNAPlayed: " + isDLNAPlayed);
        return isDLNAPlayed;
    }

    /**
     * 更新最后启动的媒体应用ID
     */
    public static boolean updateLastStartedMediaAppId(int id) {
        KLog.d("updateLastStartedMediaAppId: " + id);
        return Settings.System.putInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_LAST_STARTED_MEDIA_APP_ID, id);
    }

    /**
     * 获取最后启动的媒体应用ID
     */
    public static int getLastStartedMediaAppId() {
        int lastStartedMediaAppId = Settings.System.getInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_LAST_STARTED_MEDIA_APP_ID, -99);
        KLog.d("getLastStartedMediaAppId: " + lastStartedMediaAppId);
        return lastStartedMediaAppId;
    }

    /**
     * 更新最后启动的应用ID
     */
    public static boolean updateLastStartedAppId(int id) {
        KLog.d("updateLastStartedAppId: " + id);
        return Settings.System.putInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_LAST_STARTED_APP_ID, id);
    }

    /**
     * 获取最后启动的应用ID
     */
    public static int getLastStartedAppId() {
        int lastStartedAppId = Settings.System.getInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_LAST_STARTED_APP_ID, -99);
        KLog.d("getLastStartedAppId: " + lastStartedAppId);
        return lastStartedAppId;
    }

    /**
     * 更新最后连接时间
     */
    public static boolean updateLastConnectedTime() {
        long time = System.currentTimeMillis();
        KLog.d("updateLastConnectedTime: " + time);
        return Settings.System.putLong(MyApplication.INSTANCE.getContentResolver(), LAST_PHONE_CONNECT_CARLINK, time);
    }

    /**
     * 更新HiCar最后连接时间
     */
    public static boolean updateHiCarLastConnectedTime(long time) {
        KLog.d("updateHiCarLastConnectedTime：" + time);
        return Settings.System.putLong(MyApplication.INSTANCE.getContentResolver(), LAST_PHONE_CONNECT_HICAR, time);
    }

    /**
     * 获取HiCar最后连接时间
     */
    public static long getHiCarLastConnectedTime() {
        long lastConnectedTime = Settings.System.getLong(MyApplication.INSTANCE.getContentResolver(), LAST_PHONE_CONNECT_HICAR, 0);
        KLog.d("getHiCarLastConnectedTime: " + lastConnectedTime);
        return lastConnectedTime;
    }

    /**
     * 更新CarPlay最后连接时间
     */
    public static boolean updateCarPlayLastConnectedTime(long time) {
        KLog.d("updateCarPlayLastConnectedTime: " + time);
        return Settings.System.putLong(MyApplication.INSTANCE.getContentResolver(), LAST_PHONE_CONNECT_CARPLAY, time);
    }

    /**
     * 获取CarPlay最后连接时间
     */
    public static long getCarPlayLastConnectedTime() {
        long lastConnectedTime = Settings.System.getLong(MyApplication.INSTANCE.getContentResolver(), LAST_PHONE_CONNECT_CARPLAY, 0);
        KLog.d("getCarPlayLastConnectedTime: " + lastConnectedTime);
        return lastConnectedTime;
    }

    /**
     * 获取CarLink最后连接时间
     */
    public static long getCarLinkLastConnectedTime() {
        long lastConnectedTime = Settings.System.getLong(MyApplication.INSTANCE.getContentResolver(), LAST_PHONE_CONNECT_CARLINK, 0);
        KLog.d("getCarLinkLastConnectedTime: " + lastConnectedTime);
        return lastConnectedTime;
    }

    /**
     * 判断应用是否处于前台
     */
    public static boolean isAppInForeground() {
        /*boolean isAppInForeground = Repository.getAppIsInForeground();
        KLog.d("isAppInForeground: " + isAppInForeground);
        return isAppInForeground;*/
        // TODO 待完善
        return true;
    }

    /**
     * 判断CarPlay是否已连接
     */
    public static boolean isCarPlayConnected() {
        boolean isCarPlayConnected = Settings.System.getInt(MyApplication.INSTANCE.getContentResolver(), CARPLAY_CONNECT_STATUS, 0) == 1;
        KLog.d("isCarPlayConnected: " + isCarPlayConnected);
        return isCarPlayConnected;
    }

    /**
     * 判断HiCar是否已连接
     */
    public static boolean isHiCarConnected() {
        boolean isHiCarConnected = Settings.Global.getInt(MyApplication.INSTANCE.getContentResolver(), HICAR_CONNECT_STATUS, 0) == 1;
        KLog.d("isHiCarConnected: " + isHiCarConnected);
        return isHiCarConnected;
    }

    /**
     * 判断CarLink是否已连接
     */
    public static boolean isCarLinkConnected() {
        boolean isCarLinkConnected = Settings.Global.getInt(MyApplication.INSTANCE.getContentResolver(), CARLINK_CONNECT_STATUS, 0) == 1;
        KLog.d("isCarLinkConnected: " + isCarLinkConnected);
        return isCarLinkConnected;
    }

    /**
     * 回到前台
     */
    public static void backToForeground(Context context, int where) {
        KLog.d("回到前台，来自：" + where);
        Intent foreground = new Intent(context, MainActivity.class);
        foreground.addCategory(Intent.CATEGORY_LAUNCHER);
        foreground.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(foreground);
    }

    // 默认参数重载方法
    public static void backToForeground() {
        backToForeground(MyApplication.INSTANCE, 0);
    }
}
