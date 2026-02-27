package com.bicv.carlink.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import com.ucar.vehiclesdk.UCarCommon;

public class CoordinateUtil {
    private static final String TAG = "CoordinateUtil";
    private static final double x_PI = 3.14159265358979324 * 3000.0 / 180.0;

    private static final String PACKAGE_NAME_GAODE = "com.autonavi.minimap";
    private static final String PACKAGE_NAME_BAIDU = "com.baidu.BaiduMap";

    private static double[] transformBD09ToGCJ02(double lng, double lat) {
        double x = lng - 0.0065;
        double y = lat - 0.006;
        double z = Math.sqrt(x * x + y * y) - 0.00002 * Math.sin(y * x_PI);
        double theta = Math.atan2(y, x) - 0.000003 * Math.cos(x * x_PI);
        double GCJ08Lng = z * Math.cos(theta);
        double GCJ08Lat = z * Math.sin(theta);
        return new double[]{GCJ08Lng, GCJ08Lat};
    }

    public static boolean tryLaunchGaodeMap(Context context, UCarCommon.POIAddress address) {
        if (!PackageUtil.isInstalled(context, PACKAGE_NAME_GAODE)) {
            return false;
        }
        StringBuilder stringBuilder = new StringBuilder();
        UCarCommon.POIDetailInfo detailInfo = address.getDetailInfo();
        if (detailInfo != null) {
            if (detailInfo.getType() == UCarCommon.CoordinateType.BD09) {
                double[] lngLat = CoordinateUtil.transformBD09ToGCJ02(detailInfo.getLongitude(), detailInfo.getLatitude());
                detailInfo = new UCarCommon.POIDetailInfo(
                        UCarCommon.CoordinateType.GCJ02, lngLat[1], lngLat[0]
                );
            }
            stringBuilder.append("androidamap://navi?sourceApplication=amap")
                    .append("&dev=").append(detailInfo.getType() == UCarCommon.CoordinateType.WGS84 ? 1 : 0)
                    .append("&lat=").append(detailInfo.getLatitude())
                    .append("&lon=").append(detailInfo.getLongitude());
            if (!TextUtils.isEmpty(address.getName())) {
                stringBuilder.append("&keywords=").append(address.getName());
            }
        } else {
            stringBuilder.append("androidamap://poi?sourceApplication=amap")
                    .append("&keywords=").append(address.getName());
        }
        Intent intent = new Intent("android.intent.action.VIEW", Uri.parse(stringBuilder.toString()));
        intent.setPackage(PACKAGE_NAME_GAODE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "start gaode map failed", e);
            return false;
        }
    }

    public static boolean tryLaunchBaiduMap(Context context, UCarCommon.POIAddress address) {
        if (!PackageUtil.isInstalled(context, PACKAGE_NAME_BAIDU)) {
            return false;
        }
        UCarCommon.POIDetailInfo detailInfo = address.getDetailInfo();
        StringBuilder stringBuilder = new StringBuilder();
        if (detailInfo == null) {
            stringBuilder.append("baidumap://map/place/search?query=")
                    .append(address.getName());
        } else {
            stringBuilder.append("baidumap://map/direction?destination=");
            if (!TextUtils.isEmpty(address.getName())) {
                stringBuilder.append("name:").append(address.getName()).append("|")
                        .append("latlng:");
            }
            stringBuilder.append(detailInfo.getLatitude())
                    .append(",")
                    .append(detailInfo.getLongitude());
            if (detailInfo.getType() == UCarCommon.CoordinateType.WGS84) {
                stringBuilder.append("&coord_type=wgs84");
            } else if (detailInfo.getType() == UCarCommon.CoordinateType.GCJ02) {
                stringBuilder.append("&coord_type=gcj02");
            } else {
                stringBuilder.append("&coord_type=bd09ll");
            }
        }
        stringBuilder.append("&src=andr.baidu.openAPIdemo");
        Intent intent = new Intent("android.intent.action.VIEW", Uri.parse(stringBuilder.toString()));
        intent.setPackage(PACKAGE_NAME_BAIDU);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "start baidu map failed", e);
            return false;
        }
    }
}