package com.bicv.carlink.app.multi;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.ucar.vehiclesdk.UCarSurfaceView;
import com.bicv.carlink.R;

import java.util.Objects;

abstract public class UCarSurfaceActivity extends AppCompatActivity {
    public static final String INTENT_KEY_DEVICE_ID = "deviceId";
    public static final String INTENT_KEY_APP_ID = "appId";
    public static final String INTENT_KEY_APP_NAME = "appName";
    public static final String INTENT_KEY_APP_ICON = "appIcon";
    public static final String INTENT_KEY_APP_CATEGORY = "appCategory";
    public static final String INTENT_KEY_DISPLAY_WIDTH = "expectedDisplayWidth";
    public static final String INTENT_KEY_DISPLAY_HEIGHT = "expectedDisplayHeight";
    public static final String INTENT_KEY_ORIENTATION = "orientation";
    public static final String INTENT_KEY_APP_STATE = "appState";
    private static final int ANIMATION_DURATION = 300;
    private static final int DELAY_SEND_TIME_MS = 1000;
    private static final int UN_SET = -1;
    private String mDeviceId;
    private int mExpectedDisplayWidth;
    private int mExpectedDisplayHeight;
    private boolean mDestroyByRemote = false;
    private int mLastResumeAppId = UN_SET;
    private int mAppId;
    private UCarCommon.AppCategory mAppCategory;
    private boolean mIsStartCast;
    private UCarSurfaceView mSurfaceView;
    private View mSplashView;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final SurfaceHolder.Callback mSurfaceHolderCallback = new SurfaceHolder.Callback() {
        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            Log.d(getTag(), "surfaceCreated");
            holder.setSizeFromLayout();
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            Log.i(getTag(), "surfaceChanged, width:" + width + ",height:" + height);
            if (!startCast(holder)) {
                Log.i(getTag(), "SurfaceHolder or Surface is null or invalid");
                UCarCastActivityManager.getInstance().pauseCast(UCarSurfaceActivity.this.hashCode());
            }
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            Log.d(getTag(), "surfaceDestroyed");
            UCarCastActivityManager.getInstance().pauseCast(UCarSurfaceActivity.this.hashCode());
        }
    };

    public abstract String getTag();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(getTag(), "onCreate");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        changeStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.black));
        setContentView(R.layout.fragment_ucar_surface);
        Objects.requireNonNull(getSupportActionBar()).hide();
        mSplashView = findViewById(R.id.fl_splash_container);
        mSurfaceView = findViewById(R.id.surface_view);
        mSurfaceView.getHolder().addCallback(mSurfaceHolderCallback);
        handleIntent(getIntent());
    }

    private void changeStatusBarColor(int color) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().setStatusBarColor(color);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Log.d(getTag(), "onNewIntent");
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        mAppId = intent.getIntExtra(INTENT_KEY_APP_ID, -1);
        if (mAppId == -1) {
            finishAndRemoveTask();
            return;
        }
        setRequestedOrientation(intent.getIntExtra(INTENT_KEY_ORIENTATION, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        mDeviceId = intent.getStringExtra(INTENT_KEY_DEVICE_ID);
        String appName = intent.getStringExtra(INTENT_KEY_APP_NAME);
        byte[] appIcon = intent.getByteArrayExtra(INTENT_KEY_APP_ICON);
        mAppCategory = (UCarCommon.AppCategory) intent.getSerializableExtra(INTENT_KEY_APP_CATEGORY);
        setTaskDescription(new ActivityManager.TaskDescription(appName, BitmapFactory.decodeByteArray(appIcon, 0, appIcon.length)));
        mExpectedDisplayWidth = intent.getIntExtra(INTENT_KEY_DISPLAY_WIDTH, 0);
        mExpectedDisplayHeight = intent.getIntExtra(INTENT_KEY_DISPLAY_HEIGHT, 0);
        UCarCommon.AppState appState = (UCarCommon.AppState) intent.getSerializableExtra(INTENT_KEY_APP_STATE);
        resetSurfaceContainerSize(mSurfaceView);
        resumeApp(appState == UCarCommon.AppState.STARTED);
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(getTag(), "onResume");
        if (mSurfaceView != null) {
            startCast(mSurfaceView.getHolder());
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(getTag(), "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(getTag(), "onStop");
        mLastResumeAppId = UN_SET;
        mIsStartCast = false;
    }

    private void resetSurfaceContainerSize(View surfaceContainer) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) surfaceContainer.getLayoutParams();
        lp.width = mExpectedDisplayWidth;
        lp.height = mExpectedDisplayHeight;
        lp.gravity = Gravity.CENTER;
        surfaceContainer.setLayoutParams(lp);
    }

    private boolean startCast(SurfaceHolder holder) {
        if (holder != null
                && holder.getSurface() != null
                && holder.getSurface().isValid()) {
            if (!mIsStartCast) {
                UCarCastActivityManager.getInstance().startCast(UCarSurfaceActivity.this.hashCode(),
                        holder.getSurface(), mExpectedDisplayWidth, mExpectedDisplayHeight,
                        () -> {
                            Log.d(getTag(), "onSurfaceReady");
                            animateSurface();
                        });
                mIsStartCast = true;
            } else {
                mSplashView.setVisibility(View.VISIBLE);
                animateSurface();
            }
            resumeApp(false);
            return true;
        }
        return false;
    }

    private void animateSurface() {
        mSurfaceView.postDelayed(() -> mSplashView.animate()
                .alpha(0).setDuration(ANIMATION_DURATION)
                .setInterpolator(new DecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        mSplashView.setVisibility(View.GONE);
                        mSplashView.setAlpha(1);
                    }

                    @Override
                    public void onAnimationCancel(Animator animation) {
                        mSplashView.setVisibility(View.GONE);
                        mSplashView.setAlpha(1);
                    }
                }).start(), /*延迟进行动画是因为SDK是判断的ON_START时收到的帧，此时应用可能才启动，还处于跳转动画阶段*/ANIMATION_DURATION);
    }

    private void resumeApp(boolean forceWhenAppStarted) {
        if (mIsStartCast && (mLastResumeAppId != mAppId || forceWhenAppStarted)) {
            mLastResumeAppId = mAppId;
            UCarCastActivityManager.getInstance().setAppInvoking(mAppId);
            UCarAdapter.getInstance().resumeApp(mDeviceId, mAppId);
        }
    }

    public int getAppId() {
        return mAppId;
    }

    public UCarCommon.AppCategory getAppCategory() {
        return mAppCategory;
    }

    public void closeByRemote() {
        mDestroyByRemote = true;
        finishAndRemoveTask();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(getTag(), "onDestroy");
        mHandler.removeCallbacksAndMessages(null);
        if (!mDestroyByRemote && mAppId != -1) {
            UCarAdapter.getInstance().stopApp(mDeviceId, mAppId);
        }
        if (mSurfaceView != null) {
            if (mSurfaceView.getHolder() != null) {
                mSurfaceView.getHolder().removeCallback(mSurfaceHolderCallback);
            }
        }
    }

    @Override
    public void onBackPressed() {
        //super.onBackPressed();
    }

    // 厂家需要通过其系统支持的方式获取方向盘按键事件
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Log.i(getTag(), "onKeyDown: " + event.toString());
        UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN,
                UCarCommon.KeyCodeType.fromInt(event.getKeyCode()), event.getMetaState());
        return super.onKeyDown(keyCode, event);
    }

    // 厂家需要通过其系统支持的方式获取方向盘按键事件
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        Log.i(getTag(), "onKeyUp: " + event.toString() + ", event action: " + event.getAction() + ". event key code: " + event.getKeyCode());
        UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP,
                UCarCommon.KeyCodeType.fromInt(event.getKeyCode()), event.getMetaState());
        return super.onKeyUp(keyCode, event);
    }
}
