package com.bicv.carlink.service.manager;

import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CAST_CONNECTED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CAST_DISCONNECTED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CONNECTED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_CONNECT_FAILED;
import static com.ucar.vehiclesdk.UCarConnectState.UCAR_DEVICE_DISCONNECT;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import com.bicv.carlink.Constants;
import com.bicv.carlink.R;
import com.bicv.carlink.UCarPackageInfo;
import com.bicv.carlink.data.TspRepository;
import com.bicv.carlink.event.Events;
import com.bicv.carlink.service.callback.SilentReconnectCallback;
import com.bicv.carlink.util.KLog;
import com.bicv.carlink.util.app.AppUtils;
import com.jeremyliao.liveeventbus.LiveEventBus;
import com.ucar.vehiclesdk.ICameraInfoListener;
import com.ucar.vehiclesdk.ICarAudioRecorderListener;
import com.ucar.vehiclesdk.ICarConnectListener;
import com.ucar.vehiclesdk.IPhoneDataListener;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;

public class UCarAdapterManager {
    
    private static final String TAG = "UCarAdapterManager";
    
    private Context mContext;
    private SilentReconnectCallback mCallback;
    private ConnectionStateManager mConnectionManager;
    private Handler mHandler;
    
    private ICarConnectListener mConnectListener;
    private IPhoneDataListener mPhoneDataListener;
    private ICameraInfoListener mCameraInfoListener;
    private ICarAudioRecorderListener mAudioRecorderListener;
    
    private boolean mIsInitialized = false;
    private boolean mIsListenersRegistered = false;
    
    private static UCarAdapterManager sInstance;
    private static final Object sLock = new Object();

    public static UCarAdapterManager getInstance() {
        if (sInstance == null) {
            synchronized (sLock) {
                if (sInstance == null) {
                    sInstance = new UCarAdapterManager();
                }
            }
        }
        return sInstance;
    }

    private UCarAdapterManager() {
        mHandler = new Handler(Looper.getMainLooper());
    }

    public void initialize(Context context, SilentReconnectCallback callback, ConnectionStateManager connectionManager) {
        KLog.i("初始化UCarAdapterManager");
        mContext = context.getApplicationContext();
        mCallback = callback;
        mConnectionManager = connectionManager;
        
        checkUCarAdapterInitialization();
    }

    private void checkUCarAdapterInitialization() {
        try {
            UCarAdapter adapter = UCarAdapter.getInstance();
            if (adapter != null) {
                KLog.i("UCarAdapter已初始化，直接注册监听器");
                mIsInitialized = true;
                registerListeners();
            } else {
                KLog.w("UCarAdapter未初始化，等待CarLinkInitService完成初始化");
                mIsInitialized = false;
            }
        } catch (Exception e) {
            KLog.e("检查UCarAdapter初始化状态失败", e);
            mIsInitialized = false;
        }
    }

    public void onUCarAdapterInitialized() {
        KLog.i("UCarAdapter初始化完成，注册监听器");
        mIsInitialized = true;
        registerListeners();
    }

    private void registerListeners() {
        if (!mIsInitialized || mIsListenersRegistered) {
            KLog.w("UCarAdapter未初始化或监听器已注册，跳过注册");
            return;
        }
        
        KLog.i("注册UCarAdapter监听器");
        
        try {
            registerConnectListener();
            
            registerPhoneDataListener();
            
            mIsListenersRegistered = true;
            KLog.i("UCarAdapter监听器注册完成");
            
        } catch (Exception e) {
            KLog.e("注册UCarAdapter监听器失败", e);
        }
    }

    private void registerConnectListener() {
        if (mConnectListener != null) {
            KLog.w("连接监听器已存在，先取消注册");
            UCarAdapter.getInstance().unregisterCarConnectListener(mConnectListener);
        }
        
        mConnectListener = new ICarConnectListener() {
            @Override
            public void onPinCode(String pinCode, String carDeviceName, boolean mustBeShow) {
                KLog.i("onPinCode - pinCode: " + pinCode + ", deviceName: " + carDeviceName);
                if (mustBeShow) {
                    KLog.d("静默回连模式，忽略PIN码显示要求");
                }
            }
            
            @Override
            public void onConnectingProgress(String deviceID, int progress) {
                KLog.i("onConnectingProgress - deviceID: " + deviceID + ", progress: " + progress);
                String connecting = mContext.getString(R.string.carlink_connecting);
                if (mConnectionManager != null) {
                    mConnectionManager.updateProgress(progress, connecting);
                }
                
                if (mCallback != null) {
                    mCallback.onReconnectProgress(progress, connecting);
                }
            }
            
            @Override
            public void onConnectStateChanged(String deviceID, int state, int parameter) {
                KLog.i("onConnectStateChanged - deviceID: " + deviceID + ", state: " + state + ", parameter: " + parameter);
                
                handleConnectionStateChange(deviceID, state, parameter);
            }
            
            @Override
            public UCarCommon.WorkMode onSelectWorkMode(String deviceID, UCarCommon.WorkMode supportedWorkModes) {
                KLog.i("onSelectWorkMode - deviceID: " + deviceID + ", supportedModes: " + supportedWorkModes);
                
                if (supportedWorkModes.isSupportAppWindowCast()) {
                    KLog.d("选择竖屏小窗投屏模式");
                    return UCarCommon.WorkMode.APP_WINDOW_CAST;
                }
                if (supportedWorkModes.isSupportAppFullScreenCast()) {
                    KLog.d("选择应用全屏投屏模式");
                    return UCarCommon.WorkMode.APP_FULLSCREEN_CAST;
                }
                if (supportedWorkModes.isSupportNormalCast()) {
                    KLog.d("选择普通投屏模式");
                    return UCarCommon.WorkMode.NORMAL_CAST;
                }
                
                KLog.w("无支持的工作模式");
                return UCarCommon.WorkMode.NONE;
            }
            
            @Override
            public void onRethinkBluetoothConnect(boolean isCarlinkConnect) {
                KLog.i("rethink bluetooth connect, carlink connect: " + isCarlinkConnect);

                if (isCarlinkConnect) {
                    KLog.d("CarLink连接，静默模式下简化蓝牙处理");
                    AppUtils.updateConnectHfpStatus(false);
                } else {
                    KLog.d("CarLink断开，恢复蓝牙连接状态");
                    AppUtils.updateConnectHfpStatus(false);
                }
            }
        };
        
        UCarAdapter.getInstance().registerCarConnectListener(mConnectListener);
        KLog.d("连接监听器注册完成");
    }
    
    /**
     * 注册数据监听器
     */
    private void registerPhoneDataListener() {
        if (mPhoneDataListener != null) {
            KLog.w("数据监听器已存在，先取消注册");
            UCarAdapter.getInstance().unregisterPhoneDataListener(mPhoneDataListener);
        }
        
        mPhoneDataListener = new IPhoneDataListener() {
            @Override
            public void onPhoneStateInfoReceived(String deviceID, UCarCommon.PhoneStateInfo phoneStateInfo) {
                KLog.d("phone state info received, phone state : " + phoneStateInfo);
                
                if (phoneStateInfo.isUseMicrophone()) {
                    KLog.i("ucar request use mic");
                } else {
                    KLog.i("ucar has released mic");
                }
                
                UCarCommon.CallState callState = phoneStateInfo.getModemCallState();
                if (callState == UCarCommon.CallState.INCOMING
                        || callState == UCarCommon.CallState.DIALING
                        || callState == UCarCommon.CallState.ALERTING
                        || callState == UCarCommon.CallState.ACTIVE
                        || callState == UCarCommon.CallState.HOLDING) {
                    KLog.i("modem call state changed : " + callState);
                } else if (callState == UCarCommon.CallState.IDLE) {
                    KLog.i("modem call state is idle");
                }
                
                if (callState == UCarCommon.CallState.INCOMING) {

                } else if (callState == UCarCommon.CallState.ACTIVE) {

                } else if (callState == UCarCommon.CallState.IDLE) {

                }
                
                boolean isVoipCallActive = phoneStateInfo.isVoipCall();
                if (isVoipCallActive) {
                    KLog.i("voip call state is active");
                } else {
                    KLog.i("voip call state is idle");
                }
                
                boolean isVoiceAssistantActive = phoneStateInfo.isVoiceAssistantActive();
                if (isVoiceAssistantActive) {
                    KLog.i("voice assistant state is active");
                } else {
                    KLog.i("voice assistant state is idle");
                }
            }
            
            @Override
            public UCarCommon.AudioAttributes getAudioAttributesByType(UCarCommon.AudioType type) {
                KLog.d("getAudioAttributesByType - type: " + type);
                return getDefaultAudioAttributes(type);
            }
            
            @Override
            public void onAudioFocusChanged(UCarCommon.AudioType type, int focusChange) {
                KLog.i("carlink audio focus changed, audioType: " + type + ", focusChange: " + focusChange);
                
                if (focusChange == UCarCommon.AudioAttributes.AUDIOFOCUS_LOSS) {
                    KLog.d("焦点被强占");
                    LiveEventBus.get(Events.CarLinkMockKeyEventEvent.class).post(
                        new Events.CarLinkMockKeyEventEvent(Constants.EVENT_KEY_MOCK_KEY_EVENT,
                            UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN.getValue(), 
                            UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PAUSE.getValue())
                    );
                    LiveEventBus.get(Events.CarLinkMockKeyEventEvent.class).post(
                        new Events.CarLinkMockKeyEventEvent(Constants.EVENT_KEY_MOCK_KEY_EVENT,
                            UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP.getValue(), 
                            UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PAUSE.getValue())
                    );
                }
            }
            
    @Override
    public void onMusicInfoReceived(String deviceID, UCarCommon.MusicInfo info) {
        KLog.d("onMusicInfoReceived - deviceID: " + deviceID + ", info: " + info);
        
        AppUtils.updateLastStartedMediaAppId(info.getAppId());
        
        handleMediaPlayingStateChange(info.isPlaying());
        
        LiveEventBus.get(Events.CarLinkMediaInfoUpdatedEvent.class).post(
            new Events.CarLinkMediaInfoUpdatedEvent(Constants.EVENT_KEY_MEDIA_INFO_UPDATED, info)
        );
    }
            
    @Override
    public void onNavigationInfoReceived(String deviceID, UCarCommon.NavigationInfo info) {
        KLog.d("onNavigationInfoReceived - deviceID: " + deviceID + ", info: " + info);
        
        TspRepository.getInstance().updateIsNavigating(info.isNavigating());
        
        handleNavigationInfoUpdate(info);
        
        LiveEventBus.get(Events.CarLinkNavInfoEvent.class).post(
            new Events.CarLinkNavInfoEvent(Constants.EVENT_KEY_NAV_INFO_RECEIVED, info)
        );
    }
            
            @Override
            public void onAppListStateChanged(String deviceID, java.util.List<Integer> appIds, UCarCommon.AppListState state) {
                KLog.d("onAppListStateChanged - deviceID: " + deviceID + ", state: " + state);
                handleAppListStateChanged(deviceID, appIds, state);
            }
            
            @Override
            public void onAppStateChanged(String deviceID, int appId, boolean isNeedShow, int expectDisplayWidth, int expectDisplayHeight, UCarCommon.AppState state, UCarCommon.DisplayMode displayMode, boolean isAllowedSwitchMode) {
                KLog.d("onAppStateChanged - deviceID: " + deviceID + ", appId: " + appId + ", state: " + state);
                
                if (state == UCarCommon.AppState.STARTED) {
                    AppUtils.updateLastStartedAppId(appId);
                    TspRepository.getInstance().updateLastConnectApp(appId);
                }
            }
            
            @Override
            public void onCallInfoReceived(String deviceID, UCarCommon.CallInfo callInfo) {
                KLog.d("onCallInfoReceived - deviceID: " + deviceID + ", callInfo: " + callInfo);
                
                TspRepository.getInstance().updateLastCallInfo(callInfo);
                
                if (callInfo.getCallState() == UCarCommon.CallState.INCOMING) {

                } else if (callInfo.getCallState() == UCarCommon.CallState.ACTIVE) {

                } else if (callInfo.getCallState() == UCarCommon.CallState.IDLE) {

                }
                
                LiveEventBus.get(Events.CarLinkCallInfoEvent.class).post(
                    new Events.CarLinkCallInfoEvent(Constants.EVENT_KEY_CALL_INFO_RECEIVED, callInfo)
                );
            }
            
            @Override
            public void onPOIReceived(String deviceID, UCarCommon.POIAddress address) {
                KLog.d("onPOIReceived - deviceID: " + deviceID);
            }
            
            @Override
            public void onNotificationAdded(String deviceID, com.ucar.vehiclesdk.common.UCarNotification uCarNotification) {
                KLog.d("onNotificationAdded - deviceID: " + deviceID);
            }
            
            @Override
            public void onNotificationRemoved(String deviceID, java.util.List<Integer> list) {
                KLog.d("onNotificationRemoved - deviceID: " + deviceID);
            }

            @Override
            public void onShareNetworkReceived(boolean b) {
                KLog.d("onShareNetworkReceived - b: " + b);
            }
        };
        
        UCarAdapter.getInstance().registerPhoneDataListener(mPhoneDataListener);
        KLog.d("数据监听器注册完成");
    }
    
    /**
     * 处理连接状态变化
     */
    private void handleConnectionStateChange(String deviceID, int state, int parameter) {
        String deviceName = "";
        int connectType = 0;
        try {
            if (UCarAdapter.getInstance().getMobileDevice(deviceID) != null) {
                deviceName = UCarAdapter.getInstance().getMobileDevice(deviceID).getModel();
                connectType = UCarAdapter.getInstance().getMobileDevice(deviceID).getConnectType();
            }
        } catch (Exception e) {
            KLog.w("获取设备名称失败", e);
        }
        
        boolean isConnected = (state == UCAR_DEVICE_CONNECTED || state == UCAR_DEVICE_CAST_CONNECTED);
        if (deviceID != null && !deviceID.isEmpty() && !deviceID.equals("-1")) {
            CarLinkUtils.saveDeviceHistoryBean(deviceName, deviceID, isConnected, System.currentTimeMillis(), connectType);
            LiveEventBus.get(Events.CarLinkConnectHistoryEvent.class).post(
                new Events.CarLinkConnectHistoryEvent(Constants.EVENT_KEY_DEVICE_HISTORY_UPDATED)
            );
        }
        
        switch (state) {
            case UCAR_DEVICE_CONNECTED:
                KLog.i("设备连接成功 - deviceID: " + deviceID);
                handleConnectionSuccess(deviceID, deviceName);
                break;
                
            case UCAR_DEVICE_CAST_CONNECTED:
                KLog.i("投屏连接成功 - deviceID: " + deviceID);
                handleConnectionSuccess(deviceID, deviceName);
                break;
                
            case UCAR_DEVICE_DISCONNECT:
            case UCAR_DEVICE_CAST_DISCONNECTED:
                KLog.i("设备断开连接 - deviceID: " + deviceID);
                handleConnectionDisconnected(deviceID);
                break;
                
            case UCAR_DEVICE_CONNECT_FAILED:
                KLog.e("连接失败 - deviceID: " + deviceID + ", errorCode: " + parameter);
                String connectFailed = mContext.getString(R.string.carlink_connect_failed_10003);
                if (mConnectionManager != null) {
                    mConnectionManager.handleConnectionFailed(connectFailed, parameter);
                }
                if (mCallback != null) {
                    mCallback.onReconnectFailed(deviceID, connectFailed, parameter);
                }
                break;
                
            default:
                KLog.d("其他连接状态 - state: " + state);
                break;
        }
    }
    
    /**
     * 处理连接成功
     */
    private void handleConnectionSuccess(String deviceID, String deviceName) {
        KLog.i("处理连接成功 - deviceID: " + deviceID + ", deviceName: " + deviceName);
        
        if (AppUtils.isHiCarConnected() || AppUtils.isCarPlayConnected()) {
            KLog.d("disconnect because hicar or carplay is connected.");
            UCarAdapter.getInstance().disconnect();
            return;
        }
        
        AppUtils.updateLastConnectedTime();
        AppUtils.updateHiCarLastConnectedTime(0);
        AppUtils.updateCarPlayLastConnectedTime(0);
        
        if (mConnectionManager != null) {
            mConnectionManager.updateConnectionState(true, deviceName);
        }
        
        if (mCallback != null) {
            mCallback.onReconnectSuccess(deviceID, deviceName);
        }
        
        TspRepository.getInstance().updateIsConnected(true);
        TspRepository.getInstance().updateDeviceId(deviceID);
        TspRepository.getInstance().updateForceNeedBackToTheLink(false);
        TspRepository.getInstance().updateNeedBackToTheLink(true, 1);
        
        Settings.Global.putInt(mContext.getContentResolver(), Constants.CARLINK_CONNECT_STATUS, 1);
        
        UCarAdapter.getInstance().pauseCast();
        
        refreshAppListAndNotify(deviceID);
        
        KLog.i("连接成功处理完成");
    }
    
    /**
     * 刷新应用列表并发送通知
     */
    private void refreshAppListAndNotify(String deviceID) {
        try {
            java.util.ArrayList<UCarCommon.AppGeneralInfo> appList = UCarAdapter.getInstance().getAppList(deviceID);
            if (appList != null && !appList.isEmpty()) {
                KLog.i("获取到应用列表，数量: " + appList.size());
                
                java.util.List<UCarPackageInfo> packageList = convertToPackageInfoList(appList, deviceID);
                
                LiveEventBus.get(Events.CarLinkAppListUpdatedEvent.class).post(
                    new Events.CarLinkAppListUpdatedEvent(Constants.EVENT_KEY_APP_LIST_UPDATED, packageList)
                );
                
                LiveEventBus.get(Events.CarLinkConnectStatusEvent.class).post(
                    new Events.CarLinkConnectStatusEvent(Constants.EVENT_KEY_CONNECT_STATUS_CHANGED, true, packageList)
                );
                
                KLog.i("已发送连接成功相关事件");
            } else {
                KLog.w("应用列表为空，仍发送连接状态事件");
                LiveEventBus.get(Events.CarLinkConnectStatusEvent.class).post(
                    new Events.CarLinkConnectStatusEvent(Constants.EVENT_KEY_CONNECT_STATUS_CHANGED, true, null)
                );
            }
        } catch (Exception e) {
            KLog.e("刷新应用列表失败", e);
            LiveEventBus.get(Events.CarLinkConnectStatusEvent.class).post(
                new Events.CarLinkConnectStatusEvent(Constants.EVENT_KEY_CONNECT_STATUS_CHANGED, true, null)
            );
        }
    }
    
    /**
     * 转换应用列表为UCarPackageInfo列表
     */
    private java.util.List<UCarPackageInfo> convertToPackageInfoList(java.util.ArrayList<UCarCommon.AppGeneralInfo> appList, String deviceID) {
        java.util.List<UCarPackageInfo> packageList = new java.util.ArrayList<>();
        
        try {
            java.util.ArrayList<Integer> appIds = new java.util.ArrayList<>();
            for (UCarCommon.AppGeneralInfo app : appList) {
                if (app != null) {
                    appIds.add(app.getAppId());
                }
            }
            
            if (!appIds.isEmpty()) {
                java.util.ArrayList<UCarCommon.AppDetailInfo> detailList = UCarAdapter.getInstance().getAppDetailInfo(deviceID, appIds);
                if (detailList != null) {
                    for (UCarCommon.AppDetailInfo detail : detailList) {
                        if (detail != null && detail.getGeneraIInfo() != null) {
                            UCarPackageInfo packageInfo = new UCarPackageInfo();
                            packageInfo.setId(detail.getGeneraIInfo().getAppId());
                            packageInfo.setName(detail.getGeneraIInfo().getLabel());
                            packageInfo.setPackageName(detail.getPackageName());
                            
                            // 设置图标
                            byte[] iconBytes = detail.getIcon();
                            if (iconBytes != null && iconBytes.length > 0) {
                                android.graphics.Bitmap icon = android.graphics.BitmapFactory.decodeByteArray(iconBytes, 0, iconBytes.length);
                                if (icon != null) {
                                    packageInfo.setIcon(icon);
                                    packageInfo.setIconSize(iconBytes.length);
                                }
                            }
                            
                            // 设置分类
                            UCarCommon.AppCategory category = detail.getGeneraIInfo().getCategory();
                            if (category != null) {
                                packageInfo.setCategory(category);
                            }
                            
                            packageList.add(packageInfo);
                        }
                    }
                }
            }
        } catch (Exception e) {
            KLog.e("转换应用列表失败", e);
        }
        
        return packageList;
    }
    
    /**
     * 处理连接断开
     */
    private void handleConnectionDisconnected(String deviceID) {
        KLog.i("处理连接断开 - deviceID: " + deviceID);
        
        if (mConnectionManager != null) {
            mConnectionManager.updateConnectionState(false, null);
        }
        
        TspRepository.getInstance().updateIsConnected(false);
        TspRepository.getInstance().updateDeviceId("");
        
        Settings.Global.putInt(mContext.getContentResolver(), Constants.CARLINK_CONNECT_STATUS, 0);
        
        AppUtils.updateLastStartedAppId(-99);
        AppUtils.updateLastStartedMediaAppId(-99);
        TspRepository.getInstance().updateLastConnectApp(-99);
        
        KLog.i("HFP断开连接，清除存储的MAC地址: " + AppUtils.getHfpDeviceMac());
        AppUtils.clearHfpDeviceMac();
        
        LiveEventBus.get(Events.CarLinkConnectStatusEvent.class).post(
            new Events.CarLinkConnectStatusEvent(Constants.EVENT_KEY_CONNECT_STATUS_CHANGED, false, null)
        );
        
        KLog.i("断开连接处理完成");
    }
    
    /**
     * 处理媒体播放状态变化
     * 对应MainActivity中的setMediaPlaying方法
     */
    private void handleMediaPlayingStateChange(boolean playing) {
        KLog.i("📱 媒体播放状态变化: " + playing);
        KLog.i("📱 媒体播放状态详情: " + (playing ? "开始播放" : "停止播放"));

        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        if (stackTrace.length > 3) {
            KLog.d("📱 状态变化调用位置: " + stackTrace[3].getClassName() + "." + stackTrace[3].getMethodName() + ":" + stackTrace[3].getLineNumber());
        }
    }
    
    /**
     * 处理导航信息更新
     * 对应MainActivity中的updateNavigationInfo方法
     */
    private void handleNavigationInfoUpdate(UCarCommon.NavigationInfo info) {
        KLog.i("NavigationInfo");
        if (info.isNavigating()) {
            KLog.i("ucar navigation is active");
        } else {
            KLog.i("ucar navigation is idle");
        }
    }
    
    /**
     * 处理应用列表状态变化
     */
    private void handleAppListStateChanged(String deviceID, java.util.List<Integer> appIds, UCarCommon.AppListState state) {
        KLog.i("应用列表状态变化 - state: " + state + ", appIds: " + appIds);
        
        refreshAppListAndNotify(deviceID);
    }
    
    /**
     * 获取默认音频属性
     */
    private UCarCommon.AudioAttributes getDefaultAudioAttributes(UCarCommon.AudioType type) {
        int usage = android.media.AudioAttributes.USAGE_MEDIA;
        int contentType = android.media.AudioAttributes.CONTENT_TYPE_MUSIC;
        int streamType = android.media.AudioManager.STREAM_MUSIC;
        int focusGain = android.media.AudioManager.AUDIOFOCUS_GAIN;
        
        return new UCarCommon.AudioAttributes(
                new android.media.AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(contentType)
                        .build(),
                focusGain,
                streamType
        );
    }
    
    /**
     * 开始广播扫描
     * @param deviceId 指定设备ID，null表示扫描所有设备
     * @return 是否成功开始
     */
    public boolean startAdvertise(String deviceId) {
        if (!mIsInitialized) {
            KLog.e("UCarAdapter未初始化，无法开始广播");
            return false;
        }
        
        try {
            if (deviceId != null && !deviceId.isEmpty()) {
                KLog.i("开始定向广播 - deviceId: " + deviceId);
                UCarAdapter.getInstance().startAdvertise(deviceId);
            } else {
                KLog.i("开始广播扫描所有设备");
                UCarAdapter.getInstance().startAdvertise();
            }
            return true;
        } catch (Exception e) {
            KLog.e("开始广播失败", e);
            return false;
        }
    }
    
    /**
     * 停止广播扫描
     * @return 是否成功停止
     */
    public boolean stopAdvertise() {
        if (!mIsInitialized) {
            KLog.w("UCarAdapter未初始化，无法停止广播");
            return false;
        }
        
        try {
            KLog.i("停止广播扫描");
            UCarAdapter.getInstance().stopAdvertise();
            return true;
        } catch (Exception e) {
            KLog.e("停止广播失败", e);
            return false;
        }
    }
    
    /**
     * 断开连接
     * @return 是否成功断开
     */
    public boolean disconnect() {
        if (!mIsInitialized) {
            KLog.w("UCarAdapter未初始化，无法断开连接");
            return false;
        }
        
        try {
            KLog.i("断开UCarAdapter连接");
            return UCarAdapter.getInstance().disconnect();
        } catch (Exception e) {
            KLog.e("断开连接失败", e);
            return false;
        }
    }
    
    /**
     * 检查设备是否已连接
     * @param deviceId 设备ID
     * @return 是否已连接
     */
    public boolean isDeviceConnected(String deviceId) {
        if (!mIsInitialized || deviceId == null) {
            return false;
        }
        
        try {
            return UCarAdapter.getInstance().isConnectedMDevice(deviceId);
        } catch (Exception e) {
            KLog.e("检查设备连接状态失败", e);
            return false;
        }
    }
    
    /**
     * 取消注册监听器
     */
    public void unregisterListeners() {
        if (!mIsListenersRegistered) {
            KLog.d("监听器未注册，跳过取消注册");
            return;
        }
        
        KLog.i("取消注册UCarAdapter监听器");
        
        try {
            if (mConnectListener != null) {
                UCarAdapter.getInstance().unregisterCarConnectListener(mConnectListener);
                mConnectListener = null;
            }
            
            if (mPhoneDataListener != null) {
                UCarAdapter.getInstance().unregisterPhoneDataListener(mPhoneDataListener);
                mPhoneDataListener = null;
            }
            
            mIsListenersRegistered = false;
            KLog.i("UCarAdapter监听器取消注册完成");
            
        } catch (Exception e) {
            KLog.e("取消注册监听器失败", e);
        }
    }
    
    /**
     * 销毁管理器
     */
    public void destroy() {
        KLog.i("销毁UCarAdapterManager");
        
        unregisterListeners();
        
        mContext = null;
        mCallback = null;
        mConnectionManager = null;
        mIsInitialized = false;
    }
    
    // Getters
    public boolean isInitialized() { return mIsInitialized; }
    public boolean isListenersRegistered() { return mIsListenersRegistered; }
}
