package com.bicv.carlink.library_aidl;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;

/**
 * Created by Vergil on 2025/1/15.
 */
public class INavInfoBean implements Parcelable {
    private boolean isNavigating;
    private byte[] directionIcon;
    private String distance;
    private String distanceUnit;
    private String operation;
    private String where;
    private String title1;
    private String title2;
    private int appId;

    public INavInfoBean(boolean isNavigating, byte[] directionIcon, String distance, String distanceUnit, String operation, String where, String title1, String title2, int appId) {
        this.isNavigating = isNavigating;
        this.directionIcon = directionIcon;
        this.distance = distance;
        this.distanceUnit = distanceUnit;
        this.operation = operation;
        this.where = where;
        this.title1 = title1;
        this.title2 = title2;
        this.appId = appId;
    }

    protected INavInfoBean(Parcel in) {
        isNavigating = in.readByte() != 0;
        directionIcon = in.createByteArray();
        distance = in.readString();
        distanceUnit = in.readString();
        operation = in.readString();
        where = in.readString();
        title1 = in.readString();
        title2 = in.readString();
        appId = in.readInt();
    }

    public static final Creator<INavInfoBean> CREATOR = new Creator<INavInfoBean>() {
        @Override
        public INavInfoBean createFromParcel(Parcel in) {
            return new INavInfoBean(in);
        }

        @Override
        public INavInfoBean[] newArray(int size) {
            return new INavInfoBean[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeByte((byte) (isNavigating ? 1 : 0));
        parcel.writeByteArray(directionIcon);
        parcel.writeString(distance);
        parcel.writeString(distanceUnit);
        parcel.writeString(operation);
        parcel.writeString(where);
        parcel.writeString(title1);
        parcel.writeString(title2);
        parcel.writeInt(appId);
    }

    public boolean isNavigating() {
        return isNavigating;
    }

    public byte[] getDirectionIcon() {
        return directionIcon;
    }

    public String getDistance() {
        return distance;
    }

    public String getDistanceUnit() {
        return distanceUnit;
    }

    public String getOperation() {
        return operation;
    }

    public String getWhere() {
        return where;
    }

    public String getTitle1() {
        return title1;
    }

    public String getTitle2() {
        return title2;
    }

    public int getAppId() {
        return appId;
    }

    @Override
    public String toString() {
        return "INavInfoBean{" +
                "isNavigating=" + isNavigating +
                ", directionIcon=" + Arrays.toString(directionIcon) +
                ", distance='" + distance + '\'' +
                ", distanceUnit='" + distanceUnit + '\'' +
                ", operation='" + operation + '\'' +
                ", where='" + where + '\'' +
                ", title1='" + title1 + '\'' +
                ", title2='" + title2 + '\'' +
                ", appId='" + appId + '\'' +
                '}';
    }
}
