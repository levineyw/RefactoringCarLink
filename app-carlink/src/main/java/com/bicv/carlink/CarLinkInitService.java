package com.bicv.carlink;

import static com.bicv.carlink.Constants.CARLINK_CONNECT_STATUS;
import static com.bicv.carlink.Constants.EVENT_KEY_CONNECT_STATUS_CHANGED;
import static com.bicv.carlink.Constants.EVENT_KEY_DISCONNECT_DEVICE;
import static com.bicv.carlink.Constants.MSG_ACCEPT_CALL_CLICKED;
import static com.bicv.carlink.Constants.MSG_CLOSE_PROGRESS;
import static com.bicv.carlink.Constants.MSG_CONNECT_BLUETOOTH_DEVICE;
import static com.bicv.carlink.Constants.MSG_END_CALL_CLICKED;
import static com.bicv.carlink.Constants.MSG_EXIT_GUID_FRAGMENT;
import static com.bicv.carlink.Constants.MSG_IN_CALL_CLICKED;
import static com.bicv.carlink.Constants.MSG_ON_CONNECT_STATE_CHANGED;
import static com.bicv.carlink.Constants.MSG_REMOTE_APP_CLICKED;
import static com.bicv.carlink.Constants.MSG_SHOW_PIN_CODE;
import static com.bicv.carlink.Constants.MSG_SHOW_PROGRESS;
import static com.bicv.carlink.Constants.MSG_START_ADVERTISE_SCAN_DEVICE;
import static com.bicv.carlink.Constants.MSG_STOP_ADVERTISE_SCAN_DEVICE;
import static com.bicv.carlink.Constants.MSG_SUPPORTED_WORK_MODE;
import static com.bicv.carlink.Constants.MSG_UNSUPPORTED_WORK_MODE;
import static com.bicv.carlink.Constants.MSG_UPDATE_MUSIC_INFO;
import static com.bicv.carlink.Constants.MSG_UPDATE_NAVIGATION_INFO;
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

import android.app.Service;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.bicv.carlink.CarBt.CarBtConnector;
import com.bicv.carlink.CarBt.CarBtInfo;
import com.bicv.carlink.app.floating.UCarFloatingWindowManager;
import com.bicv.carlink.app.multi.UCarCastActivityManager;
import com.bicv.carlink.data.TspRepository;
import com.bicv.carlink.data.bean.CarLinkBean;
import com.bicv.carlink.event.Events;
import com.bicv.carlink.library_aidl.IAppInForegroundCallback;
import com.bicv.carlink.library_aidl.IAppListCallback;
import com.bicv.carlink.library_aidl.ICallInfoCallback;
import com.bicv.carlink.library_aidl.ICarLinkService;
import com.bicv.carlink.library_aidl.IConnectPhoneCallback;
import com.bicv.carlink.library_aidl.IDeviceHistoryBean;
import com.bicv.carlink.library_aidl.IDeviceHistoryCallback;
import com.bicv.carlink.library_aidl.IDeviceHistoryListBean;
import com.bicv.carlink.library_aidl.IDisconnectPhoneCallback;
import com.bicv.carlink.library_aidl.IMediaInfoCallback;
import com.bicv.carlink.library_aidl.IMobileDeviceBean;
import com.bicv.carlink.library_aidl.INavInfoCallback;
import com.bicv.carlink.library_aidl.MusicInfoBean;
import com.bicv.carlink.library_aidl.UCarPackageInfoBean;
import com.bicv.carlink.manager.ConnectionManager;
import com.bicv.carlink.manager.ThreadPoolManager;
import com.bicv.carlink.notification.CarNotificationManager;
import com.bicv.carlink.record.CustomAudioRecordListener;
import com.bicv.carlink.sensor.CarSensorManager;
import com.bicv.carlink.util.AppCategoryUtil;
import com.bicv.carlink.util.CommonUtils;
import com.bicv.carlink.util.KLog;
import com.bicv.carlink.util.app.AppUtils;
import com.bicv.carlink.widget.UCarCallWindow;
import com.bicv.carlink.widget.UCarIntentNotificationWindow;
import com.bicv.carlink.widget.UCarNaviNotificationWindow;
import com.jeremyliao.liveeventbus.LiveEventBus;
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

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

public class CarLinkInitService extends Service {

    private static final String TAG = CarLinkInitService.class.getSimpleName();

    private UCarConfig mUCarConfig;
    private static boolean sIsServiceInitialized = false;
    private int mFullDisplayWidth;
    private int mOriginalFullDisplayWidth;
    private int mFullDisplayHeight;
    private int mOriginalFullDisplayHeight;
    private int mExpectedDisplayWidth;
    private int mExpectedDisplayHeight;
    private int mDisplayDensityDpi;
    private boolean mConfigure = false;
    private int mExpectedDisplayWidthByUser = 0;
    private int mExpectedDisplayHeightByUser = 0;
    private int mExpectedDpiByUser = 0;
    private int mRealDpiByUser = 0;
    private int mExpectedFpsByUser = Constants.DISPLAY_FPS;
    private boolean mIsSupportHevc = false;
    private boolean mIsSupportAppFusion = true;
    private boolean mIsSupportAppFusionMultiTask = false;
    private boolean mIsSupportFusionWindow = true;
    private int mFusionWindowMode = Constants.FUSION_WINDOW_MODE_NORMAL;
    private boolean mIsSupportShareNetwork = true;
    private boolean mIsSupportApConnect = true;
    private boolean mIsSupportPOINavi = true;
    private boolean mIsLandscape = true;
    private boolean mIsShowDebugPanel = true;
    private boolean mIsDecodeOptimization = false;
    private int[] mAllowed5GChannels = Constants.DEFAULT_ALLOWED_5G_CHANNELS; //车机支持的5G信道;
    private final ArrayList<UCarCommon.AppDetailInfo> mRemoteApps = new ArrayList<>();
    private final Object mLock = new Object();
    private final Object mWaitDisconnectLock = new Object();
    //是否工作在普通投屏模式
    private boolean mIsWorkInNormalCast = false;
    //是否工作在融合小窗投屏模式
    private boolean mIsWorkInFusionWindowCast = false;
    /**
     * 是否工作在镜像桌面小窗投屏模式
     */
    private boolean mIsWorkInMirrorLauncherWindowCast = false;
    private boolean mInterceptingAppStart = false;
    private CarBtConnector mCarBtConnector;
    private String mPendingDeviceMac;
    private final List<CarBtInfo> mBtDevices = new ArrayList<>();
    private volatile boolean mIsDisconnectByConnectExpectPhone = false;
    private boolean mIsAutoReconnecting = false; // 异常断开后自动重连状态标志
    private boolean isDisconnectByUser;
    private boolean isCarLinkConnected;
    private volatile boolean mIsCastSucceed = false;
    private volatile boolean mIsAdvertiseStarted = false; // 防止重复启动广播的标志
    private boolean isUserCancelledConnection = false; // 用户主动取消连接尝试的标志
    private boolean mIsActivityOnForeground = false; // 应用在前台显示
    private boolean isConnecting = false; // CarLink正在连接
    private boolean isDisconnecting = false; // CarLink正在断开连接

    private ICarConnectListener mConnectCallback;
    private IPhoneDataListener mPhoneDataCallback;
    private ISensorControlListener mSensorControlListener;
    private ICameraInfoListener mCameraInfoCallback;
    private ICarAudioRecorderListener mAudioRecorderListener;
    private CarNotificationManager.CarNotificationListener mCarNotificationListener;
    private CarSensorManager.CarSensorListener mCarSensorListener;
    private String mDeviceId;
    private String receivedIntentDeviceId;
    private final UCarCommon.PhoneStateInfo mPhoneStateInfo = new UCarCommon.PhoneStateInfo();
    private final ExecutorService mService = Executors.newSingleThreadExecutor();
    private UCarNaviNotificationWindow mNaviNotificationWindow;
    private UCarCallWindow mCallWindow;
    private UCarIntentNotificationWindow mIntentNotificationWindow;

    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case MSG_ON_CONNECT_STATE_CHANGED:
                    /*handleConnectStateChangedMessage(msg);*/
                    break;
                case MSG_START_ADVERTISE_SCAN_DEVICE:
                    /*cancelConnectExpectPhone();
                    UCarAdapter.getInstance().startAdvertise();
                    UCarAdapter.getInstance().enableUsbDeviceDetection(true);*/
                    break;
                case MSG_STOP_ADVERTISE_SCAN_DEVICE:
                    /*cancelConnectExpectPhone();
                    UCarAdapter.getInstance().stopAdvertise();
                    UCarAdapter.getInstance().enableUsbDeviceDetection(false);*/
                    break;
                case MSG_SHOW_PROGRESS:
                    /*Bundle data = (Bundle) msg.obj;
                    String modelName = data.getString(Constants.KEY_DEVICE_NAME);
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
                    }*/
                    break;
                case MSG_CLOSE_PROGRESS:
                    /*mProgress.hide();*/
                    break;
                case MSG_SHOW_PIN_CODE:
                    /*Bundle args = (Bundle) msg.obj;
                    String pinCode = args.getString("PIN_CODE");
                    String deviceName = args.getString("DEVICE_NAME");
                    Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_GUIDE_FRAGMENT);
                    if (fragment instanceof UCarGuideFragment) {
                        UCarGuideFragment guideFragment = (UCarGuideFragment) fragment;
                        guideFragment.updateUI(pinCode, deviceName, mPrimaryHint);
                    }*/
                    break;
                case MSG_EXIT_GUID_FRAGMENT:
                    /*finish();*/
                    break;
                case MSG_IN_CALL_CLICKED:
                    if (!mIsActivityOnForeground) {
                        CommonUtils.backToForeground(getBaseContext());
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
                    /*tryStartApp(msg.arg1);*/
                    break;
                case MSG_UPDATE_MUSIC_INFO:
                    /*updateMusicInfo((UCarCommon.MusicInfo) msg.obj);*/
                    break;
                case MSG_UPDATE_NAVIGATION_INFO:
                    /*updateNavigationInfo((UCarCommon.NavigationInfo) msg.obj);*/
                    break;
                case MSG_CONNECT_BLUETOOTH_DEVICE:
                    if (mCarBtConnector != null) {
                        mPendingDeviceMac = (String) msg.obj;
                        mCarBtConnector.tryConnectDevice(mPendingDeviceMac);
                    }
                    break;
                case MSG_UNSUPPORTED_WORK_MODE:
                    /*handleUnSupportWorkMode();*/
                    break;
                case MSG_SUPPORTED_WORK_MODE:
                    /*handleSupportedWorkMode(UCarCommon.WorkMode.fromInt(msg.arg1));*/
                    break;
                default:
                    break;
            }
        }
    };

    private final RemoteCallbackList<IAppListCallback> appListCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<IMediaInfoCallback> mediaInfoCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<IConnectPhoneCallback> connectStatusCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<IDeviceHistoryCallback> deviceHistoryCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<ICallInfoCallback> callInfoCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<INavInfoCallback> navInfoCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<IAppInForegroundCallback> appInForegroundCallbacks = new RemoteCallbackList<>();
    private final RemoteCallbackList<IDisconnectPhoneCallback> disconnectPhoneCallbacks = new RemoteCallbackList<>();


    private final ICarLinkService.Stub mBinder = new ICarLinkService.Stub() {

        @Override
        public void registerAppListCallback(IAppListCallback callback) throws RemoteException {
            if (callback != null) {
                appListCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterAppListCallback(IAppListCallback callback) throws RemoteException {
            if (callback != null) {
                appListCallbacks.unregister(callback);
            }
        }

        @Override
        public void registerMediaInfoCallback(IMediaInfoCallback callback) throws RemoteException {
            if (callback != null) {
                mediaInfoCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterMediaInfoCallback(IMediaInfoCallback callback) throws RemoteException {
            if (callback != null) {
                mediaInfoCallbacks.unregister(callback);
            }
        }

        @Override
        public void registerConnectStatusCallback(IConnectPhoneCallback callback) throws RemoteException {
            if (callback != null) {
                connectStatusCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterConnectStatusCallback(IConnectPhoneCallback callback) throws RemoteException {
            if (callback != null) {
                connectStatusCallbacks.unregister(callback);
            }
        }

        @Override
        public void registerDeviceHistoryCallback(IDeviceHistoryCallback callback) throws RemoteException {
            if (callback != null) {
                deviceHistoryCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterDeviceHistoryCallback(IDeviceHistoryCallback callback) throws RemoteException {
            if (callback != null) {
                deviceHistoryCallbacks.unregister(callback);
            }
        }

        @Override
        public void registerCallInfoCallback(ICallInfoCallback callback) throws RemoteException {
            if (callback != null) {
                callInfoCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterCallInfoCallback(ICallInfoCallback callback) throws RemoteException {
            if (callback != null) {
                callInfoCallbacks.unregister(callback);
            }
        }

        @Override
        public void registerNavInfoCallback(INavInfoCallback callback) throws RemoteException {
            if (callback != null) {
                navInfoCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterNavInfoCallback(INavInfoCallback callback) throws RemoteException {
            if (callback != null) {
                navInfoCallbacks.unregister(callback);
            }
        }

        @Override
        public void registerAppInForegroundCallback(IAppInForegroundCallback callback) throws RemoteException {
            if (callback != null) {
                appInForegroundCallbacks.register(callback);
            }
        }

        @Override
        public void unregisterAppInForegroundCallback(IAppInForegroundCallback callback) throws RemoteException {
            if (callback != null) {
                appInForegroundCallbacks.unregister(callback);
            }
        }

        @Override
        public boolean isConnected() throws RemoteException {
            return isCarLinkConnected;
        }

        @Override
        public void startApp(int appId) throws RemoteException {
            KLog.d("startApp: " + appId);

            String deviceId = TspRepository.getInstance().getDeviceId();
            List<UCarCommon.AppGeneralInfo> appList = UCarAdapter.getInstance().getAppList(deviceId);
            KLog.d("应用列表获取成功，数量: " + appList.size());

            UCarCommon.AppCategory appCategory = null;
            for (UCarCommon.AppGeneralInfo app : appList) {
                if (app.getAppId() == appId) {
                    appCategory = app.getCategory();
                    break;
                }
            }
            KLog.d("找到要打开的应用类别: " + appCategory);

            if (AppUtils.getLimitDrivingWatchVideoSwitchStatus()) {
                KLog.d("已开启行车限制开关");
                if (appCategory != null) {
                    KLog.d("应用类别不为空，检查是否为媒体，并且车辆档位状态不为P档");
                    if ((appCategory == UCarCommon.AppCategory.MEDIA) &&
                            !TspRepository.getInstance().getVehicleGearIsP() &&
                            TspRepository.getInstance().getVehicleGear() != 0 &&
                            TspRepository.getInstance().getVehicleGear() != -1) {

                        /*if (TspRepository.getInstance().getDontRestrictionForever()) {
                            KLog.d("已勾选不再提醒，不显示行车限制弹窗");
                            LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constants.EVENT_KEY_START_APP, appId));
                        } else {
                            KLog.d("当前应用是音乐，未勾选不再提醒，退出应用并弹窗");
                            LiveEventBus.get(CarLinkRestrictionEvent.class).post(new CarLinkRestrictionEvent(Constant.EVENT_KEY_TRAFFIC_RESTRICTION, appId, true));
                        }*/
                    } else if ((appCategory == UCarCommon.AppCategory.VIDEO ||
                            appCategory == UCarCommon.AppCategory.NEWS ||
                            appCategory == UCarCommon.AppCategory.MEETING) &&
                            !TspRepository.getInstance().getVehicleGearIsP() &&
                            TspRepository.getInstance().getVehicleGear() != 0 &&
                            TspRepository.getInstance().getVehicleGear() != -1) {
                        KLog.d("当前应用是视频或新闻或会议，退出应用并弹窗");
                        /*LiveEventBus.get(CarLinkRestrictionEvent.class).post(new CarLinkRestrictionEvent(Constant.EVENT_KEY_TRAFFIC_RESTRICTION, appId, false));*/
                    } else {
                        KLog.d("当前应用不是游戏或视频或音乐，或车辆齿轮状态为P档，未执行弹窗操作，直接进应用\n具体原因：分类：" + appCategory + "、是否是P档：" +
                                TspRepository.getInstance().getVehicleGearIsP() + "、什么档：" + TspRepository.getInstance().getVehicleGear());
                        /*LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));*/
                    }
                } else {
                    KLog.d("无法获取应用类别");
                    /*LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));*/
                }
            } else {
                KLog.d("没开行车限制开关，不用管应用分类和档位");
                /*LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));*/
            }
        }

        @Override
        public void getAppList() throws RemoteException {
            ThreadPoolManager.getInstance().execute(() -> {
                final List<UCarPackageInfoBean> allPackages = new ArrayList<>();
                synchronized (mLock) {
                    for (UCarCommon.AppDetailInfo app : mRemoteApps) {
                        UCarPackageInfoBean info = new UCarPackageInfoBean();
                        info.setId(app.getGeneraIInfo().getAppId());
                        if (app.getIcon() != null && app.getIcon().length > 0) {
                            info.setIconSize(app.getIcon().length);
                            Bitmap APKIcon = BitmapFactory.decodeByteArray(app.getIcon(), 0, app.getIcon().length);
                            info.setIcon(APKIcon);
                            info.setAppCategory(app.getGeneraIInfo().getCategory().ordinal());
                        }
                        info.setPackageName(app.getPackageName());
                        info.setName(app.getGeneraIInfo().getLabel());
                        allPackages.add(info);
                    }
                }

                notifyRemoteCallbacks(
                        appListCallbacks,
                        allPackages,
                        (callback, appList) -> {
                            try {
                                callback.onAppListReceived(appList);
                            } catch (RemoteException e) {
                                Log.e(TAG, "Error invoking nav info callback", e);
                            }
                        });
            });
        }

        @Override
        public IDeviceHistoryBean getDeviceHistory() throws RemoteException {
            CarLinkBean.DeviceHistoryBean deviceHistoryBean = null;
            try {
                deviceHistoryBean = TspRepository.getInstance().getDeviceHistoryFromDB();
                KLog.d("getDeviceHistory - 成功获取数据, timeStamp: " + deviceHistoryBean.getTimeStamp() + ", dataSize: " + deviceHistoryBean.getData().size());
            } catch (Exception e) {
                KLog.e("getDeviceHistory - 获取设备历史数据异常", e);
            } finally {
                if(deviceHistoryBean == null) {
                    deviceHistoryBean = new CarLinkBean.DeviceHistoryBean(-1, new ArrayList<>());
                }
            }

            return deviceHistoryBean.toIDeviceHistoryBean();
        }



        @Override
        public void connectPhone(String deviceAddress) throws RemoteException {
            KLog.d("connectPhone: " + deviceAddress);
            ThreadPoolManager.getInstance().execute(() -> {
                // 等待断开连接完成
                if (isDisconnecting) {
                    KLog.d("connectPhone: 正在断开连接中，等待断开完成...");
                    int waitCount = 0;
                    while (isDisconnecting && waitCount < 50) { // 最多等待5秒
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                        waitCount++;
                    }

                    if (isDisconnecting) {
                        KLog.w("connectPhone: 等待断开连接超时，取消连接操作");
                        return;
                    }
                    KLog.d("connectPhone: 断开连接完成，继续连接流程");
                }

                // 检查是否正在连接
                if (isConnecting) {
                    KLog.w("connectPhone: 正在连接中，请勿重复操作");
                    return;
                }

                // 如果当前已连接且设备相同，无需重复连接
                if (TspRepository.getInstance().getIsConnected() &&
                        TspRepository.getInstance().getDeviceId().equals(deviceAddress)) {
                    KLog.d("connectPhone: 设备已连接，无需重复连接");
                    return;
                }

                isConnecting = true;
                UCarAdapter.getInstance().stopAdvertise();

                Intent intent = new Intent(getBaseContext(), MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.putExtra("device_id", deviceAddress);
                getBaseContext().startActivity(intent);

                // 连接操作启动后重置状态（实际连接状态通过连接回调来管理）
                ThreadPoolManager.getInstance().execute(() -> {
                    try {
                        Thread.sleep(1000); // 给连接流程一些时间
                        isConnecting = false;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            });
        }

        @Override
        public void disconnectPhone() throws RemoteException {
            KLog.d("disconnectPhone");

            // 检查是否正在连接
            if (isConnecting) {
                KLog.w("disconnectPhone: 正在连接中，请先等待连接完成");
                return;
            }

            // 如果当前未连接，无需断开
            if (!TspRepository.getInstance().getIsConnected()) {
                KLog.d("disconnectPhone: 设备未连接，无需断开");
                return;
            }

            isDisconnecting = true;

            // 通过LiveEventBus发送断开连接事件，确保静默服务也能收到
            LiveEventBus.get(Events.CarLinkNormalEventEvent.class).post(new Events.CarLinkNormalEventEvent(Constants.EVENT_KEY_DISCONNECT));

            UCarAdapter.getInstance().disconnect();
        }

        @Override
        public void disconnectPhoneWithCallback(IDisconnectPhoneCallback callback) throws RemoteException {
            if (callback != null) {
                disconnectPhoneCallbacks.register(callback);
            }

            // 检查是否正在连接
            if (isConnecting) {
                KLog.w("disconnectPhoneWithCallback: 正在连接中，请先等待连接完成");
                return;
            }

            // 如果当前未连接，无需断开
            if (!TspRepository.getInstance().getIsConnected()) {
                KLog.d("disconnectPhoneWithCallback: 设备未连接，无需断开");
                // TODO 待完善
                /*callback?.onSuccess()*/
                return;
            }

            KLog.d("start disconnectPhoneWithCallback");
            isDisconnecting = true;

            // 通过LiveEventBus发送断开连接事件，确保静默服务也能收到
            // TODO 待完善
            /*LiveEventBus.get(CarLinkNormalEventEvent::class.java).post(CarLinkNormalEventEvent(EVENT_KEY_DISCONNECT))*/

            UCarAdapter.getInstance().disconnect();
        }

        @Override
        public void deleteConnectPhoneFromHistory(String deviceAddress) throws RemoteException {

        }

        @Override
        public void callStarted() throws RemoteException {

        }

        @Override
        public void callEnded() throws RemoteException {

        }

        @Override
        public void sendCarLinkKeyEvent(int keyEvent, int keyCode) throws RemoteException {

        }

        @Override
        public IMobileDeviceBean getMobileDeviceInfo() throws RemoteException {
            return null;
        }

        @Override
        public MusicInfoBean getMediaInfo() throws RemoteException {
            return null;
        }
    };

    /**
     * 泛型方法：遍历并执行回调列表中的所有回调
     *
     * @param callbacks 回调列表，类型为 RemoteCallbackList<T>
     * @param action    回调执行的具体操作，类型为 BiConsumer<T, List<?>>
     * @param dataList  传递给回调的数据列表
     * @param <T>       回调接口的类型
     */
    private <T extends IInterface, D> void notifyRemoteCallbacks(
            RemoteCallbackList<T> callbacks,
            D dataList,
            BiConsumer<T, D> action
    ) {

        final int count = callbacks.beginBroadcast();
        try {
            for (int i = 0; i < count; i++) {
                T callback = callbacks.getBroadcastItem(i);
                if (callback != null) {
                    action.accept(callback, dataList);
                }
            }
        } finally {
            callbacks.finishBroadcast();
        }
    }


    @Override
    public void onCreate() {
        super.onCreate();

        initCarBtConnector();
        initCarBtDevices();
        mHandler.postDelayed(this::initUCarSDK, Constants.DELAY_TIME_MS);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    private void initUCarSDK() {
        if (!sIsServiceInitialized) {
            initDisplayMetrics();
            byte[] mCarId = CommonUtils.generateCarId(getBaseContext());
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
                    .setDpi(mConfigure ? mExpectedDpiByUser : Constants.DISPLAY_DENSITY_DPI)
                    .setRealDpi(mConfigure ? mRealDpiByUser : mDisplayDensityDpi)
                    .setFps(mConfigure ? mExpectedFpsByUser : Constants.DISPLAY_FPS)
                    .setScreenWidth(mFullDisplayWidth)
                    .setScreenHeight(mFullDisplayHeight)
                    .setVideoDisplayWidth(mConfigure ? mExpectedDisplayWidthByUser : mExpectedDisplayWidth)
                    .setVideoDisplayHeight(mConfigure ? mExpectedDisplayHeightByUser : mExpectedDisplayHeight)
                    .setSmallWindowDisplayWidth(Constants.DEFAULT_SMALL_WINDOW_DISPLAY_WIDTH)
                    .setSmallWindowDisplayHeight(Constants.DEFAULT_SMALL_WINDOW_DISPLAY_HEIGHT)
                    .setSupportP2P(true)
                    .setSupportCamera(true)
                    .setUseCustomAudioRecord(false)
                    .setSupportSoftAP(mIsSupportApConnect)
                    .setSupportStereoRecord(true)
                    .setSupportLowLatencyDecodingMode(mIsDecodeOptimization)
                    .setSupportedWorkModes(new UCarCommon.WorkMode.Builder()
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
                            CommonUtils.notifySwitchDayOrNight(getResources().getConfiguration());
                        }

                        @Override
                        public void onInitFailed(int errorCode) {
                            Log.e(TAG, "UCarAdapter init failed");
                            mHandler.post(() -> handleConnectFailed(errorCode));
                        }
                    });

            if (!success) {
                Log.e(TAG, "init ucar sdk failed");
                /*finish();*/
                handleInitSDKFailed();
            }
        }
    }

    private boolean isSupportMirrorLauncherWindowCast() {
        return mIsSupportAppFusion
                && mIsSupportFusionWindow
                && (mFusionWindowMode == Constants.FUSION_WINDOW_MODE_MIRROR || mFusionWindowMode == Constants.FUSION_WINDOW_MODE_CUSTOM);
    }

    private void handleConnectFailed(int errorCode) {
        Log.i(TAG, "ucar connect failed, error code:" + errorCode);
        // TODO handle connect failed, e.x. showing a failed dialog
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
                args.putString(Constants.KEY_PIN_CODE, pinCode);
                args.putString(Constants.KEY_DEVICE_NAME, carDeviceName);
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
                data.putString(Constants.KEY_ID, deviceID);
                data.putString(Constants.KEY_DEVICE_NAME, UCarAdapter.getInstance().getMobileDevice(mDeviceId).getModel());
                data.putInt(Constants.KEY_PROGRESS, progress);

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
                            ThreadPoolManager.getInstance().execute(() -> {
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
                            // TODO hide guide fragment
                            /*hideGuideFragment();*/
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
                    // TODO show cast fragment
                    /*showAppCast(appId, expectDisplayWidth, expectDisplayHeight, state, displayMode, isAllowedSwitchMode);*/
                } else {
                    if (state == UCarCommon.AppState.DESTROYED) {
                        UCarCastActivityManager.getInstance().closeApp(appId);
                    }
                    // TODO stop cast fragment
                    /*stopAppCast(state == UCarCommon.AppState.DESTROYED
                            || (state == UCarCommon.AppState.STOPPED && !UCarFloatingWindowManager.getInstance().isPreOrShowingMinimize()));*/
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
                        // TODO show call window
                        /*if (mCallWindow == null) {
                            mCallWindow = new UCarCallWindow(MainActivity.this, mHandler);
                        }
                        mCallWindow.update(callInfo);*/
                    } else {
                        //TODO: 恢复显示蓝牙电话浮窗
                    }
                } else {
                    if (!mIsWorkInNormalCast) {
                        //TODO: 隐藏已显示的蓝牙电话浮窗，并禁止蓝牙电话浮窗显示出来
                    }
                    // TODO hide call window
                    /*if (mCallWindow != null) {
                        mCallWindow.hide();
                    }*/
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
                // TODO change share network state
                /*changeShareNetworkState(isStart,true);*/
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
                            new UCarCommon.CameraInfo(Constants.CAMERA_ID, Constants.CAMERA_NAME, UCarCommon.LensFacing.LENS_FACING_BACK);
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
                    mIntentNotificationWindow = new UCarIntentNotificationWindow(getBaseContext());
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

    private void startApp(int appId, boolean isUseDefaultOrientation) {
        if (!mIsWorkInNormalCast && !mIsWorkInFusionWindowCast && mIsSupportAppFusionMultiTask) {
            UCarCastActivityManager.getInstance().setAppInvoking(appId);
        }
        UCarAdapter.getInstance().startApp(mDeviceId, appId, isUseDefaultOrientation);
    }

    private void interceptTouchForAppStart(boolean intercept) {
        Log.d(TAG, "interceptTouchForAppStart. intercept: " + intercept);
        // TODO intercept touch for app start
        /*mInterceptingAppStart = intercept;
        UCarInterceptTouchLayout touchLayout = findViewById(R.id.fl_root);
        touchLayout.setInterceptTouch(intercept);
        mHandler.removeCallbacks(mDelayContinueDispatchTouchRunnable);
        if (intercept) {
            mHandler.postDelayed(mDelayContinueDispatchTouchRunnable, START_APP_TIMEOUT);
        }*/
    }

    private void handleNotificationRemoved(List<Integer> notificationIds) {
        CarNotificationManager.getInstance().remove(notificationIds);
    }

    private void handleNotificationAdded(UCarNotification notification) {
        CarNotificationManager.getInstance().add(notification);
    }

    private void handlePOIReceived(UCarCommon.POIAddress address) {
        mNaviNotificationWindow.add(address);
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

    private void handleInitSDKFailed() {
        // TODO: 添加初始化失败处理逻辑
    }

    private void initDisplayMetrics() {
        /*
         * 这里仅是为了兼容部分车机上Demo程序不能全屏显示而采集的折中计算，强烈建议您根据真实屏幕信息，
         * 选定的投屏区域尺寸直接设置mDisplayDensityDpi，mFullDisplayWidth，mFullDisplayHeight，
         * mExpectedDisplayWidth， mExpectedDisplayWidth参数的值，而不是使用如下方式计算获取。
         */
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        windowManager.getDefaultDisplay().getRealMetrics(metrics);
        Log.d(TAG, "device dpi = " + metrics.densityDpi);
        mDisplayDensityDpi = metrics.densityDpi;

        Rect displayFrame = new Rect();
        windowManager.getDefaultDisplay().getRectSize(displayFrame);
        mOriginalFullDisplayWidth = displayFrame.width();
        mOriginalFullDisplayHeight = displayFrame.height();
        Log.d(TAG, "display frame width = " + mOriginalFullDisplayWidth + ", height = " + mOriginalFullDisplayHeight);
        mFullDisplayWidth = (mOriginalFullDisplayWidth / Constants.ALIGNMENT) * Constants.ALIGNMENT;
        mFullDisplayHeight = (mOriginalFullDisplayHeight / Constants.ALIGNMENT) * Constants.ALIGNMENT;
        Log.d(TAG, "aligned width = " + mFullDisplayWidth + ", height = " + mFullDisplayHeight);

        mExpectedDisplayWidth = mFullDisplayWidth;
        mExpectedDisplayHeight = mFullDisplayHeight;
        Log.d(TAG, "use metrics: width = " + mExpectedDisplayWidth + ", height = " + mExpectedDisplayHeight
                + ", dpi = " + mDisplayDensityDpi);
    }

    private void initCarBtConnector() {
        if (mCarBtConnector == null) {
            mCarBtConnector = new CarBtConnector(getBaseContext(), (state, address) -> {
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
                            ThreadPoolManager.getInstance().execute(() -> startExpectAdvertise(info.getDeviceMac()));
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
                // TODO: update drawer connection state
                /*updateDrawerConnectionState();*/
            });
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
                        mWaitDisconnectLock.wait(Constants.WAIT_DISCONNECT_TIME_MS);
                    } catch (InterruptedException e) {
                        Log.e(TAG, "wait for disconnect error.", e);
                        return;
                    }
                }
            }
        }
        mHandler.post(() -> {
            for (CarBtInfo info : mBtDevices) {
                if (TextUtils.equals(mPendingDeviceMac, info.getDeviceMac())) {
                    info.setCarlinkConnectState(CarBtInfo.CARLINK_CONNECT_STATE_START_ADV);
                } else {
                    info.setCarlinkConnectState(CarBtInfo.CARLINK_CONNECT_STATE_DISCONNECT);
                }
            }
            // TODO navi to guide fragment
            /*mPrimaryHint = String.format(getString(R.string.starting_expect_advertise), mCarBtConnector.getDeviceName(mac));
            Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_GUIDE_FRAGMENT);
            if (fragment instanceof UCarGuideFragment) {
                UCarGuideFragment guideFragment = (UCarGuideFragment) fragment;
                guideFragment.updateUI(null, null, mPrimaryHint);
            }
            mDrawerLayout.closeDrawer();*/
            UCarAdapter.getInstance().startAdvertise(phoneId);
            mIsDisconnectByConnectExpectPhone = false;
        });
    }

    private void initCarBtDevices() {
        Log.d(TAG, "initCarBtDevices");
        if (mCarBtConnector != null) {
            ThreadPoolManager.getInstance().execute(() -> {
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
                mBtDevices.clear();
                mBtDevices.addAll(list);
                // TODO: update drawer connection state
                /*runOnUiThread(() -> {
                    updateDrawerConnectionState();
                });*/
            });
        }
    }

    private UCarCommon.WorkMode selectWorkMode(UCarCommon.WorkMode supportedWorkModes) {
        mIsWorkInNormalCast = false;
        mIsWorkInFusionWindowCast = true;
        // 车机HMI应用根据产品需求调整优先工作模式
        if (supportedWorkModes.isSupportMirrorLauncherWindowCast()) {
            mIsWorkInMirrorLauncherWindowCast = true;
            updateFloatingWindowParams();
            if (supportedWorkModes.isSupportSimpleLauncherWindowCast()
                    && mFusionWindowMode == Constants.FUSION_WINDOW_MODE_CUSTOM) {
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

    private void updateFloatingWindowParams() {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager) getBaseContext().getSystemService(Context.WINDOW_SERVICE);
        windowManager.getDefaultDisplay().getRealMetrics(metrics);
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
        ThreadPoolManager.getInstance().execute(() -> {
            ArrayList<UCarCommon.AppDetailInfo> list = CommonUtils.getRemoteAppDetailInfo(deviceID, appIds, integer -> integer);
            if (list != null && !list.isEmpty()) {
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
        ThreadPoolManager.getInstance().execute(() -> {
            synchronized (mLock) {
                for (Integer appId : appIds) {
                    mRemoteApps.removeIf(appDetailInfo -> appDetailInfo.getGeneraIInfo().getAppId() == appId);
                }
            }
            updateRemoteAppList();
        });
    }

    private void handleAppUpdated(String deviceID, List<Integer> appIds) {
        ThreadPoolManager.getInstance().execute(() -> {
            ArrayList<UCarCommon.AppDetailInfo> list = CommonUtils.getRemoteAppDetailInfo(deviceID, appIds, integer -> integer);
            if (list != null && !list.isEmpty()) {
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
        ThreadPoolManager.getInstance().execute(() -> {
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

    private void updateRemoteAppList() {
        Log.i(TAG, "updateRemoteAppList");
        ThreadPoolManager.getInstance().execute(() -> {
            final List<UCarPackageInfo> allPackages = new ArrayList<>();
            synchronized (mLock) {
                byte[] ucarIcon = null;
                for (int i = 0; i < mRemoteApps.size(); i++) {
                    UCarCommon.AppDetailInfo app = mRemoteApps.get(i);
                    if (app.getIcon() == null || app.getIcon().length == 0) {
                        if (ucarIcon == null) {
                            Bitmap bitmap = BitmapFactory.decodeResource(getBaseContext().getResources(), R.drawable.ucar);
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
            /*if (isFinishing() || isDestroyed()) {
                return;
            }*/
            mHandler.post(() -> {
                if (mIsCastSucceed) {
                    if (mIsWorkInNormalCast) {
                        UCarAdapter.getInstance().startApp(
                                mDeviceId,
                                UCarCommon.WorkMode.NORMAL_CAST.getVirtualAppId(),
                                true
                        );
                    } else {
                        // TODO notify to hide guide fragment & show app list
                        /*hideGuideFragment();
                        showAppListFragment(allPackages);
                        startDefaultMirrorLauncherWindowIfNeed();*/
                    }
                } else {
                    Log.w(TAG, "ucar device disconnected, ignore this operation");
                }
            });
        });
    }

    private void handleConnectStateChangedMessage(Message msg) {
        Bundle args = (Bundle) msg.obj;
        String deviceID = args.getString("ID");
        int state = args.getInt("STATE");
        int parameter = args.getInt("PARAMETER");
        String deviceName = args.getString("DEVICE_NAME");
        KLog.d("handleConnectStateChangedMessage:\nstate:" + state);

        switch (state) {
            case UCAR_DEVICE_DISCONNECT:
                isDisconnectByUser = (parameter == DISCONNECT_BY_USER);
                KLog.i("ucar device disconnected, is disconnect by user : " +
                        isDisconnectByUser);
                mIsCastSucceed = false;
                mIsAdvertiseStarted = false; // 重置广播标志
                ConnectionManager.getInstance().resetConnectionState();
                TspRepository.getInstance().updateIsConnected(mIsCastSucceed);
                Settings.Global.putInt(this.getContentResolver(), CARLINK_CONNECT_STATUS, 0);
                AppUtils.updateLastStartedAppId(-99);
                AppUtils.updateLastStartedMediaAppId(-99);
                TspRepository.getInstance().updateLastConnectApp(-99);
                // 优化：设备断开连接时，先隐藏SurfaceFragment（会自动显示GuideFragment）
                // TODO 待完善
                /*hideSurfaceFragment();*/
                handleDisconnected(deviceID, isDisconnectByUser);
                // HFP断开连接时清除存储的MAC地址
                KLog.i("HFP断开连接，清除存储的MAC地址: " + AppUtils.getHfpDeviceMac());
                AppUtils.clearHfpDeviceMac();
                break;
            case UCAR_DEVICE_CONNECTED:
                KLog.i("ucar device connected");
                mIsAutoReconnecting = false; // 连接成功，清除自动重连标志
                isUserCancelledConnection = false; // 连接成功时重置用户取消标志
                if (AppUtils.isHiCarConnected() || AppUtils.isCarPlayConnected()) {
                    KLog.d("disconnect because hicar or carplay is connected.");
                    UCarAdapter.getInstance().disconnect();
                    return;
                }
                AppUtils.updateLastConnectedTime();
                AppUtils.updateHiCarLastConnectedTime(0);
                AppUtils.updateCarPlayLastConnectedTime(0);
//                if (mIsSupportAppFusion) {
//                    backToHome();
//                }
                List<UCarPackageInfo> allPackages = new ArrayList<>();
                synchronized (mLock) {
                    for (UCarCommon.AppDetailInfo app : mRemoteApps) {
                        UCarPackageInfo info = new UCarPackageInfo();
                        info.setId(app.getGeneraIInfo().getAppId());
                        if (app.getIcon() != null && app.getIcon().length > 0) {
                            info.setIconSize(app.getIcon().length);
                            Bitmap APKIcon = BitmapFactory.decodeByteArray(app.getIcon(), 0, app.getIcon().length);
                            info.setIcon(APKIcon);
                            info.setCategory(app.getGeneraIInfo().getCategory());
                        }
                        info.setPackageName(app.getPackageName());
                        info.setName(app.getGeneraIInfo().getLabel());
                        allPackages.add(info);
                    }
                }
                KLog.d("ucar device connected, app size : " + allPackages.size());
                // TODO 待完善
                /*LiveEventBus.get(CarLinkConnectStatusEvent.class).post(new CarLinkConnectStatusEvent(EVENT_KEY_CONNECT_STATUS_CHANGED, true, allPackages));*/
                Settings.Global.putInt(this.getContentResolver(), CARLINK_CONNECT_STATUS, 1);
                // TODO 待完善
                /*if (mIsActivityOnForeground) {
                    // 如果在前台连接成功，需要设置允许获取焦点
//                    UCarAdapter.getInstance().allowGainAudioFocus(true);
                } else {
                    // 如果在后台连接成功，需要主动通知手机端暂停推流
                    UCarAdapter.getInstance().pauseCast();
                }*/
                mIsCastSucceed = true;
                ConnectionManager.getInstance().resetConnectionState();
                TspRepository.getInstance().updateIsConnected(mIsCastSucceed);
                TspRepository.getInstance().updateForceNeedBackToTheLink(false);
                // 连接成功后立即隐藏GuideFragment，防止在延迟跳转期间闪现
                // TODO 待完善
                /*hideGuideFragment();*/
                break;
            case UCAR_DEVICE_CONNECT_FAILED:
                // 连接失败，需要根据错误码引导用户确认手机端蓝牙是否开启，或者USB线是否插入正确
                handleConnectFailed(parameter);
                Settings.Global.putInt(this.getContentResolver(), CARLINK_CONNECT_STATUS, 0);
                break;
            case UCAR_DEVICE_CAST_CONNECTED:
                KLog.d("cast connected");
                mIsAutoReconnecting = false; // 投屏连接成功，清除自动重连标志
                // TODO 待完善
                if (AppUtils.isHiCarConnected() || AppUtils.isCarPlayConnected()) {
                    KLog.d("disconnect because hicar or carplay is connected.");
                    UCarAdapter.getInstance().disconnect();
                    return;
                }
                mIsCastSucceed = true;
                TspRepository.getInstance().updateIsConnected(mIsCastSucceed);
                TspRepository.getInstance().updateNeedBackToTheLink(true, 1);
                Settings.Global.putInt(this.getContentResolver(), CARLINK_CONNECT_STATUS, 1);
                // 投屏通道连接成功后立即隐藏GuideFragment，防止在延迟跳转期间闪现
                // TODO 待完善
                /*hideGuideFragment();
                updateViewStateByConnectionState(true, deviceName);*/
                break;
            case UCAR_DEVICE_CAST_DISCONNECTED:
                KLog.d("cast disconnected");
                mIsCastSucceed = false;

                TspRepository.getInstance().updateIsConnected(mIsCastSucceed);
                Settings.Global.putInt(this.getContentResolver(), CARLINK_CONNECT_STATUS, 0);
                // 优化：投屏断开连接时，先隐藏SurfaceFragment（会自动显示GuideFragment）
                // TODO 待完善
                /*hideSurfaceFragment();
                updateViewStateByConnectionState(false, null);*/
                break;
            case UCAR_DEVICE_GO_TO_HOME:
                // UCar请求回到车机桌面
                // TODO 待完善
                if (mIsActivityOnForeground) {
                    backToHome();
                }
                break;
            case UCAR_DEVICE_BACK_TO_FOREGROUND:
                // UCar请求唤回Carlink到前台
                // TODO 待完善
                /*backToForeground(3);*/
                break;
            default:
                break;
        }
    }

    private void handleDisconnected(String deviceID, boolean isDisconnectByUser) {
        LiveEventBus.get(Events.CarLinkConnectStatusEvent.class).post(new Events.CarLinkConnectStatusEvent(EVENT_KEY_CONNECT_STATUS_CHANGED, false, null));
        LiveEventBus.get(Events.CarLinkNormalEventEvent.class).post(new Events.CarLinkNormalEventEvent(EVENT_KEY_DISCONNECT_DEVICE));
        TspRepository.getInstance().updateNeedBackToTheLink(!isDisconnectByUser, 2);
        int connectType = UCarAdapter.getInstance().getConnectType(deviceID);

        // 当无线投屏时，非用户主动断开而出现投屏异常断开，需要等待重连，否则退出进程或者将activity移动到后台，后续用户主动点击ICCOA Carlink图标后才能重新发起连接。
        updateViewStateByConnectionState(false, null);
        boolean isWireless = connectType == CONNECT_TYPE_WIFI_P2P || connectType == CONNECT_TYPE_WIFI_SOFT_AP;
        if (!isDisconnectByUser && isWireless) {
            KLog.i("prepare for auto reconnection");
            mIsAutoReconnecting = true; // 标记进入自动重连状态
            /*
             * 自SDK V1.2.11以后版本，SDK内部将不再在异常断开场景下重新发广播和开启USB设备发现因此HMI开发者
             * 需要根据自身实际在合适的时机调用发广播和开启USB设备发现的逻辑
             */
            receivedIntentDeviceId = mDeviceId;

            // TODO 待完善
            /*if (!mIsActivityOnForeground) {
                KLog.d("回到前台，来自异常断开且不在前台场景");
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                intent.putExtra("device_id", mDeviceId);
                startActivity(intent);
            } else {
                Intent updatedIntent = new Intent(getIntent());
                updatedIntent.putExtra("device_id", mDeviceId);
                setIntent(updatedIntent);
            }*/

            mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
        } else {
            mIsAutoReconnecting = false; // 用户主动断开或非无线连接断开，清除自动重连标志
            /*
             * 此默认处理不会在后台进行蓝牙广播与USB扫描，所以如果用户此时使用手机靠近车机或者用USB连接手机与车机，
             * 将是无反应的，后续用户主动点击ICCOA Carlink图标拉起activity后才能重新发起连接。这里也可以直接
             * 调用finish()退出activity，从而退出进程
             */
//            finish();
            KLog.i("move the activity to the end of its task stack");
            // TODO 待完善
            /*if (mIsActivityOnForeground) {
                boolean isOtherBackgroundAppExists = CarLinkUtils.otherBackgroundAppExists(this);
                if (isOtherBackgroundAppExists) {
                    KLog.d("isOtherBackgroundAppExists: true, click to quit");
                    moveTaskToBack(true);
                } else {
                    KLog.d("isOtherBackgroundAppExists: false, click to launcher");
                    gotoLauncherTab(this, 4);
                }
            } else {
                KLog.d("carlink app is in background, donot go anywhere.");
            }*/
        }
        synchronized (mWaitDisconnectLock) {
            mWaitDisconnectLock.notifyAll();
        }
    }

    private void updateViewStateByConnectionState(boolean connected, String deviceName) {
        KLog.d("updateViewStateByConnectionState : " + connected + ", " + deviceName);
        // TODO 待完善
    }

    private void showAppSafetyToast() {
        Toast.makeText(getApplicationContext(), R.string.can_not_use_app_when_car_gear_un_parking, Toast.LENGTH_LONG).show();
    }
}
