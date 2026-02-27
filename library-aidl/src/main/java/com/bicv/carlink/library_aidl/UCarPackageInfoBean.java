package com.bicv.carlink.library_aidl;

import android.graphics.Bitmap;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.Objects;

/**
 * Created by Vergil on 2025/1/9.
 */
public class UCarPackageInfoBean implements Parcelable {
    private int id = -1;
    private Bitmap icon;
    private int appCategory;
    private String packageName;
    private String name;
    private int iconSize;

    public UCarPackageInfoBean() {
    }

    public UCarPackageInfoBean(int id, Bitmap icon, int appCategory, String packageName, String name, int iconSize) {
        this.id = id;
        this.icon = icon;
        this.appCategory = appCategory;
        this.packageName = packageName;
        this.name = name;
        this.iconSize = iconSize;
    }
    protected UCarPackageInfoBean(Parcel in) {
        id = in.readInt();
        icon = in.readParcelable(Bitmap.class.getClassLoader());
        appCategory = in.readInt();
        packageName = in.readString();
        name = in.readString();
        iconSize = in.readInt();
    }


    public static final Creator<UCarPackageInfoBean> CREATOR = new Creator<UCarPackageInfoBean>() {
        @Override
        public UCarPackageInfoBean createFromParcel(Parcel in) {
            return new UCarPackageInfoBean(in);
        }

        @Override
        public UCarPackageInfoBean[] newArray(int size) {
            return new UCarPackageInfoBean[size];
        }
    };

    public Bitmap getIcon() {
        return icon;
    }

    public void setIcon(Bitmap icon) {
        this.icon = icon;
    }

    public int getAppCategory() {
        return appCategory;
    }

    public void setAppCategory(int appCategory) {
        this.appCategory = appCategory;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getIconSize() {
        return iconSize;
    }

    public void setIconSize(int iconSize) {
        this.iconSize = iconSize;
    }

    public boolean isSame(UCarPackageInfoBean info) {
        if (info == null) return false;
        return info.id == id
                && Objects.equals(info.packageName, packageName)
                && Objects.equals(info.name, name);
    }

    public boolean isSameIcon(UCarPackageInfoBean info) {
        if (info == null) return false;
        if (info.icon == null && icon == null) {
            return true;
        } else if (info.icon == null || icon == null) {
            return false;
        } else {
            return info.iconSize == iconSize && info.icon.sameAs(icon);
        }
    }

    @Override
    public String toString() {
        return "UCarPackageInfoBean {\n" +
                "  id=" + id + ",\n" +
                "  icon=" + (icon != null ? "Bitmap" : "null") + ",\n" +
                "  appCategory=" + appCategory + ",\n" +
                "  packageName='" + packageName + "',\n" +
                "  name='" + name + "',\n" +
                "  iconSize=" + iconSize + "\n" +
                '}';
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeParcelable(icon, flags);
        dest.writeInt(appCategory);
        dest.writeString(packageName);
        dest.writeString(name);
        dest.writeInt(iconSize);
    }
}