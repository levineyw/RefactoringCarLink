package com.bicv.carlink.service.manager;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import com.bicv.carlink.Constants;
import com.bicv.carlink.event.Events;
import com.bicv.carlink.event.SilentReconnectStateEvent;
import com.bicv.carlink.util.KLog;
import com.jeremyliao.liveeventbus.LiveEventBus;

/**
 * MainActivity状态同步管理器
 * 负责在静默回连成功后确保MainActivity正确初始化状态，避免显示连接页面
 */
public class MainActivityStateManager {
    
    private static final String TAG = "MainActivityStateManager";
    
    private Context mContext;
    private Handler mHandler;
    
    private boolean mIsSilentReconnectSuccess = false;
    private String mConnectedDeviceId = "";
    private String mConnectedDeviceName = "";
    
    private static MainActivityStateManager sInstance;
    private static final Object sLock = new Object();

    public static MainActivityStateManager getInstance() {
        if (sInstance == null) {
            synchronized (sLock) {
                if (sInstance == null) {
                    sInstance = new MainActivityStateManager();
                }
            }
        }
        return sInstance;
    }

    private MainActivityStateManager() {
        mHandler = new Handler(Looper.getMainLooper());
        initEventObserver();
    }

    public void initialize(Context context) {
        KLog.i("初始化MainActivityStateManager");
        mContext = context.getApplicationContext();
    }

    private void initEventObserver() {
        LiveEventBus.get(SilentReconnectStateEvent.class).observeForever(this::handleSilentReconnectStateEvent);
    }

    private void handleSilentReconnectStateEvent(SilentReconnectStateEvent event) {
        if (event == null) {
            return;
        }
        
        KLog.d("收到静默回连状态事件: " + event.state);
        
        switch (event.state) {
            case SUCCESS:
                handleSilentReconnectSuccess(event);
                break;
            case FAILED:
            case TIMEOUT:
                handleSilentReconnectEnd(event);
                break;
            default:
                break;
        }
    }

    private void handleSilentReconnectSuccess(SilentReconnectStateEvent event) {
        KLog.i("静默回连成功 - deviceId: " + event.deviceId + ", deviceName: " + event.deviceName);
        
        mIsSilentReconnectSuccess = true;
        mConnectedDeviceId = event.deviceId;
        mConnectedDeviceName = event.deviceName;
        
        setMainActivityConnectedState(true, event.deviceId, event.deviceName);
    }
    

    private void handleSilentReconnectEnd(SilentReconnectStateEvent event) {
        KLog.i("静默回连结束 - eventType: " + event.state);
        
        if (event.state != SilentReconnectStateEvent.State.SUCCESS) {
            mIsSilentReconnectSuccess = false;
            mConnectedDeviceId = "";
            mConnectedDeviceName = "";
        }
    }
    

    private void setMainActivityConnectedState(boolean connected, String deviceId, String deviceName) {
        try {
            android.provider.Settings.Global.putInt(
                mContext.getContentResolver(), 
                "carlink_silent_connected", 
                connected ? 1 : 0
            );
            
            android.provider.Settings.Global.putString(
                mContext.getContentResolver(), 
                "carlink_silent_device_id", 
                deviceId != null ? deviceId : ""
            );
            
            android.provider.Settings.Global.putString(
                mContext.getContentResolver(), 
                "carlink_silent_device_name", 
                deviceName != null ? deviceName : ""
            );
            
            KLog.i("已设置MainActivity连接状态 - connected: " + connected + ", deviceId: " + deviceId);
            
        } catch (Exception e) {
            KLog.e("设置MainActivity连接状态失败", e);
        }
    }

    public static boolean isSilentReconnectConnected(Context context) {
        try {
            int connected = android.provider.Settings.Global.getInt(
                context.getContentResolver(), 
                "carlink_silent_connected", 
                0
            );
            
            boolean isConnected = (connected == 1);
            KLog.d("检查静默回连状态: " + isConnected);
            return isConnected;
            
        } catch (Exception e) {
            KLog.e("检查静默回连状态失败", e);
            return false;
        }
    }

    public static String getSilentReconnectDeviceId(Context context) {
        try {
            String deviceId = android.provider.Settings.Global.getString(
                context.getContentResolver(), 
                "carlink_silent_device_id"
            );
            
            KLog.d("获取静默回连设备ID: " + deviceId);
            return deviceId != null ? deviceId : "";
            
        } catch (Exception e) {
            KLog.e("获取静默回连设备ID失败", e);
            return "";
        }
    }

    public static String getSilentReconnectDeviceName(Context context) {
        try {
            String deviceName = android.provider.Settings.Global.getString(
                context.getContentResolver(), 
                "carlink_silent_device_name"
            );
            
            KLog.d("获取静默回连设备名称: " + deviceName);
            return deviceName != null ? deviceName : "";
            
        } catch (Exception e) {
            KLog.e("获取静默回连设备名称失败", e);
            return "";
        }
    }

    public static void clearSilentReconnectState(Context context) {
        try {
            android.provider.Settings.Global.putInt(
                context.getContentResolver(), 
                "carlink_silent_connected", 
                0
            );
            
            android.provider.Settings.Global.putString(
                context.getContentResolver(), 
                "carlink_silent_device_id", 
                ""
            );
            
            android.provider.Settings.Global.putString(
                context.getContentResolver(), 
                "carlink_silent_device_name", 
                ""
            );
            
            KLog.i("已清除静默回连状态");
            
        } catch (Exception e) {
            KLog.e("清除静默回连状态失败", e);
        }
    }

    private void notifyMainActivityUpdateState() {
        if (mContext == null) {
            return;
        }
        
        try {
            Intent intent = new Intent("com.bicv.carlink.SILENT_RECONNECT_SUCCESS");
            intent.putExtra("device_id", mConnectedDeviceId);
            intent.putExtra("device_name", mConnectedDeviceName);
            mContext.sendBroadcast(intent);
            
            KLog.i("已发送MainActivity状态更新通知");
            
        } catch (Exception e) {
            KLog.e("发送MainActivity状态更新通知失败", e);
        }
    }

    public void preWarmMainActivityState() {
        if (!mIsSilentReconnectSuccess) {
            return;
        }
        
        KLog.i("预热MainActivity状态");
        
        try {
            Events.CarLinkConnectStatusEvent connectEvent =
                new Events.CarLinkConnectStatusEvent(
                    Constants.EVENT_KEY_CONNECT_STATUS_CHANGED,
                    true, 
                    new java.util.ArrayList<>()
                );
            
            LiveEventBus.get(Events.CarLinkConnectStatusEvent.class).post(connectEvent);
            
            KLog.i("已发送MainActivity预热事件");
            
        } catch (Exception e) {
            KLog.e("发送MainActivity预热事件失败", e);
        }
    }

    public void destroy() {
        KLog.i("销毁MainActivityStateManager");
        
        try {
            LiveEventBus.get(SilentReconnectStateEvent.class).removeObserver(this::handleSilentReconnectStateEvent);
        } catch (Exception e) {
            KLog.e("取消LiveEventBus监听失败", e);
        }
        
        mContext = null;
        mIsSilentReconnectSuccess = false;
        mConnectedDeviceId = "";
        mConnectedDeviceName = "";
    }
    
    public boolean isSilentReconnectSuccess() { return mIsSilentReconnectSuccess; }
    public String getConnectedDeviceId() { return mConnectedDeviceId; }
    public String getConnectedDeviceName() { return mConnectedDeviceName; }
}
