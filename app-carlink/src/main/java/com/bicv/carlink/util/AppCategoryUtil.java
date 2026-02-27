package com.bicv.carlink.util;

import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.app.floating.UCarFloatingWindowManager;

public class AppCategoryUtil {
    public static boolean isAppCanStartUnParking(UCarCommon.AppCategory category) {
        return isAppCanStartUnParking(category, false);
    }

    public static boolean isAppCanStartUnParking(UCarCommon.AppCategory category, boolean isGearP) {
        return getAppSwitchShowModeFromGear(category, isGearP) != UCarFloatingWindowManager.APP_SHOW_MODE_KEEP;
    }

    /**
     * 根据应用类别获取车辆“P档-非P档”互相切换时应该显示的模式
     *
     * @param appCategory   应用类别
     * @param isSwitchGearP 是否为非P档切换为P档，false为P档切换为非P档
     * @return 档位切换后应该显示的模式
     */
    public static int getAppShowModeFromGearSwitch(UCarCommon.AppCategory appCategory, int currentShowMode, boolean isSwitchGearP) {
        if (isSwitchGearP) {
            //视频类/会议类/IM类/资讯类若在P档切换为非P档之前为浮窗或全屏形态，不建议恢复浮窗展示
            return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
        }
        switch (appCategory) {
            case VIDEO:
            case MEETING:
            case IM:
            case NEWS:
            case GAME:
                if (currentShowMode == UCarFloatingWindowManager.APP_SHOW_MODE_FLOATING_WINDOW || currentShowMode == UCarFloatingWindowManager.APP_SHOW_MODE_FULL_SCREEN) {
                    return UCarFloatingWindowManager.APP_SHOW_MODE_MINIMIZE;
                }
                return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
            default:
                return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
        }
    }

    /**
     * 根据应用类别获取应用显示模式切换时应该显示的模式
     *
     * @param appCategory 应用类别
     * @return 应用的显示模式，值为 {@link UCarFloatingWindowManager#APP_SHOW_MODE_DEFAULT}, {@link UCarFloatingWindowManager#APP_SHOW_MODE_FULL_SCREEN},
     * {@link UCarFloatingWindowManager#APP_SHOW_MODE_FLOATING_WINDOW}, {@link UCarFloatingWindowManager#APP_SHOW_MODE_MINIMIZE},
     * {@link UCarFloatingWindowManager#APP_SHOW_MODE_KEEP}
     */
    public static int getAppSwitchShowModeFromGear(UCarCommon.AppCategory appCategory, boolean isGearP) {
        if (isGearP) {
            return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
        }
        switch (appCategory) {
            case VIDEO:
            case MEETING:
            case IM:
            case NEWS:
            case GAME:
                return UCarFloatingWindowManager.APP_SHOW_MODE_KEEP;
            default:
                return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
        }
    }


    /**
     * 根据应用类别和档位获取应用显示的模式
     *
     * @param appCategory 应用类别
     * @param isGearP     是否为P档
     * @return 应用的显示模式，值为 {@link UCarFloatingWindowManager#APP_SHOW_MODE_DEFAULT}, {@link UCarFloatingWindowManager#APP_SHOW_MODE_FULL_SCREEN},
     * {@link UCarFloatingWindowManager#APP_SHOW_MODE_FLOATING_WINDOW}, {@link UCarFloatingWindowManager#APP_SHOW_MODE_MINIMIZE}
     */
    public static int getAppShowModeFromGear(UCarCommon.AppCategory appCategory, boolean isGearP) {
        if (isGearP) {
            switch (appCategory) {
                case MAP:
                case MEDIA:
                case VIDEO:
                case MEETING:
                case IM:
                case NEWS:
                    return UCarFloatingWindowManager.APP_SHOW_MODE_FLOATING_WINDOW;
                default:
                    return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
            }
        }

        switch (appCategory) {
            case MAP:
            case MEDIA:
                return UCarFloatingWindowManager.APP_SHOW_MODE_FLOATING_WINDOW;
            case VIDEO:
            case MEETING:
            case IM:
            case NEWS:
                return UCarFloatingWindowManager.APP_SHOW_MODE_MINIMIZE;
            default:
                return UCarFloatingWindowManager.APP_SHOW_MODE_DEFAULT;
        }
    }
}
