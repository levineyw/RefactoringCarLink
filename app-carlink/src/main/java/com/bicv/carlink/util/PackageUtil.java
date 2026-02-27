package com.bicv.carlink.util;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import java.util.List;

public class PackageUtil {
    public static boolean isInstalled(Context context, String packageName) {
        PackageManager pm = context.getPackageManager();
        List<PackageInfo> applications = pm.getInstalledPackages(0);
        if (applications != null) {
            for (PackageInfo info : applications) {
                if (info.packageName.equals(packageName)) {
                    return true;
                }
            }
        }
        return false;
    }
}
