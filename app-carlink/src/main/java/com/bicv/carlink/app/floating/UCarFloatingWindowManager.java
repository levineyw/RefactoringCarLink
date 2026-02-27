package com.bicv.carlink.app.floating;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.OrientationEventListener;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.lifecycle.Lifecycle;

import com.ucar.vehiclesdk.ISurfaceView;
import com.ucar.vehiclesdk.SurfaceProvider;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.ucar.vehiclesdk.UCarGLSurfaceView;
import com.ucar.vehiclesdk.UCarSurfaceView;
import com.bicv.carlink.R;
import com.bicv.carlink.UCarConstants;
import com.bicv.carlink.MainActivity;
import com.bicv.carlink.app.floating.bean.SelectInfo;
import com.bicv.carlink.sensor.CarSensorManager;
import com.bicv.carlink.util.AppCategoryUtil;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class UCarFloatingWindowManager {
    private static final String TAG = "UCarFloatingWindowManager";
    private static volatile UCarFloatingWindowManager sInstance = null;
    /**
     * 显示为全屏，这里的全屏指支持小窗切换的全屏
     */
    public static final int APP_SHOW_MODE_FULL_SCREEN = 0;
    /**
     * 显示为小窗
     */
    public static final int APP_SHOW_MODE_FLOATING_WINDOW = 1;
    /**
     * 显示为最小态
     */
    public static final int APP_SHOW_MODE_MINIMIZE = 2;
    /**
     * 遵循原有显示逻辑，不做限制，调用方可自己决定显示为什么模式
     */
    public static final int APP_SHOW_MODE_DEFAULT = 3;
    /**
     * 限制保持原有显示模式不变
     */
    public static final int APP_SHOW_MODE_KEEP = 4;
    /**
     * 显示为手机悬浮图标，当应用被关闭时显示为该状态
     */
    public static final int APP_SHOW_MODE_MINIMIZE_PHONE = 5;

    private static final int UN_SET = -1;
    private static final float HEIGHT_FACTOR = 0.85f;
    private static final float DRAG_BAR_FACTOR = 0.15f;
    private static final float BUTTON_SIZE_FACTOR = 0.70f;
    private static final float BUTTON_MARGIN_FACTOR = 0.38f;
    private String mDeviceId;
    private boolean mIsStartCast;
    private int mAppId = UN_SET;
    private String mAppName;
    private byte[] mAppIcon;
    private final Context mContext;
    private final WindowManager mWindowManager;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    /**
     * 小窗渲染的SurfaceView接口
     * <p>性能方面</p>
     * <p>UCarSurfaceView > UCarGLSurfaceView >= UCarTextureView</p>
     * <p>延迟方面</p>
     * <p>UCarSurfaceView >= UCarGLSurfaceView > UCarTextureView</p>
     * <p>兼容性上（仅仅针对小窗）</p>
     * <p>UCarTextureView >= UCarGLSurfaceView > UCarSurfaceView(安卓系统版本必须大于等于Android10)
     * 由于UCarSurfaceView在实现小窗上采取的是反射系统非SDK接口，当安卓系统版本小于Android10时将无法工作，请结合实际进行选择</p>
     */
    private final ISurfaceView mSurfaceView;
    private OrientationEventListener mOrientationEventListener;
    private UCarCommon.MusicInfo mLastMusicInfo;
    private UCarCommon.NavigationInfo mLastNavigationInfo;
    private int mExpectedDisplayWidth;
    private int mExpectedDisplayHeight;
    private int mActionBarHeight;
    private int mActionButtonSize;
    private int mActionButtonMargin;
    private boolean mIsPortrait = false;
    private boolean mPendingSurfaceActivityCreated = false;
    private boolean mPendingHideFullscreenWindow = false;
    private boolean mIsAllowedSwitchMode = true;
    private UCarCommon.DisplayMode mDisplayMode;
    private final UCarFloatingWindow mFloatingWindow;
    private final UCarCapsuleWindow mCapsuleWindow;
    private Runnable mDelayRemoveTransitionView;
    /**
     * 是否因为应用启动所以关闭最小态显示应用窗口
     */
    private boolean mIsCloseMinimizeForStartApp = false;
    /**
     * 是否暂停投屏退到后台了，此时应用为stop状态
     * 如果该值为true，在startCast后还必须调用resume后才能正常恢复投屏
     */
    private boolean mIsPauseCastToBackground = false;
    /**
     * 是否为镜像桌面小窗投屏
     */
    private boolean mIsMirrorLauncherWindowCast = false;
    private final View.OnClickListener mOnClickListener = v -> {
        final int id = v.getId();
        if (id == R.id.iv_surface_fullscreen) {
            changeRotation();
        } else if (id == R.id.iv_surface_minimize) {
            minimize();
        } else if (id == R.id.iv_surface_close
                || id == R.id.iv_capsule_close) {
            if (mIsMirrorLauncherWindowCast && !isPreOrShowingMinimize()) {
                minimize();
            } else {
                forceStop();
            }
        } else if (id == R.id.iv_surface_back) {
            UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_BACK, 0);
            mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_BACK, 0));
        } else if (id == R.id.iv_music_play_previous) {
            UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PREVIOUS, 0);
            mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PREVIOUS, 0));
        } else if (id == R.id.iv_music_play_next) {
            UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_NEXT, 0);
            mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_NEXT, 0));
        } else if (id == R.id.iv_music_play) {
            if (mLastMusicInfo != null && mLastMusicInfo.isPlaying()) {
                UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PAUSE, 0);
                mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PAUSE, 0));
            } else {
                UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PLAY, 0);
                mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PLAY, 0));
            }
        } else if (id == R.id.iv_surface_home) {
            UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN,
                    UCarCommon.KeyCodeType.KEY_CODE_MAIN, 0);
            mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP,
                    UCarCommon.KeyCodeType.KEY_CODE_MAIN, 0));
        }
    };

    private IShowEventListener mIShowEventListener;

    private static class ActivityInfo {
        WeakReference<UCarFullScreenSurfaceActivity> activityRef;
        Lifecycle.Event event;

        public ActivityInfo(UCarFullScreenSurfaceActivity activity, Lifecycle.Event event) {
            this.activityRef = new WeakReference<>(activity);
            this.event = event;
        }
    }

    private final List<ActivityInfo> mActivities = new ArrayList<>();

    private AppActionListener mAppActionListener;

    @SuppressLint("ClickableViewAccessibility")
    private UCarFloatingWindowManager(Context context) {
        mContext = context.getApplicationContext();
        mWindowManager = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
        LayoutInflater mLayoutInflater = LayoutInflater.from(mContext);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            mSurfaceView = new UCarSurfaceView(mContext);
        } else {
            mSurfaceView = new UCarGLSurfaceView(mContext);
        }
        SurfaceProvider.Callback mCallback = new SurfaceProvider.Callback() {
            @Override
            public void surfaceCreated(SurfaceProvider<?> surfaceWrapper) {
                Log.d(TAG, "surfaceCreated");
            }

            @Override
            public void surfaceChanged(SurfaceProvider<?> surfaceWrapper, int width, int height) {
                Log.i(TAG, "surfaceChanged, width:" + width + ", height:" + height);
                if (isPreOrShowingMinimize()) {
                    Log.i(TAG, "surfaceChanged, but current showing minimize, don't start cast");
                    return;
                }
                if (!startCast(surfaceWrapper, true)) {
                    Log.i(TAG, "SurfaceProvider or Surface is null or invalid");
                }
            }

            @Override
            public void surfaceDestroyed(SurfaceProvider<?> surfaceWrapper) {
                Log.d(TAG, "surfaceDestroyed");
                UCarAdapter.getInstance().pauseCast(false);
            }
        };
        mSurfaceView.registerCallback(mCallback);
        mSurfaceView.getView().setTag(UCarConstants.TAG_SURFACE_VIEW);
        mFloatingWindow = new UCarFloatingWindow(mContext, mWindowManager, mLayoutInflater, mSurfaceView,
                mOnClickListener, bitmap -> {
            mPendingHideFullscreenWindow = !isSurfaceActivityShown();
            startFullScreenActivity(mContext, mAppId, mAppName, mAppIcon, bitmap);
        }, runnable -> {
            mDelayRemoveTransitionView = () -> {
                runnable.run();
                mDelayRemoveTransitionView = null;
            };
        }, onRightEdge -> {
            getCapsuleWindow().preShowMinimize();
            UCarAdapter.getInstance().minimizeApp();
            getCapsuleWindow().showCapsule(onRightEdge, mAppId, mAppName, mAppIcon, mLastMusicInfo, mLastNavigationInfo);
        }, selectId -> {
            if (mAppActionListener != null) {
                mAppActionListener.onAppStart(selectId, true);
            }
        });
        mCapsuleWindow = new UCarCapsuleWindow(mContext, mWindowManager, mLayoutInflater, mOnClickListener,
                onRightEdge -> {
                    if (mIsCloseMinimizeForStartApp) {
                        mIsCloseMinimizeForStartApp = false;
                        showFloatingWindow();
                        return;
                    }
                    int startAppId;
                    /*
                     * 启动指定模式时如果模式未启动会启动模式launcher，如果已启动则会将当前模式中的当前页面直接显示到车机；
                     * 在镜像投屏时，车机最小化窗口后，可能会在手机侧直接打开其他应用，此处为保证从最小态恢复到镜像小窗时手机的内容不会改变，需要直接启动镜像模式；
                     * 镜像模式下最小态恢复为全屏应用，或者工作在其他模式时，始终都是打开最小化时的应用
                     */
                    if (getCapsuleWindow().isEmptyAppState()) {
                        startAppId = UCarAdapter.getInstance().getFusionWindowMode().getVirtualAppId();
                    } else if (mDisplayMode.isWindow() && UCarAdapter.getInstance().getFusionWindowMode().isSupportMirrorWindowCast()) {
                        startAppId = UCarAdapter.getInstance().getFusionWindowMode().getVirtualAppId();
                    } else {
                        startAppId = mAppId;
                    }
                    getFloatingWindow().updateDockSideIfNeeded(onRightEdge);
                    if (mAppActionListener != null) {
                        mAppActionListener.onAppStart(startAppId, mDisplayMode.isWindow());
                    }
                });
    }

    public interface IShowEventListener {
        void onExecuting();

        void onCompleted();
    }

    public static boolean isInitialized() {
        return sInstance != null;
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

    public synchronized void onActivityLifecycleChanged(UCarFullScreenSurfaceActivity activity, Lifecycle.Event event) {
        mActivities.removeIf(activityInfo -> {
            final UCarFullScreenSurfaceActivity surfaceActivity = activityInfo.activityRef.get();
            return surfaceActivity == null || surfaceActivity == activity;
        });
        if (event != Lifecycle.Event.ON_DESTROY) {
            mActivities.add(new ActivityInfo(activity, event));
        }
        if (!isCasting()) {
            mIsStartCast = false;
            pauseCastToBackground();
        } else if (event == Lifecycle.Event.ON_CREATE) {
            mPendingSurfaceActivityCreated = true;
        } else if (event == Lifecycle.Event.ON_RESUME) {
            //post之后才拿得到真实界面信息
            activity.findViewById(R.id.v_transition).post(() -> {
                if (mPendingSurfaceActivityCreated) {
                    onSurfaceActivityCreated(activity);
                    mPendingSurfaceActivityCreated = false;
                } else {
                    FrameLayout surfaceContainer = activity.findViewById(R.id.fl_surface_container);
                    addSurfaceView(mSurfaceView, surfaceContainer);
                    setFullScreenSurfaceContainerSize(activity);
                    requestLayout(activity.findViewById(R.id.cstl_surface_bar_container),
                            activity.findViewById(R.id.iv_surface_back),
                            activity.findViewById(R.id.iv_surface_fullscreen),
                            activity.findViewById(R.id.iv_surface_minimize),
                            activity.findViewById(R.id.iv_surface_close),
                            activity.findViewById(R.id.v_transition));
                }
                if (mPendingHideFullscreenWindow) {
                    mPendingHideFullscreenWindow = false;
                    View transition = activity.findViewById(R.id.v_transition);
                    mDelayRemoveTransitionView = () -> {
                        recycleDrawable(transition);
                        transition.setVisibility(View.GONE);
                        mDelayRemoveTransitionView = null;
                        getFloatingWindow().removeFloatingWindow(false);
                    };
                    mSurfaceView.getView().setVisibility(View.VISIBLE);
                    mSurfaceView.onResume();
                } else {
                    mSurfaceView.getView().setVisibility(View.VISIBLE);
                    mSurfaceView.onResume();
                    getFloatingWindow().removeFloatingWindow(false);
                    View transition = activity.findViewById(R.id.v_transition);
                    recycleDrawable(transition);
                    transition.setVisibility(View.GONE);
                }
                ImageView fullscreenView = activity.findViewById(R.id.iv_surface_fullscreen);
                boolean isEnabled = mIsAllowedSwitchMode;
                if (isEnabled) {
                    fullscreenView.setImageResource(R.drawable.ic_close_fullscreen_circle_white);
                } else {
                    fullscreenView.setImageResource(R.drawable.ic_close_fullscreen_circle_white_enabled_off);
                }
                fullscreenView.setEnabled(isEnabled);
                onAnimationEnd();
                resumeAppIfNeeded();
            });
        }
    }

    private synchronized void startFullScreenActivity(Context context,
                                                      int appId,
                                                      String appName,
                                                      byte[] appIcon,
                                                      Bitmap transitionBitmap) {
        Intent intent = new Intent(context, UCarFullScreenSurfaceActivity.class);
        intent.putExtra(UCarFullScreenSurfaceActivity.INTENT_KEY_APP_ID, appId);
        intent.putExtra(UCarFullScreenSurfaceActivity.INTENT_KEY_APP_NAME, appName);
        intent.putExtra(UCarFullScreenSurfaceActivity.INTENT_KEY_APP_ICON, appIcon);
        intent.putExtra(UCarFullScreenSurfaceActivity.INTENT_KEY_TRANSITION_BITMAP, transitionBitmap);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setPackage(context.getPackageName());
        context.startActivity(intent);
    }

    void onSurfaceActivityCreated(UCarFullScreenSurfaceActivity activity) {
        ConstraintLayout barContainer = activity.findViewById(R.id.cstl_surface_bar_container);
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) barContainer.getLayoutParams();
        lp.height = mActionBarHeight;

        View backView = activity.findViewById(R.id.iv_surface_back);
        lp = (ViewGroup.MarginLayoutParams) backView.getLayoutParams();
        lp.width = lp.height = mActionButtonSize;
        lp.leftMargin = mIsMirrorLauncherWindowCast ? mActionButtonMargin : mActionButtonSize;
        backView.setOnClickListener(mOnClickListener);

        ImageView fullscreenView = activity.findViewById(R.id.iv_surface_fullscreen);
        lp = (ViewGroup.MarginLayoutParams) fullscreenView.getLayoutParams();
        lp.width = lp.height = mActionButtonSize;
        lp.leftMargin = mActionButtonMargin;
        fullscreenView.setOnClickListener(mOnClickListener);

        View minimizeView = activity.findViewById(R.id.iv_surface_minimize);

        View homeView = activity.findViewById(R.id.iv_surface_home);
        if (mIsMirrorLauncherWindowCast) {
            lp = (ViewGroup.MarginLayoutParams) homeView.getLayoutParams();
            lp.width = lp.height = mActionButtonSize;
            lp.leftMargin = mActionButtonSize;
            homeView.setOnClickListener(mOnClickListener);
            homeView.setVisibility(View.VISIBLE);

            minimizeView.setVisibility(View.GONE);
        } else {
            lp = (ViewGroup.MarginLayoutParams) minimizeView.getLayoutParams();
            lp.width = lp.height = mActionButtonSize;
            lp.leftMargin = mActionButtonMargin;
            minimizeView.setOnClickListener(mOnClickListener);
            minimizeView.setVisibility(View.VISIBLE);

            homeView.setVisibility(View.GONE);
        }

        View closeView = activity.findViewById(R.id.iv_surface_close);
        lp = (ViewGroup.MarginLayoutParams) closeView.getLayoutParams();
        lp.width = lp.height = mActionButtonSize;
        lp.leftMargin = mActionButtonMargin;
        closeView.setOnClickListener(mOnClickListener);

        View transition = activity.findViewById(R.id.v_transition);
        Bitmap bitmap = activity.getIntent().getParcelableExtra(UCarFullScreenSurfaceActivity.INTENT_KEY_TRANSITION_BITMAP);
        if (bitmap != null && !bitmap.isRecycled()) {
            transition.setBackground(new BitmapDrawable(transition.getResources(), bitmap));
        } else {
            transition.setBackground(UCarFloatingWindow.BLACK_DRAWABLE);
        }
        transition.setVisibility(View.VISIBLE);
        setFullScreenSurfaceContainerSize(activity);
        requestLayout(barContainer, backView, fullscreenView, minimizeView, closeView, transition);
        FrameLayout surfaceContainer = activity.findViewById(R.id.fl_surface_container);
        addSurfaceView(mSurfaceView, surfaceContainer);
    }

    private void setFullScreenSurfaceContainerSize(Activity activity) {
        DisplayMetrics metrics = new DisplayMetrics();
        mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
        //由于竖屏存在旋转情况最终导致大小变化，所以这里需要获取最新的不可使用区域，只在全屏处使用
        //这里的width是当前手机方向的宽度，即原手机长度
        Rect displayFrame = new Rect();
        activity.getWindow().getDecorView().getWindowVisibleDisplayFrame(displayFrame);
        Size size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(true, mExpectedDisplayWidth, mExpectedDisplayHeight,
                metrics, metrics.widthPixels - displayFrame.width(),
                metrics.heightPixels - displayFrame.height() + mActionBarHeight);
        FrameLayout surfaceContainer = activity.findViewById(R.id.fl_surface_container);
        FrameLayout.LayoutParams surfaceContainerLayoutParams = (FrameLayout.LayoutParams) surfaceContainer.getLayoutParams();
        surfaceContainerLayoutParams.width = size.getWidth();
        surfaceContainerLayoutParams.height = size.getHeight();
        surfaceContainer.requestLayout();
    }

    private void requestLayout(View... viewList) {
        for (View view : viewList) {
            if (view != null) {
                view.requestLayout();
            }
        }
    }

    static void addSurfaceView(ISurfaceView surfaceView, ViewGroup viewGroup) {
        Log.d(TAG, "addSurfaceView");
        ViewParent parent = surfaceView.getView().getParent();
        if (parent instanceof ViewGroup) {
            if (parent != viewGroup) {
                ViewGroup group = (ViewGroup) parent;
                group.removeView(surfaceView.getView());
            } else {
                return;
            }
        }
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        viewGroup.addView(surfaceView.getView(), layoutParams);
    }

    public synchronized boolean isCasting() {
        if (!isSurfaceActivityShown()) {
            return getFloatingWindow().isShowing();
        }
        return true;
    }

    public synchronized boolean isSurfaceActivityShown() {
        for (ActivityInfo info : mActivities) {
            if (info.event == Lifecycle.Event.ON_CREATE
                    || info.event == Lifecycle.Event.ON_START
                    || info.event == Lifecycle.Event.ON_RESUME
                    || info.event == Lifecycle.Event.ON_PAUSE) {
                return true;
            }
        }
        return false;
    }

    private UCarCapsuleWindow getCapsuleWindow() {
        return mCapsuleWindow;
    }

    private UCarFloatingWindow getFloatingWindow() {
        return mFloatingWindow;
    }

    private void finishActivities() {
        for (ActivityInfo info : mActivities) {
            UCarFullScreenSurfaceActivity activity = info.activityRef.get();
            if (activity != null) {
                activity.finishAndRemoveTask();
            }
        }
    }

    public static void init(Context context) {
        if (sInstance == null) {
            synchronized (UCarFloatingWindowManager.class) {
                if (sInstance == null) {
                    sInstance = new UCarFloatingWindowManager(context);
                }
            }
        }
    }

    public static UCarFloatingWindowManager getInstance() {
        if (sInstance == null) {
            throw new IllegalStateException("instance is null.");
        }
        return sInstance;
    }

    public void setParams(DisplayMetrics metrics,
                          int horizontalSystemUISize,
                          int verticalSystemUISize,
                          float ratio,
                          IShowEventListener eventListener) {
        mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
        int width = Math.max(metrics.widthPixels, metrics.heightPixels);
        int height = Math.min(metrics.widthPixels, metrics.heightPixels);
        Size size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(false,
                (int) (Math.max(metrics.widthPixels, metrics.heightPixels) / ratio),
                Math.max(metrics.widthPixels, metrics.heightPixels),
                width - horizontalSystemUISize, height - verticalSystemUISize);
        mActionBarHeight = (int) (size.getWidth() * DRAG_BAR_FACTOR);
        mActionButtonSize = (int) (mActionBarHeight * BUTTON_SIZE_FACTOR);
        int dragBarHeight = (int) (mActionBarHeight * (1 - BUTTON_SIZE_FACTOR) / 5);
        mActionButtonMargin = (int) (mActionButtonSize * BUTTON_MARGIN_FACTOR);
        getFloatingWindow().setParams(horizontalSystemUISize, verticalSystemUISize, dragBarHeight,
                mActionBarHeight, mActionButtonSize, mActionButtonMargin);
        getCapsuleWindow().setParams(horizontalSystemUISize, verticalSystemUISize);
        mIShowEventListener = eventListener;
    }

    public void updateMusicInfo(UCarCommon.MusicInfo musicInfo) {
        mLastMusicInfo = musicInfo;
        getCapsuleWindow().updateCapsuleViews(mAppId, mAppName, mAppIcon, mLastMusicInfo, mLastNavigationInfo);
    }

    public void updateNavigationInfo(UCarCommon.NavigationInfo navigationInfo) {
        mLastNavigationInfo = navigationInfo;
        getCapsuleWindow().updateCapsuleViews(mAppId, mAppName, mAppIcon, mLastMusicInfo, mLastNavigationInfo);
    }

    private static class Event {
        UCarCommon.AppDetailInfo detailInfo;
        UCarCommon.AppState state;
        int expectedDisplayWidth;
        int expectedDisplayHeight;
        boolean isDefaultOrientation;
        boolean isAllowedSwitchMode;
        UCarCommon.DisplayMode displayMode;

        public Event(UCarCommon.AppDetailInfo detailInfo,
                     UCarCommon.AppState state,
                     int expectedDisplayWidth,
                     int expectedDisplayHeight,
                     boolean isDefaultOrientation,
                     UCarCommon.DisplayMode displayMode,
                     boolean isAllowedSwitchMode) {
            this.detailInfo = detailInfo;
            this.state = state;
            this.expectedDisplayWidth = expectedDisplayWidth;
            this.expectedDisplayHeight = expectedDisplayHeight;
            this.isDefaultOrientation = isDefaultOrientation;
            this.isAllowedSwitchMode = isAllowedSwitchMode;
            this.displayMode = displayMode;
        }
    }

    private final LinkedList<Event> mEventLoop = new LinkedList<>();

    public void show(String deviceId,
                     UCarCommon.AppDetailInfo detailInfo,
                     UCarCommon.AppState state,
                     int expectedDisplayWidth,
                     int expectedDisplayHeight,
                     boolean isDefaultOrientation,
                     UCarCommon.DisplayMode displayMode,
                     boolean isAllowedSwitchMode) {
        Log.d(TAG, "show: " + detailInfo.getGeneraIInfo().getLabel() + ", " + detailInfo.getGeneraIInfo().getAppId());
        mDeviceId = deviceId;
        //回调STARTED后即应用已启动，此时应用不再处于后台
        if (state == UCarCommon.AppState.STARTED) {
            mIsPauseCastToBackground = false;
        }
        mEventLoop.add(new Event(detailInfo, state, expectedDisplayWidth, expectedDisplayHeight, isDefaultOrientation, displayMode, isAllowedSwitchMode));
        if (mEventLoop.size() == 1) {
            executeEvent();
        }
    }

    private void executeEvent() {
        Log.d(TAG, "executeEvent. loop size: " + mEventLoop.size());
        if (mEventLoop.isEmpty()) {
            return;
        }
        if (mIShowEventListener != null) {
            mIShowEventListener.onExecuting();
        }
        Event event = mEventLoop.getFirst();
        int showMode;
        int appId = event.detailInfo.getGeneraIInfo().getAppId();
        getFloatingWindow().setSelectMode(UCarAdapter.getInstance().getFusionWindowMode().getVirtualAppId());
        if (event.detailInfo.getGeneraIInfo().getCategory() == null) {
            Log.w(TAG, "showAppCast not find app: " + appId + ", default show");
            showMode = APP_SHOW_MODE_DEFAULT;
        } else {
            showMode = AppCategoryUtil.getAppShowModeFromGear(event.detailInfo.getGeneraIInfo().getCategory(), CarSensorManager.getInstance().isGearP());
        }
        if (showMode == APP_SHOW_MODE_DEFAULT) {
            showMode = APP_SHOW_MODE_FLOATING_WINDOW;
        }
        Log.d(TAG, "showAppCast appId: " + appId + ", showMode: " + showMode);
        switch (showMode) {
            case APP_SHOW_MODE_MINIMIZE:
                show(event, true);
                break;
            case APP_SHOW_MODE_FLOATING_WINDOW:
            case APP_SHOW_MODE_FULL_SCREEN:
                show(event, false);
                break;
            default:
                Log.e(TAG, "showAppCast showMode exception, temporary show as floating window, appId: " + appId + ", showMode: " + showMode);
                show(event, false);
                break;
        }
    }

    void onAnimationStart() {
        Log.d(TAG, "onAnimationStart. loop size: " + mEventLoop.size());
        if (mIShowEventListener != null) {
            mIShowEventListener.onExecuting();
        }
    }

    void onAnimationEnd() {
        Log.d(TAG, "onAnimationEnd. loop size: " + mEventLoop.size());
        if (mIShowEventListener != null) {
            mIShowEventListener.onCompleted();
        }
        if (mEventLoop.isEmpty()) {
            return;
        }
        Event event = mEventLoop.getFirst();
        if (event.detailInfo.getGeneraIInfo().getAppId() == mAppId) {
            mEventLoop.removeFirst();
            executeEvent();
        }
    }

    private void show(Event event, boolean isShowMinimize) {
        Log.d(TAG, "show: appName: " + event.detailInfo.getGeneraIInfo().getLabel() + ", width: " + event.expectedDisplayWidth
                + ", height: " + event.expectedDisplayHeight
                + ", isDefaultOrientation: " + event.isDefaultOrientation
                + ", displayMode: " + event.displayMode
                + ", state: " + event.state
                + ", isShowMinimize: " + isShowMinimize);
        mAppId = event.detailInfo.getGeneraIInfo().getAppId();
        mAppName = event.detailInfo.getGeneraIInfo().getLabel();
        mAppIcon = event.detailInfo.getIcon();
        mExpectedDisplayWidth = event.expectedDisplayWidth;
        mExpectedDisplayHeight = event.expectedDisplayHeight;
        mDisplayMode = event.displayMode;
        mIsAllowedSwitchMode = event.isAllowedSwitchMode;
        registerOrientationListener();
        if (event.state == UCarCommon.AppState.RESUMED) {
            if (mDelayRemoveTransitionView != null) {
                mDelayRemoveTransitionView.run();
            }
        }
        if (isShowMinimize) {
            if (getCapsuleWindow().isShowing()) {
                getCapsuleWindow().updateCapsuleViews(mAppId, mAppName, mAppIcon, mLastMusicInfo, mLastNavigationInfo);
                onAnimationEnd();
                return;
            }
            getFloatingWindow().shrinkToCapsule(mExpectedDisplayWidth, mExpectedDisplayHeight);
            finishActivities();
            return;
        }
        if (startFullScreenActivityIfNeeded()) {
            return;
        }
        if (getCapsuleWindow().isShowing()) {
            mIsCloseMinimizeForStartApp = true;
            getCapsuleWindow().closeCapsule();
        } else {
            showFloatingWindow();
            if (mDisplayMode.isWindow()) {
                finishActivities();
            }
        }
    }

    public void setModeList(List<SelectInfo> selectInfoList, int defaultSelectedId) {
        mIsMirrorLauncherWindowCast = !selectInfoList.isEmpty();
        getFloatingWindow().setModeList(selectInfoList, defaultSelectedId);
    }

    private void showFloatingWindow() {
        getFloatingWindow().show(mDisplayMode, mExpectedDisplayWidth, mExpectedDisplayHeight, mIsAllowedSwitchMode);
    }

    private boolean startFullScreenActivityIfNeeded() {
        if (isSurfaceActivityShown() && mDisplayMode == UCarCommon.DisplayMode.LANDSCAPE_FULLSCREEN) {
            getFloatingWindow().removeFloatingWindow(false);
            startFullScreenActivity(mContext, mAppId, mAppName, mAppIcon, null);
            return true;
        }
        return false;
    }

    private boolean resumeAppIfNeeded() {
        if (mIsPauseCastToBackground) {
            mIsPauseCastToBackground = false;
            return UCarAdapter.getInstance().resumeApp(mDeviceId, mAppId);
        }
        return false;
    }

    private void registerOrientationListener() {
        if (mOrientationEventListener == null) {
            mOrientationEventListener = new OrientationEventListener(mContext.getApplicationContext()) {
                @Override
                public void onOrientationChanged(int orientation) {
                    handleCarOrientationChanged(orientation);
                }
            };
            DisplayMetrics metrics = new DisplayMetrics();
            mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
            mIsPortrait = metrics.heightPixels > metrics.widthPixels;
            if (mOrientationEventListener.canDetectOrientation()) {
                mOrientationEventListener.enable();
            }
        }
    }

    public void hide() {
        Log.d(TAG, "hide");
        if (mIsStartCast) {
            pauseCastToBackground();
        }
        mEventLoop.clear();
        if (mIShowEventListener != null) {
            mIShowEventListener.onCompleted();
        }
        finishActivities();
        mAppId = UN_SET;
        mIsStartCast = false;
        getFloatingWindow().removeFloatingWindow(true);
        getCapsuleWindow().closeCapsule(false);
        if (mOrientationEventListener != null) {
            mOrientationEventListener.disable();
            mOrientationEventListener = null;
        }
    }

    static Size calcSurfaceWidthAndHeight(boolean fullSize, int expectWidth, int expectHeight,
                                          DisplayMetrics metrics, int horizontalExcludeSize, int verticalExcludeSize) {
        int displayWidth = Math.max(metrics.widthPixels, metrics.heightPixels) - horizontalExcludeSize;
        int displayHeight = Math.min(metrics.widthPixels, metrics.heightPixels) - verticalExcludeSize;
        return calcSurfaceWidthAndHeight(fullSize, expectWidth, expectHeight, displayWidth, displayHeight);
    }

    static Size calcSurfaceWidthAndHeight(boolean fullSize, int expectWidth, int expectHeight,
                                          int displayWidth, int displayHeight) {
        Log.d(TAG, "calcSurfaceWidthAndHeight: fullSize: " + fullSize + ", width: " + expectWidth + ", height: " + expectHeight
                + ", displayWidth: " + displayWidth + ", displayHeight: " + displayWidth);
        int expectedWidth;
        int expectedHeight = expectHeight;
        float videoRatio = expectWidth * 1f / expectHeight;
        int canUsedHeight = fullSize ? displayHeight : (int) (displayHeight * HEIGHT_FACTOR);
        expectedWidth = Math.round(videoRatio * expectedHeight);
        if (expectedHeight != canUsedHeight) {
            expectedWidth = Math.round(((float) canUsedHeight / expectedHeight) * expectedWidth);
            expectedHeight = canUsedHeight;
        }
        if (expectedWidth > displayWidth) {
            expectedWidth = displayWidth;
            expectedHeight = Math.round(displayWidth / videoRatio);
        }
        Log.d(TAG, "calcSurfaceWidthAndHeight: width: " + expectedWidth + ", height: " + expectedHeight);
        return new Size(expectedWidth, expectedHeight);
    }

    static void recycleDrawable(View view) {
        Log.d(TAG, "recycleDrawable");
        Drawable drawable = view.getBackground();
        if (drawable instanceof BitmapDrawable) {
            view.setBackground(null);
            final BitmapDrawable bitmapDrawable = (BitmapDrawable) drawable;
            final Bitmap bitmap = bitmapDrawable.getBitmap();
            if (bitmap != null && !bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
        if (view instanceof ImageView) {
            drawable = ((ImageView) view).getDrawable();
            if (drawable instanceof BitmapDrawable) {
                ((ImageView) view).setImageDrawable(null);
                final BitmapDrawable bitmapDrawable = (BitmapDrawable) drawable;
                final Bitmap bitmap = bitmapDrawable.getBitmap();
                if (bitmap != null && !bitmap.isRecycled()) {
                    bitmap.recycle();
                }
            }
        }
    }

    private void handleCarOrientationChanged(int orientation) {
        if (orientation == OrientationEventListener.ORIENTATION_UNKNOWN) return;
        DisplayMetrics metrics = new DisplayMetrics();
        mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
        boolean isPortrait = metrics.heightPixels > metrics.widthPixels;
        if (mIsPortrait != isPortrait) {
            getFloatingWindow().handleRotationChanged();
            getCapsuleWindow().handleRotationChanged();
        }
        mIsPortrait = isPortrait;
    }

    private boolean startCast(SurfaceProvider<?> surfaceWrapper, boolean isForceStartCast) {
        if (!mIsStartCast || isForceStartCast) {
            UCarAdapter.getInstance().startCast(surfaceWrapper, mSurfaceView.getWidth(), mSurfaceView.getHeight(),
                    () -> {
                        //如果执行了resume，应该在resume回调时移除遮罩，以确保应用已启动，未执行resume则视为应用已启动，直接移除遮罩
                        if (!resumeAppIfNeeded()) {
                            if (mDelayRemoveTransitionView != null) {
                                mDelayRemoveTransitionView.run();
                            }
                        }
                    });
            mIsStartCast = true;
        }
        return true;
    }

    private void minimize() {
        minimize(false);
    }

    private void minimize(boolean isEmptyAppState) {
        if (!mEventLoop.isEmpty()) {
            Log.w(TAG, "can not execute minimize when event loop not empty.");
            return;
        }
        getCapsuleWindow().setEmptyAppState(isEmptyAppState);
        if (getFloatingWindow().isAnimating()) {
            Log.w(TAG, "can not execute minimize when floating window is animating.");
            return;
        }
        getCapsuleWindow().preShowMinimize();
        getFloatingWindow().shrinkToCapsule(mExpectedDisplayWidth, mExpectedDisplayHeight);
        finishActivities();
    }

    private void forceStop() {
        pauseCastToBackground();
        UCarAdapter.getInstance().stopApp(mDeviceId, mAppId);
    }

    private void pauseCastToBackground() {
        if (mIsPauseCastToBackground) {
            return;
        }
        UCarAdapter.getInstance().pauseCast();
        mIsPauseCastToBackground = true;
        mIsStartCast = false;
    }

    private void changeRotation() {
        if (isUnShowApp()) {
            return;
        }
        UCarAdapter.getInstance().changeAppDisplayMode(mDeviceId, mAppId);
    }

    /**
     * 切换应用显示模式
     *
     * @param switchShowMode 要切换的显示模式，值为{@link #APP_SHOW_MODE_FULL_SCREEN},
     *                       {@link #APP_SHOW_MODE_FLOATING_WINDOW}, {@link #APP_SHOW_MODE_MINIMIZE},
     *                       {@link #APP_SHOW_MODE_MINIMIZE_PHONE}
     */
    public void switchShowMode(int switchShowMode) {
        if (isUnShowApp()) {
            return;
        }
        int currentShowMode = getAppShowMode();
        if (switchShowMode == currentShowMode) {
            return;
        }
        Log.d(TAG, "switchShowMode currentShowMode: " + currentShowMode + ", switchShowMode: " + switchShowMode);
        switch (switchShowMode) {
            case APP_SHOW_MODE_FULL_SCREEN:
                if (currentShowMode == APP_SHOW_MODE_MINIMIZE) {
                    getCapsuleWindow().closeCapsule();
                } else if (currentShowMode == APP_SHOW_MODE_FLOATING_WINDOW) {
                    changeRotation();
                }
                break;
            case APP_SHOW_MODE_FLOATING_WINDOW:
                if (currentShowMode == APP_SHOW_MODE_MINIMIZE) {
                    getCapsuleWindow().closeCapsule();
                } else if (currentShowMode == APP_SHOW_MODE_FULL_SCREEN) {
                    changeRotation();
                }
                break;
            case APP_SHOW_MODE_MINIMIZE:
                if (currentShowMode == APP_SHOW_MODE_FLOATING_WINDOW
                        || currentShowMode == APP_SHOW_MODE_FULL_SCREEN) {
                    minimize();
                }
                break;
            case APP_SHOW_MODE_MINIMIZE_PHONE:
                if (currentShowMode == APP_SHOW_MODE_FLOATING_WINDOW
                        || currentShowMode == APP_SHOW_MODE_FULL_SCREEN) {
                    minimize(true);
                } else if (currentShowMode == APP_SHOW_MODE_MINIMIZE) {
                    getCapsuleWindow().setEmptyAppState(true);
                    getCapsuleWindow().showCapsule(mAppId, mAppName, mAppIcon, mLastMusicInfo, mLastNavigationInfo);
                }
                break;
            default:
                Log.d(TAG, "switchShowMode showMode exception, no switch: " + switchShowMode);
                break;
        }
    }

    /**
     * 当前是否没有应用在显示
     *
     * @return true则没有应用在显示
     */
    public boolean isUnShowApp() {
        return mAppId == UN_SET;
    }

    /**
     * 获取当前正在显示的应用id
     *
     * @return 应用id，未显示应用返回{@link #UN_SET}
     */
    public int getShowAppId() {
        return mAppId;
    }

    /**
     * 获取应用当前显示模式
     *
     * @return 应用当前显示模式, 值为{@link #APP_SHOW_MODE_FULL_SCREEN},
     * {@link #APP_SHOW_MODE_FLOATING_WINDOW}, {@link #APP_SHOW_MODE_MINIMIZE}, {@link #APP_SHOW_MODE_MINIMIZE_PHONE},
     * {@link #APP_SHOW_MODE_DEFAULT}, 没有应用正在显示时返回{@link #APP_SHOW_MODE_DEFAULT}
     */
    public int getAppShowMode() {
        if (getCapsuleWindow().isShowing()) {
            if (getCapsuleWindow().isEmptyAppState()) {
                return APP_SHOW_MODE_MINIMIZE_PHONE;
            }
            return APP_SHOW_MODE_MINIMIZE;
        } else if (isSurfaceActivityShown()) {
            return APP_SHOW_MODE_FULL_SCREEN;
        } else if (getFloatingWindow().isShowing()) {
            return APP_SHOW_MODE_FLOATING_WINDOW;
        } else {
            return APP_SHOW_MODE_DEFAULT;
        }
    }

    /**
     * 是否显示了最小态或者在准备显示最小态的过程中
     */
    public boolean isPreOrShowingMinimize() {
        return getAppShowMode() == APP_SHOW_MODE_MINIMIZE || getAppShowMode() == APP_SHOW_MODE_MINIMIZE_PHONE || getCapsuleWindow().isPreShowMinimize();
    }

    /**
     * 设置应用显示模式切换拦截
     *
     * @param showModeSwitchIntercept 应用显示模式切换拦截器
     */
    public void setShowModeSwitchIntercept(ShowModeSwitchInterceptor showModeSwitchIntercept) {
        getCapsuleWindow().setShowModeSwitchIntercept(showModeSwitchIntercept);
    }


    public void setAppActionListener(AppActionListener appActionListener) {
        this.mAppActionListener = appActionListener;
    }

    public interface ShowModeSwitchInterceptor {
        /**
         * 是否允许最小态切换其他状态
         *
         * @param appId 切换的应用id
         * @return 是否允许切换
         */
        boolean onMinimizeSwitch(int appId);
    }

    public interface AppActionListener {
        /**
         * 希望启动应用
         *
         * @param appId           应用id
         * @param isStartInWindow 是否以小窗启动
         */
        void onAppStart(int appId, boolean isStartInWindow);
    }
}
