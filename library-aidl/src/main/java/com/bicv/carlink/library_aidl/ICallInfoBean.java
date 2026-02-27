package com.bicv.carlink.library_aidl;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * Created by Vergil on 2025/1/15.
 */
public class ICallInfoBean implements Parcelable {
    public CallState callState;
    public String number;
    public String name;
    public boolean isIPCall;
    public int connectedTime;
    public boolean isNeedShowFloatingWindow;
    public int inCallAppId;

    public ICallInfoBean(CallState callState, String number, String name, boolean isIPCall, int connectedTime, boolean isNeedShowFloatingWindow, int inCallAppId) {
        this.callState = callState;
        this.number = number;
        this.name = name;
        this.isIPCall = isIPCall;
        this.connectedTime = connectedTime;
        this.isNeedShowFloatingWindow = isNeedShowFloatingWindow;
        this.inCallAppId = inCallAppId;
    }

    protected ICallInfoBean(Parcel in) {
        callState = CallState.valueOf(in.readString());
        number = in.readString();
        name = in.readString();
        isIPCall = in.readByte() != 0;
        connectedTime = in.readInt();
        isNeedShowFloatingWindow = in.readByte() != 0;
        inCallAppId = in.readInt();
    }

    public static final Creator<ICallInfoBean> CREATOR = new Creator<ICallInfoBean>() {
        @Override
        public ICallInfoBean createFromParcel(Parcel in) {
            return new ICallInfoBean(in);
        }

        @Override
        public ICallInfoBean[] newArray(int size) {
            return new ICallInfoBean[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(callState.name());
        dest.writeString(number);
        dest.writeString(name);
        dest.writeByte((byte) (isIPCall ? 1 : 0));
        dest.writeInt(connectedTime);
        dest.writeByte((byte) (isNeedShowFloatingWindow ? 1 : 0));
        dest.writeInt(inCallAppId);
    }

    @Override
    public String toString() {
        return "ICallInfoBean{callState=" + callState + ", number='" + number + '\'' + ", name='" + name + '\'' + ", isIPCall=" + isIPCall + ", connectedTime=" + connectedTime + ", isNeedShowFloatingWindow=" + isNeedShowFloatingWindow + ", inCallAppId=" + inCallAppId + '}';
    }
}
