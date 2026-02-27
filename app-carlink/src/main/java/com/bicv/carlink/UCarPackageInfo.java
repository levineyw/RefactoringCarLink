package com.bicv.carlink;

import android.content.Intent;
import android.graphics.Bitmap;
import android.text.TextUtils;

import com.ucar.vehiclesdk.UCarCommon;

public class UCarPackageInfo {
    private int id = -1;
    private Bitmap icon;
    private Intent intent;
    private String packageName;
    private String name;
    private int iconSize;
    private UCarCommon.AppCategory category;

    public Bitmap getIcon() {
        return icon;
    }

    public void setIcon(Bitmap icon) {
        this.icon = icon;
    }

    public Intent getIntent() {
        return intent;
    }

    public void setIntent(Intent intent) {
        this.intent = intent;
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

    public UCarCommon.AppCategory getCategory() {
        return category;
    }

    public void setCategory(UCarCommon.AppCategory category) {
        this.category = category;
    }

    public boolean isSame(UCarPackageInfo info) {
        if (info == null) return false;
        return info.id == id
                && TextUtils.equals(info.packageName, packageName)
                && TextUtils.equals(info.name, name)
                && info.category == category;
    }

    public boolean isSameIcon(UCarPackageInfo info) {
        if (info == null) return false;
        if (info.icon == null && icon == null) {
            return true;
        } else if (info.icon == null || icon == null) {
            return false;
        } else {
            return info.iconSize == iconSize;
        }
    }
}
