package com.bicv.carlink.service.manager;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;

import androidx.annotation.NonNull;

import com.bicv.carlink.R;
import com.bicv.carlink.UCarPackageInfo;
import com.bicv.carlink.event.SilentReconnectStateEvent;
import com.bicv.carlink.service.callback.SilentReconnectCallback;
import com.bicv.carlink.util.KLog;
import com.bicv.carlink.util.app.AppUtils;
import com.jeremyliao.liveeventbus.LiveEventBus;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 连接状态管理器
 * 提取自MainActivity的连接相关逻辑，负责管理连接状态和业务逻辑
 */
public class ConnectionStateManager {
    
    private static final String TAG = "ConnectionStateManager";
    
    private static final int MSG_START_ADVERTISE_SCAN_DEVICE = 1001;
    private static final int MSG_STOP_ADVERTISE_SCAN_DEVICE = 1002;
    private static final int MSG_ON_CONNECT_STATE_CHANGED = 1003;
    private static final int MSG_SHOW_PROGRESS = 1004;
    private static final int MSG_CLOSE_PROGRESS = 1005;
    
    private boolean mIsCastSucceed = false;
    private boolean mIsAdvertiseStarted = false;
    private String receivedIntentDeviceId = "";
    private String mDeviceId = "";
    private String mDeviceName = "";
    private boolean mIsInitialized = false;
    
    private boolean isDisconnectByUser = false;
    private boolean isUserCancelledConnection = false;
    private AtomicBoolean mNeedConnectCarlinkDevice = new AtomicBoolean(false);
    
    private boolean mIsProgressShown = false;
    private int mConnectProgress = 0;
    
    private List<UCarPackageInfo> mRemoteAppInfoList = new ArrayList<>();
    private boolean mIsSupportAppFusion = false;
    
    private Context mContext;
    private SilentReconnectCallback mCallback;
    private Handler mHandler;
    
    private UCarAdapterManager mUCarAdapterManager;
    
    private static ConnectionStateManager sInstance;
    private static final Object sLock = new Object();

    public static ConnectionStateManager getInstance() {
        if (sInstance == null) {
            synchronized (sLock) {
                if (sInstance == null) {
                    sInstance = new ConnectionStateManager();
                }
            }
        }
        return sInstance;
    }

    private ConnectionStateManager() {
        mHandler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {
                handleConnectionMessage(msg);
            }
        };
    }

    public void initialize(Context context, SilentReconnectCallback callback) {
        KLog.i("初始化ConnectionStateManager");
        mContext = context.getApplicationContext();
        mCallback = callback;
        
        try {
            mUCarAdapterManager = UCarAdapterManager.getInstance();
            if (mUCarAdapterManager != null) {
                mUCarAdapterManager.initialize(mContext, mCallback, this);
                KLog.i("UCarAdapterManager初始化成功");
            } else {
                KLog.e("UCarAdapterManager.getInstance()返回null");
            }
        } catch (Exception e) {
            KLog.e("初始化UCarAdapterManager失败", e);
            mUCarAdapterManager = null;
        }
        
        resetConnectionState();
        
        mIsInitialized = true;
        KLog.i("ConnectionStateManager初始化完成");
    }

    private void resetConnectionState() {
        KLog.d("重置连接状态");
        
        mIsCastSucceed = false;
        mIsAdvertiseStarted = false;
        receivedIntentDeviceId = "";
        mDeviceId = "";
        mDeviceName = "";
        isDisconnectByUser = false;
        isUserCancelledConnection = false;
        mNeedConnectCarlinkDevice.set(false);
        mIsProgressShown = false;
        mConnectProgress = 0;
        mRemoteAppInfoList.clear();
        mIsSupportAppFusion = false;
    }

    public boolean startSilentReconnect(String deviceId) {
        KLog.i("开始静默回连 - deviceId: " + deviceId);
        
        if (deviceId == null || deviceId.isEmpty()) {
            KLog.e("设备ID为空，无法开始静默回连");
            return false;
        }
        
        if (mIsCastSucceed) {
            KLog.w("已在投屏中，不再重复回连");
            return false;
        }
        
        mDeviceId = deviceId;
        receivedIntentDeviceId = deviceId;

        isUserCancelledConnection = false;
        isDisconnectByUser = false;
        
        if (mCallback != null) {
            mCallback.onReconnectStarted(deviceId);
        }
        sendReconnectStateEvent(SilentReconnectStateEvent.started(deviceId));
        
        mHandler.sendEmptyMessage(MSG_START_ADVERTISE_SCAN_DEVICE);
        
        return true;
    }

    public void stopSilentReconnect() {
        KLog.i("停止静默回连");
        
        mHandler.sendEmptyMessage(MSG_STOP_ADVERTISE_SCAN_DEVICE);
        
        mIsAdvertiseStarted = false;
        mNeedConnectCarlinkDevice.set(false);
    }

    public void updateConnectionState(boolean connected, String deviceName) {
        KLog.i("更新连接状态 - connected: " + connected + ", deviceName: " + deviceName);
        
        boolean stateChanged = (mIsCastSucceed != connected);
        
        mIsCastSucceed = connected;
        mDeviceName = deviceName;
        
        if (stateChanged) {
            if (mCallback != null) {
                mCallback.onConnectionStateChanged(connected, deviceName);
            }
            
            Message msg = mHandler.obtainMessage(MSG_ON_CONNECT_STATE_CHANGED);
            msg.arg1 = connected ? 1 : 0;
            msg.obj = deviceName;
            mHandler.sendMessage(msg);
            
            if (connected) {
                if (mCallback != null) {
                    mCallback.onReconnectSuccess(mDeviceId, deviceName);
                }
                sendReconnectStateEvent(SilentReconnectStateEvent.success(mDeviceId, deviceName));
                
                refreshRemoteApps();
            }
        }
    }

    public void updateProgress(int progress, String message) {
        KLog.d("更新连接进度 - progress: " + progress + ", message: " + message);
        
        mConnectProgress = progress;
        
        if (mCallback != null) {
            mCallback.onReconnectProgress(progress, message);
        }
        
        sendReconnectStateEvent(SilentReconnectStateEvent.progress(progress, message));
        
        Message msg = mHandler.obtainMessage(MSG_SHOW_PROGRESS);
        msg.arg1 = progress;
        msg.obj = message;
        mHandler.sendMessage(msg);
    }

    public void handleConnectionFailed(String reason, int errorCode) {
        KLog.e("连接失败 - reason: " + reason + ", errorCode: " + errorCode);
        
        mIsCastSucceed = false;
        mIsAdvertiseStarted = false;
        
        if (mCallback != null) {
            mCallback.onReconnectFailed(mDeviceId, reason, errorCode);
        }
        
        sendReconnectStateEvent(SilentReconnectStateEvent.failed(mDeviceId, reason, errorCode));
    }

    public void handleConnectionTimeout() {
        KLog.w("连接超时");
        
        mIsCastSucceed = false;
        mIsAdvertiseStarted = false;
        
        if (mCallback != null) {
            mCallback.onReconnectTimeout(mDeviceId);
        }
        
        sendReconnectStateEvent(SilentReconnectStateEvent.timeout(mDeviceId));
    }

    private void refreshRemoteApps() {
        KLog.d("刷新远程应用列表");

        List<UCarPackageInfo> appList = new ArrayList<>();
        
        mRemoteAppInfoList = appList;
        
        if (mCallback != null) {
            mCallback.onAppListUpdated(appList);
        }
    }

    private void handleConnectionMessage(Message msg) {
        switch (msg.what) {
            case MSG_START_ADVERTISE_SCAN_DEVICE:
                handleStartAdvertiseScanDevice();
                break;
            case MSG_STOP_ADVERTISE_SCAN_DEVICE:
                handleStopAdvertiseScanDevice();
                break;
            case MSG_ON_CONNECT_STATE_CHANGED:
                handleConnectStateChanged(msg);
                break;
            case MSG_SHOW_PROGRESS:
                handleShowProgress(msg);
                break;
            case MSG_CLOSE_PROGRESS:
                handleCloseProgress();
                break;
            default:
                KLog.w("未知的Handler消息: " + msg.what);
                break;
        }
    }

    private void handleStartAdvertiseScanDevice() {
        KLog.d("MSG_START_ADVERTISE_SCAN_DEVICE - start advertise scan device");
        
        if (!mIsInitialized) {
            KLog.w("ConnectionStateManager未初始化，无法开始广播");
            return;
        }
        
        if (mIsCastSucceed) {
            KLog.d("已在投屏中，不再重复投屏");
            return;
        }
        
        isUserCancelledConnection = false;
        
        KLog.d("receivedIntentDeviceId: " + receivedIntentDeviceId);
        
        boolean success = false;
        if (mUCarAdapterManager != null) {
            if (receivedIntentDeviceId != null && !receivedIntentDeviceId.isEmpty()) {
                success = mUCarAdapterManager.startAdvertise(receivedIntentDeviceId);
                if (success) {
                    receivedIntentDeviceId = "";
                }
            } else {
                success = mUCarAdapterManager.startAdvertise(null);
            }
        } else {
            KLog.w("UCarAdapterManager为空，无法开始广播");
        }
        
        if (success) {
            mIsAdvertiseStarted = true;
            KLog.i("广播扫描已启动");
        } else {
            KLog.e("启动广播扫描失败");
            handleConnectionFailed(mContext.getString(R.string.carlink_start_advertise_failed), -1);
        }
    }

    private void handleStopAdvertiseScanDevice() {
        KLog.d("MSG_STOP_ADVERTISE_SCAN_DEVICE - stop advertise scan device");
        
        if (!mIsInitialized) {
            KLog.w("ConnectionStateManager未初始化，无法停止广播");
            return;
        }
        
        if (mUCarAdapterManager != null) {
            mUCarAdapterManager.stopAdvertise();
        } else {
            KLog.w("UCarAdapterManager为空，无法停止广播");
        }
        
        mIsAdvertiseStarted = false;
        KLog.i("广播扫描已停止");
    }

    private void handleConnectStateChanged(Message msg) {
        boolean connected = (msg.arg1 == 1);
        String deviceName = (String) msg.obj;
        
        KLog.d("处理连接状态变化 - connected: " + connected + ", deviceName: " + deviceName);
        
        if (connected) {
            mIsCastSucceed = true;
            mDeviceName = deviceName;
            
            AppUtils.updateConnectHfpStatus(true);
            
            refreshRemoteApps();
        } else {
            mIsCastSucceed = false;
            mDeviceName = "";
        }
    }

    private void handleShowProgress(Message msg) {
        int progress = msg.arg1;
        String message = (String) msg.obj;
        
        KLog.d("处理显示进度 - progress: " + progress + ", message: " + message);
        
        mIsProgressShown = true;
        mConnectProgress = progress;
    }

    private void handleCloseProgress() {
        KLog.d("处理关闭进度");
        
        mIsProgressShown = false;
        mConnectProgress = 0;
    }

    private void sendReconnectStateEvent(SilentReconnectStateEvent event) {
        try {
            LiveEventBus.get(SilentReconnectStateEvent.class).post(event);
            KLog.d("发送静默回连状态事件: " + event.state);
        } catch (Exception e) {
            KLog.e("发送静默回连状态事件失败", e);
        }
    }

    public void onUCarAdapterInitialized() {
        KLog.i("UCarAdapter初始化完成");
        if (mUCarAdapterManager != null) {
            mUCarAdapterManager.onUCarAdapterInitialized();
        } else {
            KLog.w("UCarAdapterManager为空，无法通知初始化完成");
        }
    }

    public void destroy() {
        KLog.i("销毁ConnectionStateManager");
        
        if (mHandler != null) {
            mHandler.removeCallbacksAndMessages(null);
        }
        
        if (mUCarAdapterManager != null) {
            try {
                mUCarAdapterManager.destroy();
            } catch (Exception e) {
                KLog.e("销毁UCarAdapterManager失败", e);
            }
            mUCarAdapterManager = null;
        }
        
        mContext = null;
        mCallback = null;
        mIsInitialized = false;
        resetConnectionState();
    }
    
    public boolean isCastSucceed() { return mIsCastSucceed; }
    public boolean isAdvertiseStarted() { return mIsAdvertiseStarted; }
    public String getDeviceId() { return mDeviceId; }
    public String getDeviceName() { return mDeviceName; }
    public boolean isProgressShown() { return mIsProgressShown; }
    public int getConnectProgress() { return mConnectProgress; }
    public List<UCarPackageInfo> getRemoteAppInfoList() { return new ArrayList<>(mRemoteAppInfoList); }
    public boolean isSupportAppFusion() { return mIsSupportAppFusion; }
}
