package com.bicv.carlink.data.source.local.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "device_history_data_item",
        indices = {
                @Index(value = "deviceAddress", unique = true),
                @Index(value = "historyId")
        }
)
public class DeviceHistoryDataItemEntity {
    private long historyId;
    private String deviceName;
    @PrimaryKey
    @NonNull
    private String deviceAddress;
    private boolean deviceStatus;
    private long lastConnectTime;
    private int connectMethod;

    public DeviceHistoryDataItemEntity() {}

    public DeviceHistoryDataItemEntity(long historyId, String deviceName, @NonNull String deviceAddress,
                                       boolean deviceStatus, long lastConnectTime, int connectMethod) {
        this.historyId = historyId;
        this.deviceName = deviceName;
        this.deviceAddress = deviceAddress;
        this.deviceStatus = deviceStatus;
        this.lastConnectTime = lastConnectTime;
        this.connectMethod = connectMethod;
    }

    public long getHistoryId() {
        return historyId;
    }

    public void setHistoryId(long historyId) {
        this.historyId = historyId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getDeviceAddress() {
        return deviceAddress;
    }

    public void setDeviceAddress(String deviceAddress) {
        this.deviceAddress = deviceAddress;
    }

    public boolean getDeviceStatus() {
        return deviceStatus;
    }

    public void setDeviceStatus(boolean deviceStatus) {
        this.deviceStatus = deviceStatus;
    }

    public long getLastConnectTime() {
        return lastConnectTime;
    }

    public void setLastConnectTime(long lastConnectTime) {
        this.lastConnectTime = lastConnectTime;
    }

    public int getConnectMethod() {
        return connectMethod;
    }

    public void setConnectMethod(int connectMethod) {
        this.connectMethod = connectMethod;
    }

    @Override
    public String toString() {
        return "DeviceHistoryDataItemEntity{" +
                "historyId=" + historyId +
                ", deviceName='" + deviceName + '\'' +
                ", deviceAddress='" + deviceAddress + '\'' +
                ", deviceStatus=" + deviceStatus +
                ", lastConnectTime=" + lastConnectTime +
                ", connectMethod=" + connectMethod +
                '}';
    }
}
