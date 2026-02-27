package com.bicv.carlink.CarBt;

import android.text.TextUtils;

public class CarBtInfo {
    public static final int CARLINK_CONNECT_STATE_START_ADV = 0;
    public static final int CARLINK_CONNECT_STATE_CONNECTING = 1;
    public static final int CARLINK_CONNECT_STATE_CONNECTED = 2;
    public static final int CARLINK_CONNECT_STATE_DISCONNECT = 3;

    public static final int BLUETOOTH_CONNECT_STATE_FINDING = 0;
    public static final int BLUETOOTH_CONNECT_STATE_CONNECTING = 1;
    public static final int BLUETOOTH_CONNECT_STATE_CONNECTED = 2;
    public static final int BLUETOOTH_CONNECT_STATE_DISCONNECT = 3;

    private String deviceName;
    private String deviceMac;
    private int carlinkConnectState;
    private int bluetoothConnectState;

    public CarBtInfo(String deviceName,
                     String deviceMac,
                     int carlinkConnectState,
                     int bluetoothConnectState) {
        this.deviceName = deviceName;
        this.deviceMac = deviceMac;
        this.carlinkConnectState = carlinkConnectState;
        this.bluetoothConnectState = bluetoothConnectState;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getDeviceMac() {
        return deviceMac;
    }

    public void setDeviceMac(String deviceMac) {
        this.deviceMac = deviceMac;
    }

    public int getCarlinkConnectState() {
        return carlinkConnectState;
    }

    public void setCarlinkConnectState(int carlinkConnectState) {
        this.carlinkConnectState = carlinkConnectState;
    }

    public int getBluetoothConnectState() {
        return bluetoothConnectState;
    }

    public void setBluetoothConnectState(int bluetoothConnectState) {
        this.bluetoothConnectState = bluetoothConnectState;
    }

    public boolean isSame(CarBtInfo info) {
        if (info == null) return false;
        return TextUtils.equals(info.deviceName, deviceName)
                && TextUtils.equals(info.deviceMac, deviceMac)
                && info.carlinkConnectState == carlinkConnectState
                && info.bluetoothConnectState == bluetoothConnectState;
    }

    public CarBtInfo copy() {
        return new CarBtInfo(deviceName, deviceMac, carlinkConnectState, bluetoothConnectState);
    }

    @Override
    public String toString() {
        return "CarBtInfo{" +
                "deviceName='" + deviceName + '\'' +
                ", deviceMac='" + deviceMac + '\'' +
                ", carlinkConnectState=" + carlinkConnectState +
                ", bluetoothConnectState=" + bluetoothConnectState +
                '}';
    }
}
