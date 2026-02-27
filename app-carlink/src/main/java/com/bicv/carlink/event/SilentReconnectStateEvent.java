package com.bicv.carlink.event;

import com.bicv.carlink.MyApplication;
import com.bicv.carlink.R;
import com.bicv.carlink.UCarPackageInfo;
import com.jeremyliao.liveeventbus.core.LiveEvent;

import java.util.List;

public class SilentReconnectStateEvent implements LiveEvent {

    public enum State {
        STARTED,        // 回连开始
        PROGRESS,       // 回连进度更新
        SUCCESS,        // 回连成功
        FAILED,         // 回连失败
        TIMEOUT,        // 回连超时
        APP_LIST_UPDATED, // 应用列表更新
        CONNECTION_STATE_CHANGED, // 连接状态变化
        BLUETOOTH_STATE_CHANGED // 蓝牙状态变化
    }

    public final State state;
    public final String deviceId;
    public final String deviceName;
    public final int progress;
    public final String message;
    public final int errorCode;
    public final List<UCarPackageInfo> appList;
    public final boolean connected;
    public final String deviceAddress;

    private SilentReconnectStateEvent(State state, String deviceId, String deviceName, int progress, String message, int errorCode, List<UCarPackageInfo> appList, boolean connected, String deviceAddress) {
        this.state = state;
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.progress = progress;
        this.message = message;
        this.errorCode = errorCode;
        this.appList = appList;
        this.connected = connected;
        this.deviceAddress = deviceAddress;
    }

    public static SilentReconnectStateEvent started(String deviceId) {
        return new SilentReconnectStateEvent(State.STARTED, deviceId, null, 0, null, 0, null, false, null);
    }

    public static SilentReconnectStateEvent progress(int progress, String message) {
        return new SilentReconnectStateEvent(State.PROGRESS, null, null, progress, message, 0, null, false, null);
    }

    public static SilentReconnectStateEvent success(String deviceId, String deviceName) {
        return new SilentReconnectStateEvent(State.SUCCESS, deviceId, deviceName, 100, MyApplication.INSTANCE.getString(R.string.carlink_connect_success), 0, null, true, null);
    }

    public static SilentReconnectStateEvent failed(String deviceId, String message, int errorCode) {
        return new SilentReconnectStateEvent(State.FAILED, deviceId, null, 0, message, errorCode, null, false, null);
    }

    public static SilentReconnectStateEvent timeout(String deviceId) {
        return new SilentReconnectStateEvent(State.TIMEOUT, deviceId, null, 0, MyApplication.INSTANCE.getString(R.string.carlink_reconnect_timeout), -1, null, false, null);
    }

    public static SilentReconnectStateEvent appListUpdated(List<UCarPackageInfo> appList) {
        return new SilentReconnectStateEvent(State.APP_LIST_UPDATED, null, null, 0, null, 0, appList, false, null);
    }

    public static SilentReconnectStateEvent connectionStateChanged(boolean connected, String deviceName) {
        return new SilentReconnectStateEvent(State.CONNECTION_STATE_CHANGED, null, deviceName, 0, null, 0, null, connected, null);
    }

    public static SilentReconnectStateEvent bluetoothStateChanged(boolean connected, String deviceAddress) {
        return new SilentReconnectStateEvent(State.BLUETOOTH_STATE_CHANGED, null, null, 0, null, 0, null, connected, deviceAddress);
    }

    @Override
    public String toString() {
        return "SilentReconnectStateEvent{" +
               "state=" + state +
               ", deviceId='" + deviceId + '\'' +
               ", deviceName='" + deviceName + '\'' +
               ", progress=" + progress +
               ", message='" + message + '\'' +
               ", errorCode=" + errorCode +
               ", appList=" + (appList != null ? appList.size() : 0) + " apps" +
               ", connected=" + connected +
               ", deviceAddress='" + deviceAddress + '\'' +
               '}';
    }
}