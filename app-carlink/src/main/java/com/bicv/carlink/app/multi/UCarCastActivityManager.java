package com.bicv.carlink.app.multi;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Surface;

import androidx.lifecycle.Lifecycle;

import com.ucar.vehiclesdk.IAppSurfaceStateListener;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.MainActivity;
import com.bicv.carlink.app.multi.container.UCarContainerFiveActivity;
import com.bicv.carlink.app.multi.container.UCarContainerFourActivity;
import com.bicv.carlink.app.multi.container.UCarContainerOneActivity;
import com.bicv.carlink.app.multi.container.UCarContainerSixActivity;
import com.bicv.carlink.app.multi.container.UCarContainerThirdActivity;
import com.bicv.carlink.app.multi.container.UCarContainerTwoActivity;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UCarCastActivityManager {
    private static final Map<String, Class<? extends UCarSurfaceActivity>> CONTAINERS = new HashMap<>();
    private static final int DELAY_RESET_START_APP_ID_TIMEOUT = 3000;
    private static final int UNSET_APP_ID = -1;
    private int mStartingAppId = UNSET_APP_ID;
    private boolean mPausedCast = false;
    private int mCastTag;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<ActivityInfo> mActivities = new ArrayList<>();
    private final Runnable mDelayResetStartAppIdRunnable = () -> {
        if (!isCasting() && !mPausedCast) {
            mStartingAppId = UNSET_APP_ID;
            mPausedCast = true;
            UCarAdapter.getInstance().pauseCast();
        }
    };

    static {
        CONTAINERS.put(UCarContainerOneActivity.class.getSimpleName(), UCarContainerOneActivity.class);
        CONTAINERS.put(UCarContainerTwoActivity.class.getSimpleName(), UCarContainerTwoActivity.class);
        CONTAINERS.put(UCarContainerThirdActivity.class.getSimpleName(), UCarContainerThirdActivity.class);
        CONTAINERS.put(UCarContainerFourActivity.class.getSimpleName(), UCarContainerFourActivity.class);
        CONTAINERS.put(UCarContainerFiveActivity.class.getSimpleName(), UCarContainerFiveActivity.class);
        CONTAINERS.put(UCarContainerSixActivity.class.getSimpleName(), UCarContainerSixActivity.class);
    }

    private static class ActivityInfo {
        WeakReference<UCarSurfaceActivity> activityRef;
        Lifecycle.Event event;

        public ActivityInfo(UCarSurfaceActivity activity, Lifecycle.Event event) {
            this.activityRef = new WeakReference<>(activity);
            this.event = event;
        }
    }

    private static volatile UCarCastActivityManager sInstance = null;

    public static UCarCastActivityManager getInstance() {
        if (sInstance == null) {
            synchronized (UCarCastActivityManager.class) {
                if (sInstance == null) {
                    sInstance = new UCarCastActivityManager();
                }
            }
        }
        return sInstance;
    }

    public static boolean isInitialized() {
        return sInstance != null;
    }

    public synchronized void onActivityLifecycleChanged(UCarSurfaceActivity activity, Lifecycle.Event event) {
        mActivities.removeIf(activityInfo -> {
            final UCarSurfaceActivity surfaceActivity = activityInfo.activityRef.get();
            return surfaceActivity == null || surfaceActivity == activity;
        });
        if (event != Lifecycle.Event.ON_DESTROY) {
            mActivities.add(new ActivityInfo(activity, event));
        }
        if (!isCasting() && mStartingAppId == UNSET_APP_ID && !mPausedCast) {
            mPausedCast = true;
            UCarAdapter.getInstance().pauseCast();
        }
    }

    public synchronized boolean isCasting() {
        for (ActivityInfo info : mActivities) {
            if (info.event == Lifecycle.Event.ON_CREATE
                    || info.event == Lifecycle.Event.ON_START
                    || info.event == Lifecycle.Event.ON_RESUME
                    || info.event == Lifecycle.Event.ON_PAUSE) {
                mPausedCast = false;
                return true;
            }
        }
        return false;
    }

    public synchronized void setAppInvoking(int appId) {
        mStartingAppId = appId;
        mHandler.removeCallbacks(mDelayResetStartAppIdRunnable);
        mHandler.postDelayed(mDelayResetStartAppIdRunnable, DELAY_RESET_START_APP_ID_TIMEOUT);
    }

    public synchronized void setAppResumed(int appId) {
        if (mStartingAppId == appId) {
            mStartingAppId = UNSET_APP_ID;
            mHandler.removeCallbacks(mDelayResetStartAppIdRunnable);
        }
    }

    public synchronized boolean isAppInvoking() {
        return mStartingAppId != UNSET_APP_ID;
    }

    public synchronized void closeApp(int appId) {
        for (ActivityInfo info : mActivities) {
            final UCarSurfaceActivity activity = info.activityRef.get();
            if (activity != null && activity.getAppId() == appId) {
                activity.closeByRemote();
                break;
            }
        }
    }

    public synchronized void pauseCast(int tag) {
        if (tag == mCastTag) {
            UCarAdapter.getInstance().pauseCast(false);
        }
    }

    public synchronized void startCast(int tag, Surface surface, int displayWidth, int displayHeight, IAppSurfaceStateListener listener) {
        mCastTag = tag;
        UCarAdapter.getInstance().startCast(surface, displayWidth, displayHeight, listener);
    }

    public static void clearAllTask(Context context) {
        ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.AppTask> appTasks = activityManager.getAppTasks();
        for (ActivityManager.AppTask task : appTasks) {
            Intent intent = task.getTaskInfo().baseIntent;
            ComponentName componentName = intent.getComponent();
            if (componentName == null) {
                continue;
            }
            if (componentName.getClassName().contains(MainActivity.class.getSimpleName())) {
                continue;
            }
            task.finishAndRemoveTask();
        }
    }

    public synchronized void clearAllApps(Context context) {
        for (ActivityInfo info : mActivities) {
            final UCarSurfaceActivity activity = info.activityRef.get();
            if (activity != null) {
                activity.closeByRemote();
            }
        }
        clearAllTask(context);
    }

    public synchronized void startCastActivity(Context context,
                                               int orientation,
                                               String deviceId,
                                               int currentMusicAppId,
                                               int appId,
                                               String appName,
                                               byte[] appIcon,
                                               UCarCommon.AppCategory appCategory,
                                               int expectedDisplayWidth,
                                               int expectedDisplayHeight,
                                               UCarCommon.AppState appState) {
        if (appState == UCarCommon.AppState.DESTROYED) {
            closeApp(appId);
            return;
        } else if (appState == UCarCommon.AppState.PAUSED
                || appState == UCarCommon.AppState.STOPPED) {
            return;
        }
        Intent intent = new Intent();
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_ORIENTATION, orientation);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_DEVICE_ID, deviceId);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_APP_ID, appId);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_APP_NAME, appName);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_APP_ICON, appIcon);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_APP_CATEGORY, appCategory);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_DISPLAY_WIDTH, expectedDisplayWidth);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_DISPLAY_HEIGHT, expectedDisplayHeight);
        intent.putExtra(UCarSurfaceActivity.INTENT_KEY_APP_STATE, appState);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        for (ActivityInfo info : mActivities) {
            final UCarSurfaceActivity activity = info.activityRef.get();
            if (activity != null && activity.getAppId() == appId) {
                intent.setClass(context, activity.getClass());
                context.startActivity(intent);
                return;
            }
        }
        if (mActivities.size() >= CONTAINERS.size()) {
            UCarSurfaceActivity activity = null;
            int i = 0;
            while (activity == null && i < mActivities.size()) {
                activity = mActivities.get(i).activityRef.get();
                if (activity != null && activity.getAppId() == currentMusicAppId) {
                    activity = null;
                }
                i++;
            }
            if (activity != null) {
                intent.setClass(context, activity.getClass());
                context.startActivity(intent);
                UCarAdapter.getInstance().stopApp(deviceId, activity.getAppId());
            }
        } else {
            for (Map.Entry<String, Class<? extends UCarSurfaceActivity>> entry : CONTAINERS.entrySet()) {
                if (mActivities.stream().anyMatch(activityInfo -> {
                    final UCarSurfaceActivity activity = activityInfo.activityRef.get();
                    return TextUtils.equals(activity.getClass().getSimpleName(), entry.getKey());
                })) {
                    continue;
                }
                intent.setClass(context, entry.getValue());
                context.startActivity(intent);
                return;
            }
        }
    }
}
