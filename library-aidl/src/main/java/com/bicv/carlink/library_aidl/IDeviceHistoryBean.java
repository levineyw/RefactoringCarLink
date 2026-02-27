package com.bicv.carlink.library_aidl;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.List;

public class IDeviceHistoryBean implements Parcelable {
    private long timeStamp;
    private List<IDeviceHistoryListBean> data;

    public IDeviceHistoryBean(long timeStamp, List<IDeviceHistoryListBean> data) {
        this.timeStamp = timeStamp;
        this.data = data;
    }

    protected IDeviceHistoryBean(Parcel in) {
        timeStamp = in.readLong();
        data = new ArrayList<>();
        in.readList(data, IDeviceHistoryListBean.class.getClassLoader());
    }

    public static final Creator<IDeviceHistoryBean> CREATOR = new Creator<IDeviceHistoryBean>() {
        @Override
        public IDeviceHistoryBean createFromParcel(Parcel in) {
            return new IDeviceHistoryBean(in);
        }

        @Override
        public IDeviceHistoryBean[] newArray(int size) {
            return new IDeviceHistoryBean[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(timeStamp);
        dest.writeList(data);
    }

    public long getTimeStamp() {
        return timeStamp;
    }

    public void setTimeStamp(long timeStamp) {
        this.timeStamp = timeStamp;
    }

    public List<IDeviceHistoryListBean> getData() {
        return data;
    }

    public void setData(List<IDeviceHistoryListBean> data) {
        this.data = data;
    }
}