package com.bicv.carlink.library_aidl;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;

/**
 * Created by Vergil on 2025/2/27.
 */
public class IMobileDeviceBean implements Parcelable {
    private String deviceId;
    private String deviceModel;
    private int connectType;
    private String productName;
    private String productIconName;
    private byte[] productIcon;

    public IMobileDeviceBean(String deviceId, String deviceModel, int connectType, String productName, String productIconName, byte[] productIcon) {
        this.deviceId = deviceId;
        this.deviceModel = deviceModel;
        this.connectType = connectType;
        this.productName = productName;
        this.productIconName = productIconName;
        this.productIcon = productIcon;
    }

    protected IMobileDeviceBean(Parcel in) {
        deviceId = in.readString();
        deviceModel = in.readString();
        connectType = in.readInt();
        productName = in.readString();
        productIconName = in.readString();
        productIcon = in.createByteArray();
    }

    public static final Creator<IMobileDeviceBean> CREATOR = new Creator<IMobileDeviceBean>() {
        @Override
        public IMobileDeviceBean createFromParcel(Parcel in) {
            return new IMobileDeviceBean(in);
        }

        @Override
        public IMobileDeviceBean[] newArray(int size) {
            return new IMobileDeviceBean[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(deviceId);
        dest.writeString(deviceModel);
        dest.writeInt(connectType);
        dest.writeString(productName);
        dest.writeString(productIconName);
        dest.writeByteArray(productIcon);
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getDeviceModel() {
        return deviceModel;
    }

    public void setDeviceModel(String deviceModel) {
        this.deviceModel = deviceModel;
    }

    public int getConnectType() {
        return connectType;
    }

    public void setConnectType(int connectType) {
        this.connectType = connectType;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductIconName() {
        return productIconName;
    }

    public void setProductIconName(String productIconName) {
        this.productIconName = productIconName;
    }

    public byte[] getProductIcon() {
        return productIcon;
    }

    public void setProductIcon(byte[] productIcon) {
        this.productIcon = productIcon;
    }

    @Override
    public String toString() {
        return "IMobileDeviceBean{" +
                "deviceId='" + deviceId + '\'' +
                ", deviceModel=" + deviceModel +
                ", connectType=" + connectType +
                ", productName='" + productName + '\'' +
                ", productIconName='" + productIconName + '\'' +
                ", productIcon=" + Arrays.toString(productIcon) +
                '}';
    }
}
