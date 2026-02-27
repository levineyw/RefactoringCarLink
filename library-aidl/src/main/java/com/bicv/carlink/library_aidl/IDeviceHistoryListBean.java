package com.bicv.carlink.library_aidl;

import android.os.Parcel;
import android.os.Parcelable;

public class IDeviceHistoryListBean implements Parcelable {
    private String deviceName;
    private String deviceAddress;
    private boolean deviceStatus;
    private long lastConnectTime;
    private int connectMethod;

    public IDeviceHistoryListBean(String deviceName, String deviceAddress, boolean deviceStatus, long lastConnectTime, int connectMethod) {
        this.deviceName = deviceName;
        this.deviceAddress = deviceAddress;
        this.deviceStatus = deviceStatus;
        this.lastConnectTime = lastConnectTime;
        this.connectMethod = connectMethod;
    }

    public IDeviceHistoryListBean() {
    }

    protected IDeviceHistoryListBean(Parcel in) {
        deviceName = in.readString();
        deviceAddress = in.readString();
        deviceStatus = in.readByte() != 0;
        lastConnectTime = in.readLong();
        connectMethod = in.readInt();
    }

    public static final Creator<IDeviceHistoryListBean> CREATOR = new Creator<IDeviceHistoryListBean>() {
        @Override
        public IDeviceHistoryListBean createFromParcel(Parcel in) {
            return new IDeviceHistoryListBean(in);
        }

        @Override
        public IDeviceHistoryListBean[] newArray(int size) {
            return new IDeviceHistoryListBean[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(deviceName);
        dest.writeString(deviceAddress);
        dest.writeByte((byte) (deviceStatus ? 1 : 0));
        dest.writeLong(lastConnectTime);
        dest.writeInt(connectMethod);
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

    public boolean isDeviceStatus() {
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
}
