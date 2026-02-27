package com.bicv.carlink;

import static com.ucar.vehiclesdk.UCarConnectState.ConnectType.CONNECT_TYPE_WIFI_P2P;
import static com.ucar.vehiclesdk.UCarConnectState.ConnectType.CONNECT_TYPE_WIFI_SOFT_AP;
import static com.ucar.vehiclesdk.UCarConnectState.DISCONNECT_BY_USER;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_BACK_TO_FOREGROUND;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CAST_CONNECTED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CAST_DISCONNECTED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CONNECTED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CONNECT_FAILED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_DISCONNECT;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_GO_TO_HOME;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.ucar.vehiclesdk.ICameraInfoListener;
import com.ucar.vehiclesdk.ICarAudioRecorderListener;
import com.ucar.vehiclesdk.ICarConnectListener;
import com.ucar.vehiclesdk.ICarInitCallback;
import com.ucar.vehiclesdk.IPhoneDataListener;
import com.ucar.vehiclesdk.ISensorControlListener;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.ucar.vehiclesdk.UCarConfig;
import com.ucar.vehiclesdk.camera.AbstractCamera;
import com.ucar.vehiclesdk.common.UCarNotification;
import com.bicv.carlink.CarBt.CarBtConnector;
import com.bicv.carlink.CarBt.CarBtInfo;
import com.bicv.carlink.app.UCarAppListFragment;
import com.bicv.carlink.app.UCarDrawerFragment;
import com.bicv.carlink.app.UCarGuideFragment;
import com.bicv.carlink.app.floating.UCarFloatingWindowManager;
import com.bicv.carlink.app.floating.bean.SelectInfo;
import com.bicv.carlink.app.multi.UCarCastActivityManager;
import com.bicv.carlink.app.single.UCarSurfaceFragment;
import com.bicv.carlink.notification.CarNotificationManager;
import com.bicv.carlink.record.CustomAudioRecordListener;
import com.bicv.carlink.sensor.CarSensorManager;
import com.bicv.carlink.util.AppCategoryUtil;
import com.bicv.carlink.util.TransTool;
import com.bicv.carlink.util.UCarAlertUtil;
import com.bicv.carlink.widget.UCarAlertView;
import com.bicv.carlink.widget.UCarCallWindow;
import com.bicv.carlink.widget.UCarDebugPanelWindow;
import com.bicv.carlink.widget.UCarDrawerLayout;
import com.bicv.carlink.widget.UCarIntentNotificationWindow;
import com.bicv.carlink.widget.UCarInterceptTouchLayout;
import com.bicv.carlink.widget.UCarNaviNotificationWindow;
import com.bicv.carlink.widget.UCarProgressBar;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

public class MainActivity extends PermissionsReqActivity {
    private static final String TAG = MainActivity.class.getSimpleName();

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

    private static final int ALIGNMENT = 16;
    private static final int CAR_ID_SIZE = 6;
    private static final int PROCESS_0 = 0;
    private static final int PROCESS_COMPLETE = 100;

    private static final String CAR_ID_PREFS = "car_id_prefs";
    private static final String CAR_ID_KEY = "car_id_key";
    private static final String CAMERA_ID = "1";
    private static final String CAMERA_NAME = "Car_Camera_1";

    private static final String TAG_SURFACE_FRAGMENT = "SurfaceFragment";
    private static final String TAG_GUIDE_FRAGMENT = "GuideFragment";
    private static final String TAG_APP_LIST_FRAGMENT = "AppListFragment";
    private static final String TAG_DRAWER_FRAGMENT = "DrawerFragment";

    private static final int APP_DETAIL_PAGE_SIZE_LIMIT = 20;
    private static final long START_APP_TIMEOUT = 3000;

    private static boolean sIsServiceInitialized = false;
    private UCarConfig mUCarConfig;
    private UCarProgressBar mProgress;
    private FrameLayout mRootLayout;
    private UCarDrawerLayout mDrawerLayout;
    private volatile boolean mIsCastSucceed = false;

    private int mFullDisplayWidth;
    private int mOriginalFullDisplayWidth;
    private int mFullDisplayHeight;
    private int mOriginalFullDisplayHeight;
    private int mExpectedDisplayWidth;
    private int mExpectedDisplayHeight;
    private int mDisplayDensityDpi;

    private ICarConnectListener mConnectCallback;
    private IPhoneDataListener mPhoneDataCallback;
    private ISensorControlListener mSensorControlListener;
    private ICameraInfoListener mCameraInfoCallback;
    private ICarAudioRecorderListener mAudioRecorderListener;
    private CarNotificationManager.CarNotificationListener mCarNotificationListener;
    private CarSensorManager.CarSensorListener mCarSensorListener;
    private UCarCommon.PhoneStateInfo mPhoneStateInfo = new UCarCommon.PhoneStateInfo();
    private UCarAlertView mDialog;
    private UCarAlertView mWorkModeErrorDialog;
    private boolean mIsActivityOnForeground = false;
    //是否工作在普通投屏模式
    private boolean mIsWorkInNormalCast = false;
    //是否工作在融合小窗投屏模式
    private boolean mIsWorkInFusionWindowCast = false;
    /**
     * 是否工作在镜像桌面小窗投屏模式
     */
    private boolean mIsWorkInMirrorLauncherWindowCast = false;

    private String mDeviceId;
    private final ArrayList<UCarCommon.AppDetailInfo> mRemoteApps = new ArrayList<>();
    private UCarCallWindow mCallWindow;
    private UCarIntentNotificationWindow mIntentNotificationWindow;
    private UCarNaviNotificationWindow mNaviNotificationWindow;
    private final Object mLock = new Object();
    private final ExecutorService mService = Executors.newSingleThreadExecutor();
    private CarBtConnector mCarBtConnector;
    private String mMusicPackageLabel;
    private String mPrimaryHint;
    private int mMusicAppId = 0;
    private final Random mRandom = new Random();

    // ---------------------------模拟器相关代码----------------------------------
    private static final int CLICK_COUNT_OF_SHOW_EMULATOR_DIALOG = 3;
    private static final int CLICK_INTERVAL_OF_SHOW_EMULATOR_DIALOG = 550;
    private static final int DELAY_TIME_MS = 250;
    private static final int HIDE_KEYBOARD_TIME_MS = 400;
    private static final int WAIT_DISCONNECT_TIME_MS = 1500;
    private static final int FUSION_WINDOW_MODE_NORMAL = 0;
    private static final int FUSION_WINDOW_MODE_MIRROR = 1;
    private static final int FUSION_WINDOW_MODE_CUSTOM = 2;
    private boolean mConfigure = false;
    private int mExpectedDisplayWidthByUser = 0;
    private int mExpectedDisplayHeightByUser = 0;
    private int mExpectedDpiByUser = 0;
    private int mRealDpiByUser = 0;
    private int mExpectedFpsByUser = DISPLAY_FPS;
    private boolean mIsSupportHevc = false;
    private boolean mIsSupportAppFusion = true;
    private boolean mIsSupportAppFusionMultiTask = false;
    private boolean mIsSupportFusionWindow = true;
    private int mFusionWindowMode = FUSION_WINDOW_MODE_MIRROR;
    private boolean mIsSupportShareNetwork = true;
    private boolean mIsSupportApConnect = true;
    private boolean mIsSupportPOINavi = true;
    private boolean mIsLandscape = true;
    private boolean mIsShowDebugPanel = true;
    private boolean mIsDecodeOptimization = false;
    private int[] mAllowed5GChannels = DEFAULT_ALLOWED_5G_CHANNELS; //车机支持的5G信道;
    private int mOriginalVisibility = 0;
    private int mOrientation;
    private UCarAlertView mEmulatorDialog;
    private boolean mIsAddLayoutChangedListener = false;
    private String mPendingDeviceMac;
    private final List<CarBtInfo> mBtDevices = new ArrayList<>();
    private volatile boolean mIsDisconnectByConnectExpectPhone = false;
    /**
     * 是否需要启动默认的小窗，仅刚连接成功时需要启动
     */
    private boolean isNeedStartDefaultWindow = false;
    private final Object mWaitDisconnectLock = new Object();
    private final Runnable mDelayRemoveRunnable = new Runnable() {
        @Override
        public void run() {
            if (mIsAddLayoutChangedListener) {
                mIsAddLayoutChangedListener = false;
                if (!sIsServiceInitialized) {
                    initUCarSDK();
                }
                mRootLayout.removeOnLayoutChangeListener(mOnLayoutChangeListener);
            }
        }
    };

    private final View.OnLayoutChangeListener mOnLayoutChangeListener = new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                   int oldLeft, int oldTop, int oldRight, int oldBottom) {
            mHandler.removeCallbacks(mDelayRemoveRunnable);
            mHandler.postDelayed(mDelayRemoveRunnable, DELAY_TIME_MS);
        }
    };

    private boolean mInterceptingAppStart = false;
    private final Runnable mDelayContinueDispatchTouchRunnable = new Runnable() {
        @Override
        public void run() {
            interceptTouchForAppStart(false);
        }
    };

    private void initCarBtConnector() {
        if (mCarBtConnector == null) {
            mCarBtConnector = new CarBtConnector(MainActivity.this, (state, address) -> {
                for (CarBtInfo info : mBtDevices) {
                    if (state == CarBtConnector.STATE_BLUETOOTH_STATE_ON
                            || state == CarBtConnector.STATE_BLUETOOTH_STATE_TURNING_ON
                            || state == CarBtConnector.STATE_BLUETOOTH_DISCOVER_STARTED) {
                        if (TextUtils.equals(info.getDeviceMac(), mPendingDeviceMac)) {
                            info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_FINDING);
                        } else {
                            info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_DISCONNECT);
                        }
                    } else if (state == CarBtConnector.STATE_BLUETOOTH_DISCOVER_FINISHED) {
                        if (TextUtils.equals(info.getDeviceMac(), mPendingDeviceMac)) {
                            if (info.getBluetoothConnectState() == CarBtInfo.BLUETOOTH_CONNECT_STATE_FINDING) {
                                info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_DISCONNECT);
                            }
                        }
                    } else if (state == CarBtConnector.STATE_BLUETOOTH_STATE_OFF
                            || state == CarBtConnector.STATE_BLUETOOTH_STATE_TURNING_OFF) {
                        info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_DISCONNECT);
                    } else if (state == CarBtConnector.STATE_BLUETOOTH_HFP_CONNECTING) {
                        if (TextUtils.equals(info.getDeviceMac(), address)) {
                            info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_CONNECTING);
                        }
                    } else if (state == CarBtConnector.STATE_BLUETOOTH_HFP_CONNECTED) {
                        if (TextUtils.equals(info.getDeviceMac(), address)) {
                            info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_CONNECTED);
                        }
                        if (TextUtils.equals(info.getDeviceMac(), mPendingDeviceMac)
                                && !UCarAdapter.getInstance().isConnectedMDevice(info.getDeviceMac())) {
                            info.setCarlinkConnectState(CarBtInfo.CARLINK_CONNECT_STATE_START_ADV);
                            runOnAsyncThread(() -> startExpectAdvertise(info.getDeviceMac()));
                        }
                    } else if (state == CarBtConnector.STATE_BLUETOOTH_HFP_DISCONNECTED
                            || state == CarBtConnector.STATE_BLUETOOTH_DISCONNECTED) {
                        if (TextUtils.equals(info.getDeviceMac(), address)) {
                            if (info.getBluetoothConnectState() != CarBtInfo.BLUETOOTH_CONNECT_STATE_FINDING) {
                                info.setBluetoothConnectState(CarBtInfo.BLUETOOTH_CONNECT_STATE_DISCONNECT);
                            }
                        }
                    }
                }
                updateDrawerConnectionState();
            });
        }
    }

    private void initCarBtDevices() {
        Log.d(TAG, "initCarBtDevices");
        if (mCarBtConnector != null) {
            mCarBtConnector.runOnAsyncThread(() -> {
                List<CarBtInfo> list = new ArrayList<>();
                List<BluetoothDevice> devices = mCarBtConnector.getCarlinkBondedDevice();
                if (devices != null && !devices.isEmpty()) {
                    List<BluetoothDevice> hfpDevices = mCarBtConnector.getConnectedBluetoothHeadSetDevices();
                    for (BluetoothDevice device : devices) {
                        int btState = CarBtInfo.BLUETOOTH_CONNECT_STATE_DISCONNECT;
                        if (hfpDevices != null) {
                            for (BluetoothDevice it : hfpDevices) {
                                if (TextUtils.equals(it.getAddress(), device.getAddress())) {
                                    btState = CarBtInfo.BLUETOOTH_CONNECT_STATE_CONNECTED;
                                    break;
                                }
                            }
                        }
                        int carlinkState = CarBtInfo.CARLINK_CONNECT_STATE_DISCONNECT;
                        if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                            carlinkState = CarBtInfo.CARLINK_CONNECT_STATE_CONNECTED;
                        }
                        list.add(new CarBtInfo(device.getName(), device.getAddress(), carlinkState, btState));
                    }
                }
                runOnUiThread(() -> {
                    mBtDevices.clear();
                    mBtDevices.addAll(list);
                    updateDrawerConnectionState();
                });
            });
        }
    }

    private boolean isSupportMirrorLauncherWindowCast() {
        return mIsSupportAppFusion
                && mIsSupportFusionWindow
                && (mFusionWindowMode == FUSION_WINDOW_MODE_MIRROR || mFusionWindowMode == FUSION_WINDOW_MODE_CUSTOM);
    }

    private boolean isKeyboardActive() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        return imm.isActive();
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void hideSystemUi() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        View decorView = getWindow().getDecorView();
        int uiOptions = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN;
        decorView.setSystemUiVisibility(uiOptions);
    }

    private void showSystemUi() {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(mOriginalVisibility);
    }

    private void delayCheckLayoutChanged() {
        if (!mIsAddLayoutChangedListener) {
            mHandler.postDelayed(mDelayRemoveRunnable, DELAY_TIME_MS);
            mRootLayout.addOnLayoutChangeListener(mOnLayoutChangeListener);
            mIsAddLayoutChangedListener = true;
        }
        mRootLayout.requestLayout();
    }

    private void handleOnConfigChanged(Configuration newConfig) {
        final boolean orientationChanged = mOrientation != newConfig.orientation;
        mOrientation = newConfig.orientation;
        if (orientationChanged) {
            updateDebugPanelWindow();
        }
        if (!mIsCastSucceed && orientationChanged) {
            hideGuideFragment();
            showGuideFragment();
            hideDrawerFragment();
            showDrawerFragment();
        }
    }

    private void updateDebugPanelWindow() {
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);

        Rect displayFrame = new Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(displayFrame);
        boolean isPortrait = mOrientation == Configuration.ORIENTATION_PORTRAIT;

        int horizontalSystemUISize;
        int verticalSystemUISize;
        horizontalSystemUISize = Math.max(metrics.widthPixels, metrics.heightPixels) - Math.max(displayFrame.width(), displayFrame.height());
        verticalSystemUISize = Math.min(metrics.widthPixels, metrics.heightPixels) - Math.min(displayFrame.width(), displayFrame.height());
        if (isPortrait) {
            int size = horizontalSystemUISize;
            horizontalSystemUISize = verticalSystemUISize;
            verticalSystemUISize = size;
        }
        UCarDebugPanelWindow.getInstance().setParams(isPortrait, horizontalSystemUISize, verticalSystemUISize);
        if (mIsShowDebugPanel) {
            UCarDebugPanelWindow.getInstance().hide();
            UCarDebugPanelWindow.getInstance().show();
        }
    }

    private void showDrawerFragment() {
        Log.i(TAG, "showDrawerFragment");
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        UCarDrawerFragment guideFragment;
        if (fragment instanceof UCarDrawerFragment) {
            guideFragment = (UCarDrawerFragment) fragment;
        } else {
            guideFragment = new UCarDrawerFragment();
            if (fragment != null) {
                transaction.remove(fragment);
            }
            transaction.add(R.id.cv_drawer, guideFragment, TAG_DRAWER_FRAGMENT);
        }
        guideFragment.setParams(mHandler, mOrientation == Configuration.ORIENTATION_LANDSCAPE);
        guideFragment.updateConnectionState(mIsCastSucceed, true, mBtDevices);
        transaction.commitNowAllowingStateLoss();
    }

    private void hideDrawerFragment() {
        Log.i(TAG, "hideDrawerFragment");
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        if (fragment != null) {
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            transaction.remove(fragment).commitNowAllowingStateLoss();
        }
    }

    private void updateMusicInfo(UCarCommon.MusicInfo info) {
        Log.i(TAG, "updateMusicInfo");
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        if (fragment instanceof UCarDrawerFragment) {
            ((UCarDrawerFragment) fragment).updateMusicInfo(info, mRemoteApps);
        }
        /*
         * 车厂可以获取当前手机音乐播放详细信息，可以作为卡片显示在车机原生桌面，根据媒体状态可以控制播控
         * 事件注入，请处理与本地音乐的互斥
         */
        if (info.getAppId() != mMusicAppId) {
            mMusicAppId = info.getAppId();
            mMusicPackageLabel = getString(R.string.app_name);
            for (UCarCommon.AppDetailInfo detailInfo : mRemoteApps) {
                if (detailInfo.getGeneraIInfo().getAppId() == info.getAppId()) {
                    mMusicPackageLabel = detailInfo.getGeneraIInfo().getLabel();
                    break;
                }
            }
        }

        if (info.isDestroyed()) {
            Log.i(TAG, "ucar music is destroyed, name：" + mMusicPackageLabel + " title:" + info.getTitle());
        } else if (info.isPlaying()) {
            Log.i(TAG, "ucar music is playing, name：" + mMusicPackageLabel + " title:" + info.getTitle());
        } else {
            Log.i(TAG, "ucar music is idle, name：" + mMusicPackageLabel + " title:" + info.getTitle());
        }
        if (mIsWorkInFusionWindowCast) {
            UCarFloatingWindowManager.getInstance().updateMusicInfo(info);
        }
    }

    private void updateNavigationInfo(UCarCommon.NavigationInfo info) {
        Log.i(TAG, "NavigationInfo");
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        if (fragment instanceof UCarDrawerFragment) {
            ((UCarDrawerFragment) fragment).updateNavigationInfo(info);
        }
        if (info.isNavigating()) {
            Log.i(TAG, "ucar navigation is active");
        } else {
            Log.i(TAG, "ucar navigation is idle");
        }
        if (mIsWorkInFusionWindowCast) {
            UCarFloatingWindowManager.getInstance().updateNavigationInfo(info);
        }
    }

    private void handleNotificationAdded(UCarNotification info) {
        CarNotificationManager.getInstance().add(info);
    }

    private void handleNotificationRemoved(List<Integer> notificationIds) {
        CarNotificationManager.getInstance().remove(notificationIds);
    }

    private void updateDrawerConnectionState() {
        Log.i(TAG, "updateDrawerConnectionState");
        if (mIsCastSucceed) {
            for (CarBtInfo info : mBtDevices) {
                if (UCarAdapter.getInstance().isConnectedMDevice(info.getDeviceMac())) {
                    info.setCarlinkConnectState(CarBtInfo.CARLINK_CONNECT_STATE_CONNECTED);
                }
            }
        }
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        if (fragment instanceof UCarDrawerFragment) {
            ((UCarDrawerFragment) fragment).updateConnectionState(mIsCastSucceed, mIsWorkInNormalCast, mBtDevices);
        }
    }

    private void startExpectAdvertise(String mac) {
        Log.i(TAG, "startExpectAdvertise: mac: " + mac);
        String phoneId = UCarAdapter.getPhoneIdByBtMac(mac, this);
        if (phoneId == null) {
            Log.w(TAG, "the phone of mac (" + mac + ") not support carlink");
            return;
        }
        if (mIsCastSucceed) {
            mIsDisconnectByConnectExpectPhone = true;
            if (UCarAdapter.getInstance().disconnect()) {
                synchronized (mWaitDisconnectLock) {
                    try {
                        mWaitDisconnectLock.wait(WAIT_DISCONNECT_TIME_MS);
                    } catch (InterruptedException e) {
                        Log.e(TAG, "wait for disconnect error.", e);
                        return;
                    }
                }
            }
        }
        runOnUiThread(() -> {
            for (CarBtInfo info : mBtDevices) {
                if (TextUtils.equals(mPendingDeviceMac, info.getDeviceMac())) {
                    info.setCarlinkConnectState(CarBtInfo.CARLINK_CONNECT_STATE_START_ADV);
                } else {
                    info.setCarlinkConnectState(CarBtInfo.CARLINK_CONNECT_STATE_DISCONNECT);
                }
            }
            mPrimaryHint = String.format(getString(R.string.starting_expect_advertise), mCarBtConnector.getDeviceName(mac));
            Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_GUIDE_FRAGMENT);
            if (fragment instanceof UCarGuideFragment) {
                UCarGuideFragment guideFragment = (UCarGuideFragment) fragment;
                guideFragment.updateUI(null, null, mPrimaryHint);
            }
            mDrawerLayout.closeDrawer();
            UCarAdapter.getInstance().startAdvertise(phoneId);
            mIsDisconnectByConnectExpectPhone = false;
        });
    }

    public void cancelConnectExpectPhone() {
        if (mPendingDeviceMac != null && mCarBtConnector != null) {
            Log.d(TAG, "cancel connect expect phone: mac: " + mPendingDeviceMac);
            mCarBtConnector.cancelConnectDevice(mPendingDeviceMac);
            mPrimaryHint = null;
            mPendingDeviceMac = null;
        }
        initCarBtDevices();
    }

    // ------------------------------------------------------------------------

    @Override
    protected String[] getPermissions() {
        return new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA
        };
    }

    @Override
    protected void onPermissionsGranted() {
        checkCanDrawOverlays();
    }

    @Override
    protected void onPermissionsDenied() {
        finish();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.i(TAG, "onCreate");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_ucar_cast);
        Objects.requireNonNull(getSupportActionBar()).hide();
        initViews();
        initCarBtConnector();
        initCarBtDevices();
        showGuideFragment();
        showDrawerFragment();
        updateDebugPanelWindow();
    }

    private void initViews() {
        View decorView = getWindow().getDecorView();
        mOriginalVisibility = decorView.getVisibility();
        mMusicPackageLabel = getString(R.string.app_name);
        mDrawerLayout = findViewById(R.id.udl_root);
        mRootLayout = findViewById(R.id.fl_root);
        mProgress = new UCarProgressBar(this);
        mNaviNotificationWindow = new UCarNaviNotificationWindow(this);
    }

    private void registerCarEventListener() {
        mConnectCallback = new ICarConnectListener() {
            @Override
            public void onPinCode(String pinCode, String carDeviceName, boolean mustBeShow) {
                // SDK会在需要PIN码显示给用户的场景下回调`mustBeShow`为`true`，此时应拉起PIN码界面以便用户能输入PIN码完成连接。
                // 发送普通广播时，回调的`mustBeShow`为`true`。
                // 发送定向广播时，回调的`mustBeShow`为`false`，需要展示PIN码时会再次回调`mustBeShow`为`true`，HMI可以在发送定向广播时先不显示PIN码界面，
                // 请注意此时广播已经处于发送中，请不要再次发送广播。
                Log.i(TAG, "onPinCode, pinCode: " + pinCode + ", deviceName: " + carDeviceName + ", mustBeShow: " + mustBeShow);
                Message msg = Message.obtain();
                msg.what = MSG_SHOW_PIN_CODE;
                Bundle args = new Bundle();
                args.putString("PIN_CODE", pinCode);
                args.putString("DEVICE_NAME", carDeviceName);
                msg.obj = args;
                mHandler.sendMessage(msg);
            }

            @Override
            public void onConnectingProgress(String deviceID, int progress) {
                /**
                 * 请注意如有与设备ID进行强关联的操作例如写入数据库，则需要区分连接类型
                 * 无线连接时，设备ID一直就是准确的
                 * 有线连接时，设备ID会在50%时更新
                 */
                Log.i(TAG, "onConnectingProgress: " + progress);
                mDeviceId = deviceID;
                Bundle data = new Bundle();
                data.putString("ID", deviceID);
                data.putString("NAME", UCarAdapter.getInstance().getMobileDevice(mDeviceId).getModel());
                data.putInt("PROGRESS", progress);

                Message msg = Message.obtain();
                msg.what = MSG_SHOW_PROGRESS;
                msg.obj = data;
                mHandler.sendMessage(msg);
            }

            @Override
            public void onConnectStateChanged(String deviceID, int state, int parameter) {
                mDeviceId = deviceID;
                Bundle data = new Bundle();
                data.putString("ID", deviceID);
                data.putInt("STATE", state);
                data.putInt("PARAMETER", parameter);

                Message msg = Message.obtain();
                msg.what = MSG_ON_CONNECT_STATE_CHANGED;
                msg.obj = data;
                mHandler.sendMessage(msg);
            }

            @Override
            public UCarCommon.WorkMode onSelectWorkMode(String deviceID, UCarCommon.WorkMode supportedWorkModes) {
                mDeviceId = deviceID;
                Message msg = Message.obtain();
                UCarCommon.WorkMode selectedWorkMode = selectWorkMode(supportedWorkModes);
                if (selectedWorkMode != UCarCommon.WorkMode.NONE) {
                    UCarCommon.WorkMode workMode =
                            UCarCommon.WorkMode.addInclusiveWorkModes(selectedWorkMode, supportedWorkModes);
                    Log.i(TAG, "The car finally chose workMode: " + workMode.toInt());
                    msg.what = MSG_SUPPORTED_WORK_MODE;
                    msg.arg1 = workMode.toInt();
                    mHandler.sendMessage(msg);
                    return workMode;
                }

                // 提醒用户版本不匹配，将断开连接
                msg.what = MSG_UNSUPPORTED_WORK_MODE;
                mHandler.sendMessage(msg);
                return UCarCommon.WorkMode.NONE;
            }

            @Override
            public void onRethinkBluetoothConnect(boolean isCarlinkConnect) {
                /*
                 * 当连接成功后，如果当前为普通投屏，则断开HFP与A2DP,系统保证不要在投屏连接期间自动发起蓝牙回连操作;
                 * 如果为应用投屏，则仅断开A2DP，且如果手机未与车机进行蓝牙HFP连接，可以尝试发起与手机的绑定操作，
                 * 再与Carlink手机连接HFP，方便后续进行通话，同样需要断开A2DP
                 * 当Carlink连接断开后，可以恢复原存在的蓝牙连接
                 */
                Log.i(TAG, "rethink bluetooth connect, carlink connect: " + isCarlinkConnect);
                if (mCarBtConnector != null) {
                    if (isCarlinkConnect) {
                        if (mIsWorkInNormalCast) {
                            /*
                             * 目前普通投屏仅断开了Carlink 手机的蓝牙HFP与A2DP，为了稳定性与简化策略，
                             * 建议您直接关闭蓝牙
                             */
                            mCarBtConnector.stopHFP();
                            mCarBtConnector.stopA2DP();
                        } else {
                            //媒体音走互联通道，应断开A2DP
                            mCarBtConnector.stopA2DP();
                            /*
                             * 在Carlink连接成功后手机会主动连接车机，如果车机不支持多蓝牙设备连接且不支持抢占逻辑，
                             * 则在该回调中应该判断当前已连接的蓝牙设备是不是正在连接Carlink设备，如果不是需要断开，
                             * 以确保Carlink设备的蓝牙可以连接成功
                             */
                            mCarBtConnector.runOnAsyncThread(() -> {
                                List<BluetoothDevice> hfpDevices = mCarBtConnector.getConnectedBluetoothHeadSetDevices();
                                if (hfpDevices == null || hfpDevices.isEmpty()) {
                                    return;
                                }

                                for (BluetoothDevice hfpDevice : hfpDevices) {
                                    if (!UCarAdapter.getInstance().isConnectedMDevice(hfpDevice.getAddress())) {
                                        Log.d(TAG, "onRethinkBluetoothConnect stop other hfp, device name: " + hfpDevice.getName()
                                                + ", device address: " + hfpDevice.getAddress());
                                        mCarBtConnector.stopHFP();
                                    }
                                    break;
                                }
                            });
                        }
                    } else {
                        mCarBtConnector.tryReconnectHFPIfNeed();
                        mCarBtConnector.tryReconnectA2DPIfNeed();
                        mCarBtConnector.rethinkBtStateOff();
                    }
                    initCarBtDevices();
                }
            }
        };
        UCarAdapter.getInstance().registerCarConnectListener(mConnectCallback);

        mPhoneDataCallback = new IPhoneDataListener() {
            @Override
            public void onPhoneStateInfoReceived(String deviceID, UCarCommon.PhoneStateInfo phoneStateInfo) {
                handlePhoneStateInfoReceived(phoneStateInfo);
            }

            @Override
            public UCarCommon.AudioAttributes getAudioAttributesByType(UCarCommon.AudioType type) {
                // 车厂需要根据车机实际情况，基于传入的type类型，设置合适的Usage、ContentType、FocusGain、StreamType
                int usage;
                int contentType;
                int focusGain;
                int streamType;
                switch (type) {
                    case STREAM_IP_CALL:
                    case STREAM_MODEM_CALL:
                        usage = AudioAttributes.USAGE_VOICE_COMMUNICATION;
                        contentType = AudioAttributes.CONTENT_TYPE_SPEECH;
                        streamType = AudioManager.STREAM_VOICE_CALL;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT;
                        break;
                    case STREAM_AI_ASSISTANT:
                        usage = AudioAttributes.USAGE_ASSISTANT;
                        contentType = AudioAttributes.CONTENT_TYPE_SPEECH;
                        streamType = AudioManager.STREAM_ACCESSIBILITY;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE;
                        break;
                    case STREAM_RING:
                        usage = AudioAttributes.USAGE_NOTIFICATION_RINGTONE;
                        contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION;
                        streamType = AudioManager.STREAM_RING;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;
                        break;
                    case STREAM_NOTIFICATION:
                        usage = AudioAttributes.USAGE_NOTIFICATION;
                        contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION;
                        streamType = AudioManager.STREAM_NOTIFICATION;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;
                        break;
                    case STREAM_TTS:
                        usage = AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE;
                        contentType = AudioAttributes.CONTENT_TYPE_SPEECH;
                        /*
                         * 由于安卓限制，无法代码引用原生AudioManager.STREAM_TTS，故而在此使用了
                         * AudioManager.STREAM_NOTIFICATION,但由于集成SDK的均为系统应用，因此推荐车厂使用
                         * AudioManager.STREAM_TTS进行配置
                         */
                        streamType = AudioManager.STREAM_NOTIFICATION;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;
                        break;
                    case STREAM_SYSTEM:
                        usage = AudioAttributes.USAGE_ASSISTANCE_SONIFICATION;
                        contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION;
                        streamType = AudioManager.STREAM_SYSTEM;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;
                        break;
                    case STREAM_CAST_MUSIC:
                    default:
                        usage = AudioAttributes.USAGE_MEDIA;
                        contentType = AudioAttributes.CONTENT_TYPE_MUSIC;
                        streamType = AudioManager.STREAM_MUSIC;
                        focusGain = AudioManager.AUDIOFOCUS_GAIN;
                        break;
                }
                return new UCarCommon.AudioAttributes(
                        new AudioAttributes.Builder()
                                .setUsage(usage)
                                .setContentType(contentType)
                                .build(),
                        focusGain,
                        streamType
                );
            }

            @Override
            public void onAudioFocusChanged(UCarCommon.AudioType type, int focusChange) {
                /*
                 * 车机如果有音源控制，需要将音源设置为Carlink，车机其它本地音频应用按照android原生流程抢占焦点，
                 * SDK内部收到系统回调后会做对应处理，如暂停，注意该回调是工作在申请焦点的线程上的，如果需要切换音源
                 * 请保持同步阻塞配置
                 * 当音频焦点发生变动，则会回调该方法，HMI可根据音频类型和焦点状态判断是否需要
                 * 注入播放控制按键
                 */
                Log.i(TAG, "carlink audio focus changed, audioType: " + type +
                        ", focusChange: " + focusChange);
            }

            @Override
            public void onMusicInfoReceived(String deviceID, UCarCommon.MusicInfo info) {
                Message message = mHandler.obtainMessage();
                message.what = MSG_UPDATE_MUSIC_INFO;
                message.obj = info;
                mHandler.sendMessage(message);
            }

            @Override
            public void onNavigationInfoReceived(String deviceID, UCarCommon.NavigationInfo info) {
                // 车厂可以获取当前手机地图导航详细信息，可以作为卡片显示在车机原生桌面请处理与本地导航的互斥
                Message message = mHandler.obtainMessage();
                message.what = MSG_UPDATE_NAVIGATION_INFO;
                message.obj = info;
                mHandler.sendMessage(message);
            }

            @Override
            public void onAppListStateChanged(String deviceID, List<Integer> appIds, UCarCommon.AppListState state) {
                Log.i(TAG, "app list changed");
                switch (state) {
                    case INSTALLED:
                        handleAppInstalled(deviceID, appIds);
                        break;
                    case REMOVED:
                        handleAppRemoved(appIds);
                        break;
                    case UPDATED:
                        handleAppUpdated(deviceID, appIds);
                        break;
                    case REORDERED:
                        handleAppReordered(appIds);
                        break;
                }
            }

            @Override
            public void onAppStateChanged(String deviceID, int appId, boolean isNeedShow, int expectDisplayWidth, int expectDisplayHeight,
                                          UCarCommon.AppState state, UCarCommon.DisplayMode displayMode, boolean isAllowedSwitchMode) {
                Log.i(TAG, "app state changed");
                if (isNeedShow) {
                    if (!mIsWorkInFusionWindowCast) {
                        if (mIsWorkInNormalCast) {
                            hideGuideFragment();
                        } else if (!mIsSupportAppFusionMultiTask) {
                            if (state == UCarCommon.AppState.RESUMED || state == UCarCommon.AppState.PAUSED) {
                                // 实际开发中请忽略RESUMED和PAUSED状态，这2个状态均是车机端主动执行，因此仅做打印无需对栈进行管理
                                return;
                            }
                        } else {
                            if (state == UCarCommon.AppState.RESUMED) {
                                UCarCastActivityManager.getInstance().setAppResumed(appId);
                            }
                        }
                    }
                    showAppCast(appId, expectDisplayWidth, expectDisplayHeight, state, displayMode, isAllowedSwitchMode);
                } else {
                    if (state == UCarCommon.AppState.DESTROYED) {
                        UCarCastActivityManager.getInstance().closeApp(appId);
                    }
                    stopAppCast(state == UCarCommon.AppState.DESTROYED
                            || (state == UCarCommon.AppState.STOPPED && !UCarFloatingWindowManager.getInstance().isPreOrShowingMinimize()));
                }
            }

            @Override
            public void onCallInfoReceived(String deviceID, UCarCommon.CallInfo callInfo) {
                Log.i(TAG, "call info received");
                /*
                 * 需要显示通话弹窗，并根据callInfo中的信息更新弹窗，根据CallInfo内的CallState处理与
                 * 车机自带通话能力（车载蓝牙通话、车机本地蜂窝通话等）相冲突的情况
                 * 蜂窝通话时处理策略:
                 * 1.普通投屏模式下，电话会完全通过Carlink传输，蓝牙被断开，因此如果Carlink在后台需要根据此回调
                 * 消息按需显示通话弹窗，方便用户接听或者挂断，点击浮窗空白区域需要将Carlink拉到前台，且根据此回调
                 * 消息按需隐藏浮窗，用户点击浮窗上的”挂断“按钮时调用Carlink接口notifyPickUpCall挂断当前来电；
                 * 2.在融合桌面投屏模式（包括全屏和小窗模式）下，电话将通过蓝牙HFP传输。但是融合桌面也支持打开普通投屏界面，
                 * 在这种情况下如果来电，普通投屏界面和车机蓝牙都会显示来电弹窗。因此，车机也需要根据此回调消息来控制车机蓝牙电话浮窗是否显示。
                 * 请注意，如果carlink连接断开，之后onCallInfoReceived方法并不会回调，所以如果在连接中禁止了蓝牙电话浮窗显示，请在carlink断开连接时进行恢复显示。
                 *
                 * Voip通话时处理策略:
                 * 1.Carlink支持获取部分应用的Voip通话信息，普通投屏模式下，如果Carlink在后台车机需要根据此回调
                 * 按需显示通话浮窗，样式一般与蜂窝通话一致，支持挂断，接听功能，来电铃音与接听后通话音频流将全部通
                 * 过Carlink播放，点击浮窗需要将Carlink拉到前台，且根据此回调消息按需隐藏浮窗，用户点击浮窗上的
                 * ”挂断“按钮时调用Carlink接口notifyPickUpCall挂断当前来电
                 * 2.对于应用投屏、小窗投屏模式，虽然连接了蓝牙HFP，但是对于Voip呼入，只有在在手机上接通后，车机蓝
                 * 牙才能感知到手机（AG）端创建了SCO 音频通道，在接通前无法提醒用户，且通话中也无法挂断，因此需要
                 * 根据此回调按需显示通话浮窗，通话浮窗样式一般与蜂窝通话一致，支持挂断，接听功能，方便用户操作，
                 * 此时来电铃音将通过Carlink播放，接通后分为两种情况：
                 * a.遵循车机蓝牙电话默认处理策略，接通后车机蓝牙接管通话，显示蓝牙电话常规通话界面，但是来电信息
                 * 使用此回调信息中的联系人信息代替“100000000”，用户点击浮窗上的”挂断“按钮时调用Carlink接口
                 * notifyPickUpCall挂断当前来电
                 * b.不显示蓝牙电话常规通话界面，继续显示通话浮窗，通过此回调消息更新弹窗内容，点击浮窗空白区域，调用
                 * startApp接口（ID为此回调消息中指定的ID）将应用真实通话界面拉起
                 * 建议使用b方案，体验会更好，特别是对于视频通话场景
                 */
                if (callInfo.isNeedShowFloatingWindow()) {
                    // TODO：如果蓝牙通话全屏界面已显示，一般不会显示浮窗，demo目前无法判断，实际开发可以考虑
                    if (callInfo.isIPCall() || mIsWorkInNormalCast) {
                        //Voip通话场景 与 普通投屏场景均需要显示浮窗
                        if (mCallWindow == null) {
                            mCallWindow = new UCarCallWindow(MainActivity.this, mHandler);
                        }
                        mCallWindow.update(callInfo);
                    } else {
                        //TODO: 恢复显示蓝牙电话浮窗
                    }
                } else {
                    if (!mIsWorkInNormalCast){
                        //TODO: 隐藏已显示的蓝牙电话浮窗，并禁止蓝牙电话浮窗显示出来
                    }
                    if (mCallWindow != null) {
                        mCallWindow.hide();
                    }
                }
            }

            @Override
            public void onPOIReceived(String deviceID, UCarCommon.POIAddress address) {
                Log.i(TAG, "poi received");
                handlePOIReceived(address);
            }

            @Override
            public void onNotificationAdded(String deviceID, UCarNotification notification) {
                Log.i(TAG, "notification Added");
                handleNotificationAdded(notification);
            }

            @Override
            public void onNotificationRemoved(String deviceID, List<Integer> notificationIds) {
                Log.i(TAG, "notification removed");
                handleNotificationRemoved(notificationIds);
            }

            @Override
            public void onShareNetworkReceived(boolean isStart) {
                Log.i(TAG, "share network received: is start = " + isStart);
                changeShareNetworkState(isStart,true);
            }
        };
        UCarAdapter.getInstance().registerPhoneDataListener(mPhoneDataCallback);

        mSensorControlListener = new ISensorControlListener() {
            @Override
            public void onChangeTransDataRate(UCarCommon.SensorType sensorType, int dataRate) {
                Log.d(TAG, "trans data rate changed. type: " + sensorType + ", rate: " + dataRate);
            }

            @Override
            public void onGetSupportsSensorType() {
                //返回车机支持的传感器类型
                UCarCommon.SensorType[] supports = new UCarCommon.SensorType[]{
                        UCarCommon.SensorType.SENSOR_OIL,
                        UCarCommon.SensorType.SENSOR_GEAR};
                UCarAdapter.getInstance().sendSupportedSensorTypes(supports);
            }
        };
        UCarAdapter.getInstance().registerSensorControlListener(mSensorControlListener);

        if (mUCarConfig.isSupportCamera()) {
            mCameraInfoCallback = new ICameraInfoListener() {
                @Override
                public ArrayList<UCarCommon.CameraInfo> getAndroidCameraInfo() {
                    ArrayList<UCarCommon.CameraInfo> cameraInfoList = new ArrayList<>();
                    UCarCommon.CameraInfo cameraDriver =
                            new UCarCommon.CameraInfo(CAMERA_ID,
                                    CAMERA_NAME,
                                    UCarCommon.LensFacing.LENS_FACING_BACK);
                    cameraInfoList.add(cameraDriver);
                    return cameraInfoList;
                }

                @Override
                public ArrayList<AbstractCamera> getNativeCamera() {
                    // add user-define external camera, excluding android builtin camera
                    return null;
                }
            };
            UCarAdapter.getInstance().registerCameraInfoListener(mCameraInfoCallback);
        }

        if (mUCarConfig.isUseCustomAudioRecord()) {
            mAudioRecorderListener = new CustomAudioRecordListener();
            UCarAdapter.getInstance().registerAudioRecorderListener(mAudioRecorderListener);
        }

        mCarNotificationListener = new CarNotificationManager.CarNotificationListener() {
            @Override
            public void onNotificationAdded(UCarNotification notification) {
                if (mIntentNotificationWindow == null) {
                    mIntentNotificationWindow = new UCarIntentNotificationWindow(MainActivity.this);
                }
                mIntentNotificationWindow.add(notification);
            }

            @Override
            public void onNotificationRemoved(List<Integer> notificationIds) {
                if (mIntentNotificationWindow != null) {
                    mIntentNotificationWindow.remove(notificationIds);
                }
            }
        };
        CarNotificationManager.getInstance().registerCarNotificationObserver(mCarNotificationListener);
        UCarFloatingWindowManager.getInstance().setShowModeSwitchIntercept(appId -> {
            //普通小窗点击手机图标不响应
            if (UCarFloatingWindowManager.getInstance().getAppShowMode() == UCarFloatingWindowManager.APP_SHOW_MODE_MINIMIZE_PHONE
                    && !mIsWorkInMirrorLauncherWindowCast) {
                return false;
            }

            UCarCommon.AppCategory appCategory = getAppCategory(appId);
            if (appCategory == null) {
                Log.w(TAG, "onMinimizeSwitch not find app: " + appId);
                return false;
            }
            if (AppCategoryUtil.isAppCanStartUnParking(appCategory, CarSensorManager.getInstance().isGearP())) {
                return true;
            }
            showAppSafetyToast();
            return false;
        });

        UCarFloatingWindowManager.getInstance().setAppActionListener(this::tryStartApp);

        mCarSensorListener = new CarSensorManager.CarSensorListener() {
            @Override
            public void onGearState(UCarCommon.GearState gearState, @Nullable UCarCommon.GearState lastGearState) {
                if (UCarFloatingWindowManager.getInstance().isUnShowApp()) {
                    return;
                }

                boolean isSwitchGearP;
                //仅响应"P档-非P档"之间的切换变化
                if (lastGearState != UCarCommon.GearState.GEAR_PARK && gearState == UCarCommon.GearState.GEAR_PARK) {
                    isSwitchGearP = true;
                } else if (lastGearState == UCarCommon.GearState.GEAR_PARK && gearState != UCarCommon.GearState.GEAR_PARK) {
                    isSwitchGearP = false;
                } else {
                    return;
                }

                int appId = UCarFloatingWindowManager.getInstance().getShowAppId();
                UCarCommon.AppCategory appCategory = getAppCategory(appId);
                if (appCategory == null) {
                    Log.w(TAG, "gear switch not find app: " + appId + ", gear: " + gearState);
                    return;
                }

                int switchShowMode = AppCategoryUtil.getAppShowModeFromGearSwitch(appCategory
                        , UCarFloatingWindowManager.getInstance().getAppShowMode()
                        , isSwitchGearP);

                UCarFloatingWindowManager.getInstance().switchShowMode(switchShowMode);
            }
        };
    }

    private UCarCommon.WorkMode selectWorkMode(UCarCommon.WorkMode supportedWorkModes) {
        mIsWorkInNormalCast = false;
        mIsWorkInFusionWindowCast = true;
        // 车机HMI应用根据产品需求调整优先工作模式
        if (supportedWorkModes.isSupportMirrorLauncherWindowCast()) {
            mIsWorkInMirrorLauncherWindowCast = true;
            updateFloatingWindowParams();
            if (supportedWorkModes.isSupportSimpleLauncherWindowCast()
                    && mFusionWindowMode == FUSION_WINDOW_MODE_CUSTOM) {
                return UCarCommon.WorkMode.SIMPLE_LAUNCHER_WINDOW_CAST;
            }
            return UCarCommon.WorkMode.MIRROR_WINDOW_CAST;
        }

        mIsWorkInMirrorLauncherWindowCast = false;
        if (supportedWorkModes.isSupportAppWindowCast()) {
            updateFloatingWindowParams();
            return UCarCommon.WorkMode.APP_WINDOW_CAST;
        }

        mIsWorkInFusionWindowCast = false;
        if (supportedWorkModes.isSupportAppFullScreenCast()) {
            return UCarCommon.WorkMode.APP_FULLSCREEN_CAST;
        }

        mIsWorkInNormalCast = true;
        if (supportedWorkModes.isSupportNormalCast()) {
            return UCarCommon.WorkMode.NORMAL_CAST;
        }

        if (supportedWorkModes.isSupportDataTransfer()) {
            return UCarCommon.WorkMode.DATA_TRANSFER;
        }
        return UCarCommon.WorkMode.NONE;
    }

    private void changeShareNetworkState(boolean isStart, boolean isUpdateSwitch) {
        Log.i(TAG, "changeShareNetworkState = " + isStart);
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        if (fragment instanceof UCarDrawerFragment) {
            ((UCarDrawerFragment) fragment).changeShareNetworkState(isStart, isUpdateSwitch);
        }
    }

    private void unregisterCarEventListener() {
        UCarAdapter.getInstance().unregisterCarConnectListener(mConnectCallback);
        UCarAdapter.getInstance().unregisterPhoneDataListener(mPhoneDataCallback);
        if (mUCarConfig != null) {
            if (mUCarConfig.isSupportCamera()) {
                UCarAdapter.getInstance().unregisterCameraInfoListener(mCameraInfoCallback);
            }
            if (mUCarConfig.isUseCustomAudioRecord()) {
                UCarAdapter.getInstance().unregisterAudioRecorderListener(mAudioRecorderListener);
            }
        }
        UCarAdapter.getInstance().unregisterSensorControlListener(mSensorControlListener);
        CarNotificationManager.getInstance().unregisterCarNotificationObserver(mCarNotificationListener);
        UCarFloatingWindowManager.getInstance().setShowModeSwitchIntercept(null);
        UCarFloatingWindowManager.getInstance().setAppActionListener(null);
        CarSensorManager.getInstance().unregisterCarSensorObserver(mCarSensorListener);
    }

    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case MSG_ON_CONNECT_STATE_CHANGED:
                    handleConnectStateChangedMessage(msg);
                    break;
                case MSG_START_ADVERTISE_SCAN_DEVICE:
                    cancelConnectExpectPhone();
                    UCarAdapter.getInstance().startAdvertise();
                    UCarAdapter.getInstance().enableUsbDeviceDetection(true);
                    break;
                case MSG_STOP_ADVERTISE_SCAN_DEVICE:
                    cancelConnectExpectPhone();
                    UCarAdapter.getInstance().stopAdvertise();
                    UCarAdapter.getInstance().enableUsbDeviceDetection(false);
                    break;
                case MSG_SHOW_PROGRESS:
                    Bundle data = (Bundle) msg.obj;
                    String modelName = data.getString("NAME");
                    int progress = data.getInt("PROGRESS");

                    if (progress == PROCESS_0) {
                        mHandler.sendEmptyMessage(MSG_CLOSE_PROGRESS);
                    } else if (progress == PROCESS_COMPLETE) {
                        mHandler.sendEmptyMessage(MSG_CLOSE_PROGRESS);
                    } else {
                        mProgress.updateProgress(modelName, progress);
                        mProgress.show();
                        // 底层可能会尝试自动连接，如果有其它提示弹窗，需要取消显示
                        if (mDialog != null && mDialog.isShowing()) {
                            mDialog.dismiss();
                        }
                    }
                    break;
                case MSG_CLOSE_PROGRESS:
                    mProgress.hide();
                    break;
                case MSG_SHOW_PIN_CODE:
                    Bundle args = (Bundle) msg.obj;
                    String pinCode = args.getString("PIN_CODE");
                    String deviceName = args.getString("DEVICE_NAME");
                    Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_GUIDE_FRAGMENT);
                    if (fragment instanceof UCarGuideFragment) {
                        UCarGuideFragment guideFragment = (UCarGuideFragment) fragment;
                        guideFragment.updateUI(pinCode, deviceName, mPrimaryHint);
                    }
                    break;
                case MSG_EXIT_GUID_FRAGMENT:
                    finish();
                    break;
                case MSG_IN_CALL_CLICKED:
                    if (!mIsActivityOnForeground) {
                        backToForeground();
                    }
                    startApp(msg.arg1, true);
                    break;
                case MSG_ACCEPT_CALL_CLICKED:
                    UCarAdapter.getInstance().notifyPickUpCall();
                    break;
                case MSG_END_CALL_CLICKED:
                    UCarAdapter.getInstance().notifyHungUpCall();
                    break;
                case MSG_REMOTE_APP_CLICKED:
                    tryStartApp(msg.arg1);
                    break;
                case MSG_UPDATE_MUSIC_INFO:
                    updateMusicInfo((UCarCommon.MusicInfo) msg.obj);
                    break;
                case MSG_UPDATE_NAVIGATION_INFO:
                    updateNavigationInfo((UCarCommon.NavigationInfo) msg.obj);
                    break;
                case MSG_CONNECT_BLUETOOTH_DEVICE:
                    if (mCarBtConnector != null) {
                        mPendingDeviceMac = (String) msg.obj;
                        mCarBtConnector.tryConnectDevice(mPendingDeviceMac);
                    }
                    break;
                case MSG_UNSUPPORTED_WORK_MODE:
                    handleUnSupportWorkMode();
                    break;
                case MSG_SUPPORTED_WORK_MODE:
                    handleSupportedWorkMode(UCarCommon.WorkMode.fromInt(msg.arg1));
                    break;
                default:
                    break;
            }
        }
    };

    private void tryStartApp(int appId) {
        //预期在小窗投屏下所有应用默认打开为小窗，除非应用不支持小窗
        tryStartApp(appId, true);
    }

    /**
     * 打开应用
     *
     * @param appId           应用id
     * @param isStartInWindow 是否以小窗的方式方式打开，该参数仅在小窗投屏工作模式下生效
     */
    private void tryStartApp(int appId, boolean isStartInWindow) {
        //对于不支持在融合桌面打开的媒体应用，如果其出音时同时会回调MusicInfo信息，则里面的appId为VirtualApp.UNKNOWN
        if (UCarCommon.VirtualApp.isUnknownAppId(appId)) {
            Log.d(TAG, "tryStartApp unknown app id, unable to start");
            return;
        }
        UCarCommon.AppDetailInfo detailInfo = null;
        synchronized (mLock) {
            for (UCarCommon.AppDetailInfo info : mRemoteApps) {
                if (info.getGeneraIInfo().getAppId() == appId) {
                    detailInfo = info;
                    break;
                }
            }
            if (detailInfo == null) {
                Log.d(TAG, "tryStartApp detail info is null: " + appId);
            }
        }

        /*
         * 对于行车安全限制类应用在非P挡有如下要求：
         * 1、工作在非小窗模式：弹出安全提示toast，且无法启动应用
         * 1、工作在融合小窗模式：弹出安全提示toast，之后以胶囊态的形式启动应用
         */
        if (detailInfo != null && !AppCategoryUtil.isAppCanStartUnParking(detailInfo.getGeneraIInfo().getCategory(), CarSensorManager.getInstance().isGearP())) {
            showAppSafetyToast();
            if (!mIsWorkInFusionWindowCast) {
                return;
            }
        }
        boolean isUseDefaultOrientation = true;
        if (mIsWorkInFusionWindowCast) {
            if (mInterceptingAppStart) {
                Log.w(TAG, "we must wait for the last app to start before we can continue to start app.");
                return;
            }
            if (isStartInWindow && (detailInfo == null || detailInfo.isSupportPortrait())) {
                if (mUCarConfig.getVideoDisplayHeight() <= mUCarConfig.getVideoDisplayWidth()) {
                    isUseDefaultOrientation = false;
                }
            } else if (mUCarConfig.getVideoDisplayHeight() > mUCarConfig.getVideoDisplayWidth()) {
                isUseDefaultOrientation = false;
            }
            interceptTouchForAppStart(true);
        }
        startApp(appId, isUseDefaultOrientation);
    }

    private void interceptTouchForAppStart(boolean intercept) {
        Log.d(TAG, "interceptTouchForAppStart. intercept: " + intercept);
        mInterceptingAppStart = intercept;
        UCarInterceptTouchLayout touchLayout = findViewById(R.id.fl_root);
        touchLayout.setInterceptTouch(intercept);
        mHandler.removeCallbacks(mDelayContinueDispatchTouchRunnable);
        if (intercept) {
            mHandler.postDelayed(mDelayContinueDispatchTouchRunnable, START_APP_TIMEOUT);
        }
    }

    private void showAppSafetyToast() {
        Toast.makeText(getApplicationContext(), R.string.can_not_use_app_when_car_gear_un_parking, Toast.LENGTH_LONG).show();
    }

    private void startApp(int appId, boolean isUseDefaultOrientation) {
        if (!mIsWorkInNormalCast && !mIsWorkInFusionWindowCast && mIsSupportAppFusionMultiTask) {
            UCarCastActivityManager.getInstance().setAppInvoking(appId);
        }
        UCarAdapter.getInstance().startApp(mDeviceId, appId, isUseDefaultOrientation);
    }

    private void updateFloatingWindowParams() {
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        UCarFloatingWindowManager.getInstance().setParams(
                metrics,
                metrics.widthPixels - mOriginalFullDisplayWidth,
                metrics.heightPixels - mOriginalFullDisplayHeight,
                mUCarConfig.getSmallWindowDisplayHeight() * 1f / mUCarConfig.getSmallWindowDisplayWidth(),
                new UCarFloatingWindowManager.IShowEventListener() {
                    @Override
                    public void onExecuting() {
                        interceptTouchForAppStart(true);
                    }

                    @Override
                    public void onCompleted() {
                        interceptTouchForAppStart(false);
                    }
                }
        );
    }

    private void handleConnectStateChangedMessage(Message msg) {
        Bundle args = (Bundle) msg.obj;
        String deviceID = args.getString("ID");
        int state = args.getInt("STATE");
        int parameter = args.getInt("PARAMETER");

        switch (state) {
            case UCAR_DEVICE_DISCONNECT:
                boolean isDisconnectByUser = (parameter == DISCONNECT_BY_USER);
                Log.i(TAG, "ucar device disconnected, is disconnect by user : " +
                        isDisconnectByUser);
                mIsCastSucceed = false;
                handleDisconnected(deviceID, isDisconnectByUser);
                break;
            case UCAR_DEVICE_CONNECTED:
                Log.i(TAG, "ucar device connected");
                if (!mIsActivityOnForeground) {
                    // 如果在后台连接成功，需要主动通知手机端暂停推流
                    pauseCastInConnectedIfNeed();
                }
                //连接成功后，如果支持小窗才注册档位监听，响应档位变化时更改显示模式
                if (mIsWorkInFusionWindowCast) {
                    CarSensorManager.getInstance().registerCarSensorObserver(mCarSensorListener);
                }
                break;
            case UCAR_DEVICE_CONNECT_FAILED:
                // 连接失败，需要根据错误码引导用户确认手机端蓝牙是否开启，或者USB线是否插入正确
                handleConnectFailed(parameter);
                break;
            case UCAR_DEVICE_CAST_CONNECTED:
                Log.d(TAG, "cast connected");
                mIsCastSucceed = true;
                updateViewStateByConnectionState(true);
                break;
            case UCAR_DEVICE_CAST_DISCONNECTED:
                Log.d(TAG, "cast disconnected");
                mIsCastSucceed = false;
                updateViewStateByConnectionState(false);
                break;
            case UCAR_DEVICE_GO_TO_HOME:
                // UCar请求回到车机桌面
                backToHome();
                break;
            case UCAR_DEVICE_BACK_TO_FOREGROUND:
                // UCar请求唤回Carlink到前台
                backToForeground();
                break;
            default:
                break;
        }
    }

    private void handleUnSupportWorkMode() {
        Log.i(TAG, "ucar connect failed because work mode");
        if (mWorkModeErrorDialog != null) {
            mWorkModeErrorDialog.show();
            return;
        }
        // 连接失败，请使用弹窗引导用户恢复连接
        String failedTitle = "";
        String message = getString(R.string.workmode_connect_failed);
        if (mProgress.isShowing()) {
            mHandler.sendEmptyMessage(MSG_CLOSE_PROGRESS);
        }
        mWorkModeErrorDialog = UCarAlertUtil.makeDialog(this,
                R.layout.dialog_connect_failed_notice,
                0,
                failedTitle,
                message,
                getString(R.string.reconnect),
                getString(R.string.cancel),
                () -> {
                    // 如果用户点击弹窗的"重连"按钮则重新发起连接
                    mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
                    return false;
                },
                () -> {
                    finish();
                    return false;
                });
        mWorkModeErrorDialog.show();
    }

    private void handleSupportedWorkMode(UCarCommon.WorkMode workMode) {
        // 根据支持的工作模式处理相关业务
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_DRAWER_FRAGMENT);
        if (fragment instanceof UCarDrawerFragment) {
            runOnUiThread(() -> ((UCarDrawerFragment) fragment).updateShareNetworkView(workMode));
        }
    }

    private void handleDisconnected(String deviceID, boolean isDisconnectByUser) {
        int connectType = UCarAdapter.getInstance().getConnectType(deviceID);

        // 当无线投屏时，非用户主动断开而出现投屏异常断开，需要等待重连，否则退出进程或者将activity移动到后台，后续用户主动点击ICCOA Carlink图标后才能重新发起连接。
        updateViewStateByConnectionState(false);
        CarNotificationManager.getInstance().clearNotificationList();
        boolean isWireless = connectType == CONNECT_TYPE_WIFI_P2P || connectType == CONNECT_TYPE_WIFI_SOFT_AP;
        if (!isDisconnectByUser && isWireless) {
            Log.i(TAG, "prepare for auto reconnection");
            /*
             * 自SDK V1.2.11以后版本，SDK内部将不再在异常断开场景下重新发广播和开启USB设备发现因此HMI开发者
             * 需要根据自身实际在合适的时机调用发广播和开启USB设备发现的逻辑
             */
            mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
        } else {
            if (!mIsDisconnectByConnectExpectPhone) {
                /*
                 * 此默认处理不会在后台进行蓝牙广播与USB扫描，所以如果用户此时使用手机靠近车机或者用USB连接手机与车机，
                 * 将是无反应的，后续用户主动点击ICCOA Carlink图标拉起activity后才能重新发起连接。这里也可以直接
                 * 调用finish()退出activity，从而退出进程
                 */
                Log.i(TAG, "move the activity to the end of its task stack");
                moveTaskToBack(true);
            }
        }
        synchronized (mWaitDisconnectLock) {
            mWaitDisconnectLock.notifyAll();
        }
        if (mProgress.isShowing()) {
            mHandler.sendEmptyMessage(MSG_CLOSE_PROGRESS);
        }
        changeShareNetworkState(false, false);
    }

    private void handleConnectFailed(int errorCode) {
        Log.i(TAG, "ucar connect failed, error code:" + errorCode);
        if (mDialog != null) {
            mDialog.show();
            return;
        }
        // 连接失败，请使用弹窗引导用户恢复连接
        String failedTitle = getString(R.string.connect_failed);
        String message = "\n" + getString(R.string.wireless_reconnect_method) + "\n" +
                getString(R.string.usb_reconnect_method) + "\n" +
                getString(R.string.need_user_intervention_method) + "\n" +
                getString(R.string.unsupport_wireless_method) + "\n" +
                getString(R.string.restart_car_method) + "\n";
        Log.i(TAG, "error message:" + message);
        if (mProgress.isShowing()) {
            mHandler.sendEmptyMessage(MSG_CLOSE_PROGRESS);
        }
        mDialog = UCarAlertUtil.makeDialog(this,
                R.layout.dialog_connect_failed_notice,
                0,
                failedTitle,
                message,
                getString(R.string.reconnect),
                getString(R.string.cancel),
                () -> {
                    // 如果用户点击弹窗的"重连"按钮则重新发起连接
                    mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
                    return false;
                },
                () -> {
                    finish();
                    return false;
                });
        mDialog.show();
    }

    private void handlePhoneStateInfoReceived(UCarCommon.PhoneStateInfo phoneStateInfo) {
        mHandler.post(() -> {
            boolean isUseMic = phoneStateInfo.isUseMicrophone();
            if (isUseMic != mPhoneStateInfo.isUseMicrophone()) {
                if (phoneStateInfo.isUseMicrophone()) {
                    // 请通知占用MIC的其它程序(如语音助手)立即释放MIC
                    Log.i(TAG, "ucar request use mic");
                } else {
                    // 请通知其它程序MIC已经被释放，它可以继续使用
                    Log.i(TAG, "ucar has released mic");
                }
                mPhoneStateInfo.setUseMicrophone(isUseMic);
            }

            UCarCommon.CallState callState = phoneStateInfo.getModemCallState();
            if (callState != mPhoneStateInfo.getModemCallState()) {
                // 请处理与本地Modem或者蓝牙电话的互斥
                if (callState == UCarCommon.CallState.INCOMING
                        || callState == UCarCommon.CallState.DIALING
                        || callState == UCarCommon.CallState.ALERTING
                        || callState == UCarCommon.CallState.ACTIVE
                        || callState == UCarCommon.CallState.HOLDING) {
                    Log.i(TAG, "modem call state changed : " + callState);
                } else if (callState == UCarCommon.CallState.IDLE) {
                    Log.i(TAG, "modem call state is idle");
                }
                mPhoneStateInfo.setModemCallState(callState);
            }

            boolean isVoipCallActive = phoneStateInfo.isVoipCall();
            if (isVoipCallActive != mPhoneStateInfo.isVoipCall()) {
                if (isVoipCallActive) {
                    Log.i(TAG, "voip call state is active");
                } else {
                    Log.i(TAG, "voip call state is idle");
                }
                mPhoneStateInfo.setVoipCall(isVoipCallActive);
            }

            boolean isVoiceAssistantActive = phoneStateInfo.isVoiceAssistantActive();
            if (isVoiceAssistantActive != mPhoneStateInfo.isVoiceAssistantActive()) {
                if (isVoiceAssistantActive) {
                    // 手机端语音助手被用户唤醒，需要屏蔽车端本地语音助手及车端免唤醒词等快捷指令
                    Log.i(TAG, "voice assistant state is active");
                } else {
                    // 车厂可以通过UCarAdapter.sendVRCMD接口将车端部分免唤醒快捷指令转化为VRCmdType发给手机端处理
                    Log.i(TAG, "voice assistant state is idle");
                }
                mPhoneStateInfo.setVoiceAssistantActive(isVoiceAssistantActive);
            }
        });
    }

    private void handleAppInstalled(String deviceID, List<Integer> appIds) {
        runOnAsyncThread(() -> {
            ArrayList<UCarCommon.AppDetailInfo> list = getRemoteAppDetailInfo(deviceID, appIds, integer -> integer);
            if (list != null && list.size() > 0) {
                synchronized (mLock) {
                    mRemoteApps.addAll(list);
                }
                updateRemoteAppList();
            } else {
                Log.e(TAG, "app detail is null or empty");
            }
        });
    }

    private void handleAppRemoved(List<Integer> appIds) {
        runOnAsyncThread(() -> {
            synchronized (mLock) {
                for (Integer appId : appIds) {
                    mRemoteApps.removeIf(appDetailInfo -> appDetailInfo.getGeneraIInfo().getAppId() == appId);
                }
            }
            updateRemoteAppList();
        });
    }

    private void handleAppUpdated(String deviceID, List<Integer> appIds) {
        runOnAsyncThread(() -> {
            ArrayList<UCarCommon.AppDetailInfo> list = getRemoteAppDetailInfo(deviceID, appIds, integer -> integer);
            if (list != null && list.size() > 0) {
                synchronized (mLock) {
                    for (UCarCommon.AppDetailInfo app : list) {
                        for (int i = 0; i < mRemoteApps.size(); i++) {
                            UCarCommon.AppDetailInfo old = mRemoteApps.get(i);
                            if (old.getGeneraIInfo().getAppId() == app.getGeneraIInfo().getAppId()) {
                                mRemoteApps.set(i, app);
                                break;
                            }
                        }
                    }
                }
                updateRemoteAppList();
            } else {
                Log.e(TAG, "app detail is null or empty");
            }
        });
    }

    private void handleAppReordered(List<Integer> appIds) {
        runOnAsyncThread(() -> {
            if (appIds == null || appIds.size() != mRemoteApps.size()) {
                Log.e(TAG, "the sorted app id list size must be equals to cached app list size");
                return;
            }
            synchronized (mLock) {
                ArrayList<UCarCommon.AppDetailInfo> tempList = new ArrayList<>(mRemoteApps.size());
                for (Integer id : appIds) {
                    for (int i = 0; i < mRemoteApps.size(); i++) {
                        UCarCommon.AppDetailInfo old = mRemoteApps.get(i);
                        if (old.getGeneraIInfo().getAppId() == id) {
                            tempList.add(old);
                            break;
                        }
                    }
                }
                mRemoteApps.clear();
                mRemoteApps.addAll(tempList);
            }
            updateRemoteAppList();
        });
    }

    private void updateViewStateByConnectionState(boolean connected) {
        Log.d(TAG, "updateViewStateByConnectionState : " + connected);
        isNeedStartDefaultWindow = connected;
        if (connected) {
            refreshRemoteApps();
        } else {
            if (mCallWindow != null) {
                mCallWindow.hide();
            }
            synchronized (mLock) {
                mRemoteApps.clear();
            }
            showGuideFragment();
        }
        cancelConnectExpectPhone();
    }

    private void refreshRemoteApps() {
        Log.i(TAG, "refreshRemoteApps");
        runOnAsyncThread(() -> {
            final String deviceId = mDeviceId;
            ArrayList<UCarCommon.AppGeneralInfo> appGeneralList = UCarAdapter.getInstance().getAppList(deviceId);
            if (appGeneralList == null || appGeneralList.isEmpty()) {
                Log.e(TAG, "app list is null or empty");
                updateRemoteAppList();
                return;
            }
            updateAppListOrder(appGeneralList);
            ArrayList<UCarCommon.AppDetailInfo> all = getRemoteAppDetailInfo(deviceId, appGeneralList, UCarCommon.AppGeneralInfo::getAppId);
            synchronized (mLock) {
                mRemoteApps.clear();
                if (all != null) {
                    mRemoteApps.addAll(all);
                }
            }
            updateRemoteAppList();
        });
    }

    private void updateAppListOrder(@NonNull List<UCarCommon.AppGeneralInfo> appGeneralList) {
        appGeneralList.sort((o1, o2) -> {
            if (o1.getAppId() == UCarCommon.VirtualApp.NORMAL_CAST.getValue()) {
                return -1;
            } else if (o2.getAppId() == UCarCommon.VirtualApp.NORMAL_CAST.getValue()) {
                return 1;
            } else {
                return 0;
            }
        });
    }

    private <T> ArrayList<UCarCommon.AppDetailInfo> getRemoteAppDetailInfo(String deviceId, List<T> appGeneralList, Function<T, Integer> function) {
        ArrayList<UCarCommon.AppDetailInfo> all;
        if (appGeneralList.size() <= APP_DETAIL_PAGE_SIZE_LIMIT) {
            ArrayList<Integer> list = new ArrayList<>(appGeneralList.size());
            for (T info : appGeneralList) {
                list.add(function.apply(info));
            }
            all = UCarAdapter.getInstance().getAppDetailInfo(deviceId, list);
        } else {
            all = new ArrayList<>();
            int size = appGeneralList.size();
            int index = 0;
            while (index < size) {
                ArrayList<Integer> list = new ArrayList<>(Math.min(APP_DETAIL_PAGE_SIZE_LIMIT, size - index));
                for (int count = 0; index < size && count < APP_DETAIL_PAGE_SIZE_LIMIT; index++, count++) {
                    list.add(function.apply(appGeneralList.get(index)));
                }
                ArrayList<UCarCommon.AppDetailInfo> infoList = UCarAdapter.getInstance().getAppDetailInfo(deviceId, list);
                if (infoList != null && infoList.size() > 0) {
                    all.addAll(infoList);
                }
            }
        }
        return all;
    }

    private void handlePOIReceived(UCarCommon.POIAddress address) {
        mNaviNotificationWindow.add(address);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.i(TAG, "onResume");
        mIsActivityOnForeground = true;
        if (sIsServiceInitialized && !mIsCastSucceed && !mProgress.isShowing()) {
            Log.d(TAG, "start advertise and scan device");
            mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
        }
        if (!mIsSupportAppFusion) {
            hideSystemUi();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.i(TAG, "onStop");
        mIsActivityOnForeground = false;
        if (!mIsCastSucceed) {
            Log.d(TAG, "stop advertise and scan device");
            mHandler.sendEmptyMessage(MSG_STOP_ADVERTISE_SCAN_DEVICE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy");
        if (mDialog != null && mDialog.isShowing()) {
            mDialog.dismiss();
        }
        UCarFloatingWindowManager.getInstance().hide();
        mService.shutdown();
        if (mCarBtConnector != null) {
            mCarBtConnector.release();
            mCarBtConnector = null;
        }
        unregisterCarEventListener();
        changeShareNetworkState(false, false);
        UCarAdapter.getInstance().deInit();
        Log.d(TAG, "exit process");
        System.exit(0);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Log.i(TAG, "onNewIntent");
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Log.d(TAG, "onWindowFocusChanged: " + hasFocus);
        /*
         * Some cars force the display of the system bar, so you need
         * to get the real window size. In onCreate, onResume and other
         * earlier lifecycle callback functions of activity, the correct
         * display size cannot be obtained because the view has not been
         * attached to WMS
         */
        if (hasFocus) {
            if (!sIsServiceInitialized) {
                delayCheckLayoutChanged();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (!mIsSupportAppFusionMultiTask && !mIsWorkInFusionWindowCast) {
            Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_SURFACE_FRAGMENT);
            if (fragment != null) {
                return;
            }
            moveTaskToBack(true);
        }
    }

    private void checkCanDrawOverlays() {
        if (!Settings.canDrawOverlays(getApplicationContext())) {
            // 启动Activity让用户授权
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, 100);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        checkCanDrawOverlays();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        handleOnConfigChanged(newConfig);
        notifySwitchDayOrNight(newConfig);
    }

    private void notifySwitchDayOrNight(Configuration configuration) {
        int nightModeFlags = configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        switch (nightModeFlags) {
            case Configuration.UI_MODE_NIGHT_YES:
                UCarAdapter.getInstance().notifySwitchDayOrNight(UCarCommon.DayNightMode.NIGHT_MODE);
                break;
            case Configuration.UI_MODE_NIGHT_NO:
                UCarAdapter.getInstance().notifySwitchDayOrNight(UCarCommon.DayNightMode.DAY_MODE);
                break;
            case Configuration.UI_MODE_NIGHT_UNDEFINED:
                UCarAdapter.getInstance().notifySwitchDayOrNight(UCarCommon.DayNightMode.UNKNOWN_MODE);
                break;
        }
    }

    private void changeStatusBarColor(int color) {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().setStatusBarColor(color);
    }

    private void showAppCast(int appId, int width, int height, UCarCommon.AppState state, UCarCommon.DisplayMode displayMode, boolean isAllowedSwitchMode) {
        Log.i(TAG, "showAppCast");
        if (mIsWorkInNormalCast || (!mIsSupportAppFusionMultiTask && !mIsWorkInFusionWindowCast)) {
            if (!mIsWorkInNormalCast) {
                if (state == UCarCommon.AppState.STOPPED || state == UCarCommon.AppState.DESTROYED) {
                    /*
                     * DEMO由于同时只存在一个Surface所以将忽略isNeedShow为true,但state是STOPPED或者DESTROYED事件
                     * 当此时状态是STOPPED则代表应用已经不在前台被完全遮挡
                     * 当此时状态是DESTROYED则代表应用主进程已经退出，可能是被系统杀死或者是应用主动退出或者切换到主屏
                     */
                    return;
                }
            }
            int[] size = calcSurfaceWidthAndHeight(width, height);
            Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_SURFACE_FRAGMENT);
            if (fragment instanceof UCarSurfaceFragment) {
                UCarSurfaceFragment surfaceFragment = (UCarSurfaceFragment) fragment;
                surfaceFragment.setParams(mDeviceId, appId, size[0], size[1], mIsWorkInNormalCast, state);
                return;
            }
            UCarSurfaceFragment surfaceFragment = new UCarSurfaceFragment();
            surfaceFragment.setParams(mDeviceId, appId, size[0], size[1], mIsWorkInNormalCast, state);
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            if (fragment != null) {
                transaction.remove(fragment);
            }
            transaction.add(R.id.fl_root, surfaceFragment, TAG_SURFACE_FRAGMENT)
                    .commitNowAllowingStateLoss();
            changeStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.black));
        } else {
            UCarCommon.AppDetailInfo detailInfo = null;
            for (UCarCommon.AppDetailInfo info : mRemoteApps) {
                if (info.getGeneraIInfo().getAppId() == appId) {
                    detailInfo = info;
                    break;
                }
            }
            if (detailInfo == null) {
                /*
                 * 一般来说应用信息不会为空，但是在部分情况下，如MusicInfo中回调了未添加的应用Id，车机端去启动这个id的应用，
                 * 此时并没有获取过该应用的信息，车机可按照自身需要调用getAppDetailInfo方法去获取更新该应用信息，
                 * 此处直接构造空应用兜底，只支持对应工作模式的默认显示模式，保证能正常显示
                 */
                Log.w(TAG, "app info is null, make empty app: " + appId);
                detailInfo = new UCarCommon.AppDetailInfo(new UCarCommon.AppGeneralInfo(appId, "", UCarCommon.AppCategory.OTHER),
                        "",
                        UCarAdapter.getInstance().getMobileDevice(mDeviceId).getProductIcon(),
                        !mIsWorkInFusionWindowCast,
                        mIsWorkInFusionWindowCast);
            }
            if (mIsWorkInFusionWindowCast) {
                if (state == UCarCommon.AppState.STOPPED || state == UCarCommon.AppState.DESTROYED) {
                    /*
                     * DEMO由于同时只存在一个Surface所以将忽略isNeedShow为true,但state是STOPPED或者DESTROYED事件
                     * 当此时状态是STOPPED则代表应用已经不在前台被完全遮挡
                     * 当此时状态是DESTROYED则代表应用主进程已经退出，可能是被系统杀死或者是应用主动退出或者切换到主屏
                     */
                    return;
                }
                boolean isDefaultOrientation = mUCarConfig.getVideoDisplayHeight() < mUCarConfig.getVideoDisplayWidth() == height < width;
                UCarFloatingWindowManager.getInstance().show(mDeviceId, detailInfo, state, width, height, isDefaultOrientation, displayMode, isAllowedSwitchMode);
            } else {
                int[] size = calcSurfaceWidthAndHeight(width, height);
                UCarCastActivityManager.getInstance().startCastActivity(getApplicationContext(),
                        mIsLandscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                        mDeviceId, mMusicAppId, appId, detailInfo.getGeneraIInfo().getLabel(),
                        detailInfo.getIcon(), detailInfo.getGeneraIInfo().getCategory(), size[0], size[1], state);
            }
        }
    }

    private UCarCommon.AppCategory getAppCategory(int appId) {
        synchronized (mLock) {
            for (UCarCommon.AppDetailInfo appDetailInfo : mRemoteApps) {
                if (appDetailInfo.getGeneraIInfo().getAppId() == appId) {
                    return appDetailInfo.getGeneraIInfo().getCategory();
                }
            }
        }
        return null;
    }

    private int[] calcSurfaceWidthAndHeight(int width, int height) {
        Log.d(TAG, "calcSurfaceWidthAndHeight: width: " + width + ", height: " + height);
        // Demo实现的计算方式是保持投屏源比例情况下尽量铺满屏幕，HMI请按具体场景按比例进行计算显示区域大小
        int expectedWidth;
        int expectedHeight = height;
        float videoRatio = width * 1f / height;
        expectedWidth = Math.round(videoRatio * expectedHeight);
        if (expectedHeight != mOriginalFullDisplayHeight) {
            expectedWidth = Math.round(((float) mOriginalFullDisplayHeight / expectedHeight) * expectedWidth);
            expectedHeight = mOriginalFullDisplayHeight;
        }
        if (expectedWidth > mOriginalFullDisplayWidth) {
            expectedWidth = mOriginalFullDisplayWidth;
            expectedHeight = Math.round(mOriginalFullDisplayWidth / videoRatio);
        }
        return new int[]{expectedWidth, expectedHeight};
    }

    private boolean stopAppCast(boolean isCloseWindow) {
        Log.i(TAG, "stopAppCast");
        if (mIsWorkInNormalCast || (!mIsSupportAppFusionMultiTask && !mIsWorkInFusionWindowCast)) {
            Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_SURFACE_FRAGMENT);
            if (fragment instanceof UCarSurfaceFragment) {
                ((UCarSurfaceFragment) fragment).closeByRemote();
            }
            if (fragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .remove(fragment).commitNowAllowingStateLoss();
                return true;
            }
        } else if (mIsWorkInFusionWindowCast) {
            mHandler.removeCallbacks(mDelayContinueDispatchTouchRunnable);
            interceptTouchForAppStart(false);
            if (isCloseWindow && UCarFloatingWindowManager.getInstance().isCasting()) {
                //在镜像桌面模式投屏下，应用关闭后显示为手机图标，其他小窗模式关闭应用后直接隐藏窗口
                if (mIsWorkInMirrorLauncherWindowCast) {
                    UCarFloatingWindowManager.getInstance().switchShowMode(UCarFloatingWindowManager.APP_SHOW_MODE_MINIMIZE_PHONE);
                } else {
                    UCarFloatingWindowManager.getInstance().hide();
                }
            }
        } else {
            if (UCarCastActivityManager.getInstance().isCasting() &&
                    !UCarCastActivityManager.getInstance().isAppInvoking()) {
                backToForeground();
            }
        }
        return false;
    }

    private void showGuideFragment() {
        Log.i(TAG, "showGuideFragment");
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        Fragment surfaceFragment = getSupportFragmentManager().findFragmentByTag(TAG_SURFACE_FRAGMENT);
        if (surfaceFragment != null) {
            transaction.remove(surfaceFragment);
        }
        Fragment appListFragment = getSupportFragmentManager().findFragmentByTag(TAG_APP_LIST_FRAGMENT);
        if (appListFragment != null) {
            transaction.remove(appListFragment);
        }
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_GUIDE_FRAGMENT);
        UCarGuideFragment guideFragment;
        if (fragment instanceof UCarGuideFragment) {
            guideFragment = (UCarGuideFragment) fragment;
        } else {
            guideFragment = new UCarGuideFragment();
            if (fragment != null) {
                transaction.remove(fragment);
            }
            transaction.add(R.id.fl_root, guideFragment, TAG_GUIDE_FRAGMENT);
        }
        guideFragment.setParams(mHandler);
        transaction.commitNowAllowingStateLoss();
        changeStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.bg_color));
        UCarCastActivityManager.getInstance().clearAllApps(getApplicationContext());
        UCarFloatingWindowManager.getInstance().hide();
    }

    private boolean hideGuideFragment() {
        Log.i(TAG, "hideGuideFragment");
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_GUIDE_FRAGMENT);
        if (fragment != null) {
            getSupportFragmentManager().beginTransaction()
                    .remove(fragment).commitNowAllowingStateLoss();
            return true;
        }
        return false;
    }

    private void showAppListFragment(List<UCarPackageInfo> list) {
        List<SelectInfo> selectInfoList = new ArrayList<>();
        int virtualAppId = -1;
        if (mIsWorkInMirrorLauncherWindowCast) {
            virtualAppId = UCarAdapter.getInstance().getFusionWindowMode().getVirtualAppId();
            //移除应用列表中虚拟应用，模式对应的虚拟应用在模式列表中切换启动，其他虚拟应用由手机端主动回调，都不需要在应用列表中显示
            Iterator<UCarPackageInfo> iterator = list.iterator();
            while (iterator.hasNext()) {
                UCarPackageInfo uCarPackageInfo = iterator.next();
                UCarCommon.WorkMode workMode = UCarCommon.WorkMode.fromVirtualAppId(uCarPackageInfo.getId());
                if (workMode.isSupportMirrorLauncherWindowCast()) {
                    //virtualId与模式是单向多对一的关系，可能多个virtualId都属于同一个模式，但是一个模式只有一个可以主动启动的virtualId
                    //所有属于该模式的virtualId都不应该显示在应用列表中，同时需要把该模式能主动启动的virtualId更新到模式切换列表中
                    if (workMode.getVirtualAppId() == uCarPackageInfo.getId()) {
                        selectInfoList.add(new SelectInfo(workMode.getVirtualAppId(), uCarPackageInfo.getName()));
                    }
                    iterator.remove();
                }
            }
        }
        UCarFloatingWindowManager.getInstance().setModeList(selectInfoList, virtualAppId);

        Log.i(TAG, "showAppListFragment");
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_APP_LIST_FRAGMENT);
        Rect displayFrame = new Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(displayFrame);
        int fullDisplayWidth = displayFrame.width();
        int fullDisplayHeight = displayFrame.height();
        UCarCommon.MobileDevice mobileDevice = UCarAdapter.getInstance().getMobileDevice(mDeviceId);
        final String productName = mobileDevice.getProductName();
        final byte[] productIcon = mobileDevice.getProductIcon();
        if (fragment instanceof UCarAppListFragment) {
            ((UCarAppListFragment) fragment).setParams(getApplicationContext(), mHandler,
                    fullDisplayHeight, fullDisplayWidth, productName,
                    BitmapFactory.decodeByteArray(productIcon, 0, productIcon.length), list);
            return;
        }
        UCarAppListFragment appListFragment = new UCarAppListFragment();
        appListFragment.setParams(getApplicationContext(), mHandler,
                fullDisplayHeight, fullDisplayWidth, productName,
                BitmapFactory.decodeByteArray(productIcon, 0, productIcon.length), list);
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        if (fragment != null) {
            transaction.remove(fragment);
        }
        transaction.add(R.id.fl_root, appListFragment, TAG_APP_LIST_FRAGMENT)
                .commitNowAllowingStateLoss();
        changeStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.black));
        // 初次显示应用列表应主动调用暂停投屏以防止投屏数据持续推送
        pauseCastInConnectedIfNeed();
    }

    private void pauseCastInConnectedIfNeed() {
        //镜像桌面投屏模式下投屏成功后会直接启动小窗，不用再停止推流，防止停止后马上又start出现时序等异常
        if (mIsWorkInMirrorLauncherWindowCast) {
            return;
        }
        UCarAdapter.getInstance().pauseCast();
    }


    private void updateRemoteAppList() {
        Log.i(TAG, "updateRemoteAppList");
        runOnAsyncThread(() -> {
            final List<UCarPackageInfo> allPackages = new ArrayList<>();
            synchronized (mLock) {
                byte[] ucarIcon = null;
                for (int i = 0; i < mRemoteApps.size(); i++) {
                    UCarCommon.AppDetailInfo app = mRemoteApps.get(i);
                    if (app.getIcon() == null || app.getIcon().length == 0) {
                        if (ucarIcon == null) {
                            Bitmap bitmap = BitmapFactory.decodeResource(MainActivity.this.getResources(), R.drawable.ucar);
                            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
                            bitmap.recycle();
                            ucarIcon = outputStream.toByteArray();
                        }
                        app = new UCarCommon.AppDetailInfo(app.getGeneraIInfo(),
                                app.getPackageName(),
                                ucarIcon,
                                app.isSupportLandscape(),
                                app.isSupportPortrait());
                        mRemoteApps.set(i, app);
                    }

                    UCarPackageInfo info = new UCarPackageInfo();
                    info.setId(app.getGeneraIInfo().getAppId());
                    info.setIconSize(app.getIcon().length);
                    Bitmap APKIcon = BitmapFactory.decodeByteArray(app.getIcon(), 0, app.getIcon().length);
                    info.setIcon(APKIcon);
                    info.setPackageName(app.getPackageName());
                    info.setName(app.getGeneraIInfo().getLabel());
                    info.setCategory(app.getGeneraIInfo().getCategory());
                    allPackages.add(info);
                }
            }
            if (isFinishing() || isDestroyed()) {
                return;
            }
            runOnUiThread(() -> {
                if (mIsCastSucceed) {
                    if (mIsWorkInNormalCast) {
                        UCarAdapter.getInstance().startApp(
                                mDeviceId,
                                UCarCommon.WorkMode.NORMAL_CAST.getVirtualAppId(),
                                true
                        );
                    } else {
                        hideGuideFragment();
                        showAppListFragment(allPackages);
                        startDefaultMirrorLauncherWindowIfNeed();
                    }
                } else {
                    Log.w(TAG, "ucar device disconnected, ignore this operation");
                }
            });
        });
    }

    /**
     * 启动默认的镜像桌面的模式
     */
    private void startDefaultMirrorLauncherWindowIfNeed() {
        if (!mIsWorkInMirrorLauncherWindowCast) {
            return;
        }
        if (!isNeedStartDefaultWindow) {
            return;
        }
        isNeedStartDefaultWindow = false;
        UCarCommon.WorkMode workMode = UCarAdapter.getInstance().getFusionWindowMode();
        if (!workMode.isSupportMirrorLauncherWindowCast()) {
            Log.d(TAG, "startDefaultMultiModeWindowIfNeed current work mode not support multi mode window, not start: " + workMode);
            return;
        }
        boolean isUseDefaultOrientation = true;
        if (mIsWorkInFusionWindowCast) {
            if (mInterceptingAppStart) {
                Log.w(TAG, "startDefaultWindowMirrorModeIfNeed we must wait for the last app to start before we can continue to start app.");
                return;
            }
            if (mUCarConfig.getVideoDisplayHeight() <= mUCarConfig.getVideoDisplayWidth()) {
                isUseDefaultOrientation = false;
            }
        }
        UCarAdapter.getInstance().startApp(mDeviceId, workMode.getVirtualAppId(), isUseDefaultOrientation);
    }

    private void runOnAsyncThread(Runnable action) {
        if (!mService.isShutdown()) {
            mService.submit(action);
        } else {
            Log.e(TAG, "thread pool executor has been shutdown");
        }
    }

    public byte[] getBluetoothMac() {
        byte[] macBytes = new byte[CAR_ID_SIZE];
        BluetoothManager bluetoothManager = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        @SuppressLint("HardwareIds") String mac = bluetoothManager.getAdapter().getAddress();
        Log.i(TAG, "car mac:" + mac + ", is connected before: " +
                (UCarAdapter.getPhoneIdByBtMac(mac, getApplicationContext()) != null ? "true" : " false"));
        if (mac != null) {
            String[] strArr = mac.split(":");
            for (int i = 0; i < strArr.length; i++) {
                int value = Integer.parseInt(strArr[i], 16);
                macBytes[i] = (byte) value;
            }
        } else {
            Log.e(TAG, "Temporarily use random numbers as IDs, only for testing");
            mRandom.nextBytes(macBytes);
        }

        return macBytes;
    }

    private byte[] generateCarId() {
        /*
         * 目前使用蓝牙MAC地址作为车机的唯一标识符，如果无法获取，可以使用其它能够唯一标示车机的ID生成，
         * 但是需要初始化SDK时，设置不支持自动回连
         */
        SharedPreferences prefs = this.getSharedPreferences(CAR_ID_PREFS, Context.MODE_PRIVATE);
        String id = prefs.getString(CAR_ID_KEY, "");

        if (TextUtils.isEmpty(id)) {
            byte[] raw = getBluetoothMac();
            id = Base64.getEncoder().encodeToString(raw);
            prefs.edit().putString(CAR_ID_KEY, id).apply();
            Log.d(TAG, "raw id = " + Arrays.toString(raw));
        }
        Log.d(TAG, "id = " + id);

        return Base64.getDecoder().decode(id);
    }

    private void initDisplayMetrics() {
        /*
         * 这里仅是为了兼容部分车机上Demo程序不能全屏显示而采集的折中计算，强烈建议您根据真实屏幕信息，
         * 选定的投屏区域尺寸直接设置mDisplayDensityDpi，mFullDisplayWidth，mFullDisplayHeight，
         * mExpectedDisplayWidth， mExpectedDisplayWidth参数的值，而不是使用如下方式计算获取。
         */
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        Log.d(TAG, "device dpi = " + metrics.densityDpi);
        mDisplayDensityDpi = metrics.densityDpi;

        Rect displayFrame = new Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(displayFrame);
        mOriginalFullDisplayWidth = displayFrame.width();
        mOriginalFullDisplayHeight = displayFrame.height();
        Log.d(TAG, "display frame width = " + mOriginalFullDisplayWidth + ", height = " + mOriginalFullDisplayHeight);
        mFullDisplayWidth = (mOriginalFullDisplayWidth / ALIGNMENT) * ALIGNMENT;
        mFullDisplayHeight = (mOriginalFullDisplayHeight / ALIGNMENT) * ALIGNMENT;
        Log.d(TAG, "aligned width = " + mFullDisplayWidth + ", height = " + mFullDisplayHeight);

        mExpectedDisplayWidth = mFullDisplayWidth;
        mExpectedDisplayHeight = mFullDisplayHeight;
        Log.d(TAG, "use metrics: width = " + mExpectedDisplayWidth + ", height = " + mExpectedDisplayHeight
                + ", dpi = " + mDisplayDensityDpi);
    }

    private void initUCarSDK() {
        if (!sIsServiceInitialized) {
            initDisplayMetrics();
            byte[] mCarId = generateCarId();
            Log.d(TAG, "carId = " + Arrays.toString(mCarId));
            UCarConfig.Builder builder = new UCarConfig.Builder();
            StringBuilder virtualVin = new StringBuilder();
            for (byte b : mCarId) {
                virtualVin.append(String.format("%02X", b));
            }

            Log.d(TAG, "mUCarConfig=" + mUCarConfig + ", mFullDisplayWidth=" + mFullDisplayWidth + ", mFullDisplayHeight=" + mFullDisplayHeight
                    + ", mExpectedDpiByUser=" + mExpectedDpiByUser + ", mRealDpiByUser=" + mRealDpiByUser + ", mExpectedDisplayWidthByUser=" + mExpectedDisplayWidthByUser
                    + ", mExpectedDisplayHeightByUser=" + mExpectedDisplayHeightByUser + ", mExpectedFpsByUser=" + mExpectedFpsByUser + ", mIsSupportHevc=" + mIsSupportHevc
                    + ", mIsSupportAppFusion=" + mIsSupportAppFusion + ", mIsSupportAppFusionMultiTask=" + mIsSupportAppFusionMultiTask + ", mIsSupportFusionWindow=" + mIsSupportFusionWindow
                    + ", mFusionWindowMode=" + mFusionWindowMode);
            mUCarConfig = builder.setCarBrMac(mCarId)
                    .setDpi(mConfigure ? mExpectedDpiByUser : DISPLAY_DENSITY_DPI)
                    .setRealDpi(mConfigure ? mRealDpiByUser : mDisplayDensityDpi)
                    .setFps(mConfigure ? mExpectedFpsByUser : DISPLAY_FPS)
                    .setScreenWidth(mFullDisplayWidth)
                    .setScreenHeight(mFullDisplayHeight)
                    .setVideoDisplayWidth(mConfigure ? mExpectedDisplayWidthByUser : mExpectedDisplayWidth)
                    .setVideoDisplayHeight(mConfigure ? mExpectedDisplayHeightByUser : mExpectedDisplayHeight)
                    .setSmallWindowDisplayWidth(DEFAULT_SMALL_WINDOW_DISPLAY_WIDTH)
                    .setSmallWindowDisplayHeight(DEFAULT_SMALL_WINDOW_DISPLAY_HEIGHT)
                    .setSupportP2P(true)
                    .setSupportCamera(true)
                    .setUseCustomAudioRecord(false)
                    .setSupportSoftAP(mIsSupportApConnect)
                    .setSupportStereoRecord(true)
                    .setSupportLowLatencyDecodingMode(mIsDecodeOptimization)
                    .setSupportedWorkModes(new UCarCommon.WorkMode.Builder()
                            /*.setSupportFusionWindowCast(true, true, false)
                            .setSupportNormalCast(true)
                            .setSupportSimpleLauncherWindowCast(false)*/
                            .setSupportAppFullScreenCast(mIsSupportAppFusion)
                            .setSupportMirrorWindowCast(isSupportMirrorLauncherWindowCast())
                            .setSupportSimpleLauncherWindowCast(isSupportMirrorLauncherWindowCast())
                            .setSupportAppWindowCast(mIsSupportAppFusion && mIsSupportFusionWindow)
                            .setSupportMirrorWindowCast(true)
                            .setSupportShareNetwork(mIsSupportShareNetwork).build())
                    .setSupportPOINav(mIsSupportPOINavi)
                    .setSupportHevc(mIsSupportHevc)
                    .setAllowed5gChannels(mAllowed5GChannels)
                    .setVin(virtualVin.toString())
                    .build();

            boolean success = UCarAdapter.getInstance().init(getApplicationContext(),
                    mUCarConfig,
                    new ICarInitCallback() {
                        @Override
                        public void onInitSuccess() {
                            Log.i(TAG, "UCarAdapter init success");
                            sIsServiceInitialized = true;
                            registerCarEventListener();
                            mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
                            // 初始化成功后更新一次白天黑夜模式，后续模式改变后也需同步更新
                            notifySwitchDayOrNight(getResources().getConfiguration());
                        }

                        @Override
                        public void onInitFailed(int errorCode) {
                            Log.e(TAG, "UCarAdapter init failed");
                            mHandler.post(() -> handleConnectFailed(errorCode));
                        }
                    });

            if (!success) {
                Log.e(TAG, "init ucar sdk failed");
                finish();
            }
        }
    }

    private void backToHome() {
        if (mIsWorkInNormalCast) {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            startActivity(home);
        } else {
            //DEMO仅仅是为了模拟回到应用列表界面，如果融合应用投屏场景下，融合应用列表和车机launcher应用列表已融合在一起，此时应该回到launcher界面
            stopAppCast(true);
        }
    }

    private void backToForeground() {
        Intent foreground = new Intent(getApplicationContext(), MainActivity.class);
        foreground.addCategory(Intent.CATEGORY_LAUNCHER);
        foreground.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(foreground);
    }

    // 厂家需要通过其系统支持的方式获取方向盘按键事件
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (mIsWorkInNormalCast || !mIsSupportAppFusionMultiTask) {
            Log.i(TAG, "onKeyDown: " + event.toString());
            UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN,
                    UCarCommon.KeyCodeType.fromInt(event.getKeyCode()), event.getMetaState());
        }
        return super.onKeyDown(keyCode, event);
    }

    // 厂家需要通过其系统支持的方式获取方向盘按键事件
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (mIsWorkInNormalCast || !mIsSupportAppFusionMultiTask) {
            Log.i(TAG, "onKeyUp: " + event.toString() + ", event action: " + event.getAction() + ". event key code: " + event.getKeyCode());
            UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP,
                    UCarCommon.KeyCodeType.fromInt(event.getKeyCode()), event.getMetaState());
        }
        return super.onKeyUp(keyCode, event);
    }
}