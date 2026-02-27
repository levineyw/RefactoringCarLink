package com.bicv.carlink;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;

import com.bicv.carlink.app.floating.UCarFloatingWindowManager;
import com.bicv.carlink.app.floating.UCarFullScreenSurfaceActivity;
import com.bicv.carlink.app.multi.UCarCastActivityManager;
import com.bicv.carlink.app.multi.UCarSurfaceActivity;
import com.bicv.carlink.sensor.CarSensorManager;
import com.bicv.carlink.widget.UCarDebugPanelWindow;

public class MyApplication extends Application {

    private static final String TAG = "ICCOA CarLink";

    public static MyApplication INSTANCE;

    @Override
    public void onCreate() {
        super.onCreate();
        INSTANCE = this;
        Log.i(TAG, "Start OCarHu, app version:" + BuildConfig.VERSION_NAME);
        UCarFloatingWindowManager.init(this);
        CarSensorManager.init(this);
        UCarDebugPanelWindow.init(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
                if (activity instanceof UCarSurfaceActivity) {
                    if (!UCarCastActivityManager.isInitialized()) {
                        UCarCastActivityManager.clearAllTask(getApplicationContext());
                        Intent foreground = new Intent(getApplicationContext(), MainActivity.class);
                        foreground.addCategory(Intent.CATEGORY_LAUNCHER);
                        foreground.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(foreground);
                        return;
                    }
                    UCarCastActivityManager.getInstance().onActivityLifecycleChanged((UCarSurfaceActivity) activity, Lifecycle.Event.ON_CREATE);
                } else if (activity instanceof UCarFullScreenSurfaceActivity) {
                    if (!UCarFloatingWindowManager.isInitialized()) {
                        UCarFloatingWindowManager.clearAllTask(getApplicationContext());
                        Intent foreground = new Intent(getApplicationContext(), MainActivity.class);
                        foreground.addCategory(Intent.CATEGORY_LAUNCHER);
                        foreground.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(foreground);
                        return;
                    }
                    UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged((UCarFullScreenSurfaceActivity) activity, Lifecycle.Event.ON_CREATE);
                }
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
                if (activity instanceof UCarSurfaceActivity) {
                    UCarCastActivityManager.getInstance().onActivityLifecycleChanged((UCarSurfaceActivity) activity, Lifecycle.Event.ON_START);
                } else if (activity instanceof UCarFullScreenSurfaceActivity) {
                    UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged((UCarFullScreenSurfaceActivity) activity, Lifecycle.Event.ON_START);
                }
            }

            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                if (activity instanceof UCarSurfaceActivity) {
                    UCarCastActivityManager.getInstance().onActivityLifecycleChanged((UCarSurfaceActivity) activity, Lifecycle.Event.ON_RESUME);
                } else if (activity instanceof UCarFullScreenSurfaceActivity) {
                    UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged((UCarFullScreenSurfaceActivity) activity, Lifecycle.Event.ON_RESUME);
                }
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
                if (activity instanceof UCarSurfaceActivity) {
                    UCarCastActivityManager.getInstance().onActivityLifecycleChanged((UCarSurfaceActivity) activity, Lifecycle.Event.ON_PAUSE);
                } else if (activity instanceof UCarFullScreenSurfaceActivity) {
                    UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged((UCarFullScreenSurfaceActivity) activity, Lifecycle.Event.ON_PAUSE);
                }
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
                if (activity instanceof UCarSurfaceActivity) {
                    UCarCastActivityManager.getInstance().onActivityLifecycleChanged((UCarSurfaceActivity) activity, Lifecycle.Event.ON_STOP);
                } else if (activity instanceof UCarFullScreenSurfaceActivity) {
                    UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged((UCarFullScreenSurfaceActivity) activity, Lifecycle.Event.ON_STOP);
                }
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {

            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
                if (activity instanceof UCarSurfaceActivity) {
                    UCarCastActivityManager.getInstance().onActivityLifecycleChanged((UCarSurfaceActivity) activity, Lifecycle.Event.ON_DESTROY);
                } else if (activity instanceof UCarFullScreenSurfaceActivity) {
                    UCarFloatingWindowManager.getInstance().onActivityLifecycleChanged((UCarFullScreenSurfaceActivity) activity, Lifecycle.Event.ON_DESTROY);
                }
            }
        });
    }
}
