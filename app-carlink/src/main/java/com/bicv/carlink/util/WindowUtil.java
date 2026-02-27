package com.bicv.carlink.util;

import android.annotation.SuppressLint;
import android.util.Log;
import android.view.WindowManager;

import java.lang.reflect.Field;

public class WindowUtil {
    private static final String TAG = "WindowUtil";
    private static final int PRIVATE_FLAG_NO_MOVE_ANIMATION = 0x00000040;

    public static void reflectRemoveMoveAnimation(WindowManager.LayoutParams layoutParams) {
        //去除window的动画，避免updateViewLayout动画和自定义窗口动画冲突出现闪烁问题
        try {
            @SuppressLint("DiscouragedPrivateApi")
            Field privateFlags = WindowManager.LayoutParams.class.getDeclaredField("privateFlags");
            privateFlags.setAccessible(true);
            int privateFlagsValue = privateFlags.getInt(layoutParams);
            privateFlagsValue |= PRIVATE_FLAG_NO_MOVE_ANIMATION;
            privateFlags.setInt(layoutParams, privateFlagsValue);
        } catch (Exception e) {
            Log.e(TAG, "remove window move animation exception", e);
        }
    }
}
