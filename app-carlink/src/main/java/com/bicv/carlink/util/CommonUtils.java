package com.bicv.carlink.util;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.text.TextUtils;
import android.util.Log;

import com.bicv.carlink.Constants;
import com.bicv.carlink.MainActivity;
import com.bicv.carlink.data.bean.CarLinkBean;
import com.bicv.carlink.data.source.local.db.entity.DeviceHistoryDataItemEntity;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

public class CommonUtils {

    private static final String TAG = CommonUtils.class.getSimpleName();

    public static byte[] getBluetoothMac(Context context) {
        byte[] macBytes = new byte[Constants.CAR_ID_SIZE];
        BluetoothManager bluetoothManager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        @SuppressLint("HardwareIds") String mac = bluetoothManager.getAdapter().getAddress();
        Log.i(TAG, "car mac:" + mac + ", is connected before: " +
                (UCarAdapter.getPhoneIdByBtMac(mac, context.getApplicationContext()) != null ? "true" : " false"));
        if (mac != null) {
            String[] strArr = mac.split(":");
            for (int i = 0; i < strArr.length; i++) {
                int value = Integer.parseInt(strArr[i], 16);
                macBytes[i] = (byte) value;
            }
        } else {
            Log.e(TAG, "Temporarily use random numbers as IDs, only for testing");
            Random mRandom = new Random();
            mRandom.nextBytes(macBytes);
        }

        return macBytes;
    }

    public static byte[] generateCarId(Context context) {
        /*
         * 目前使用蓝牙MAC地址作为车机的唯一标识符，如果无法获取，可以使用其它能够唯一标示车机的ID生成，
         * 但是需要初始化SDK时，设置不支持自动回连
         */
        SharedPreferences prefs = context.getSharedPreferences(Constants.CAR_ID_PREFS, Context.MODE_PRIVATE);
        String id = prefs.getString(Constants.CAR_ID_KEY, "");

        if (TextUtils.isEmpty(id)) {
            byte[] raw = getBluetoothMac(context);
            id = Base64.getEncoder().encodeToString(raw);
            prefs.edit().putString(Constants.CAR_ID_KEY, id).apply();
            Log.d(TAG, "raw id = " + Arrays.toString(raw));
        }
        Log.d(TAG, "id = " + id);

        return Base64.getDecoder().decode(id);
    }

    public static void notifySwitchDayOrNight(Configuration configuration) {
        int nightModeFlags = configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        switch (nightModeFlags) {
            case Configuration.UI_MODE_NIGHT_YES:
                UCarAdapter.getInstance().notifySwitchDayOrNight(UCarCommon.DayNightMode.NIGHT_MODE);
                break;
            case Configuration.UI_MODE_NIGHT_NO:
                UCarAdapter.getInstance().notifySwitchDayOrNight(UCarCommon.DayNightMode.DAY_MODE);
                break;
            case Configuration.UI_MODE_NIGHT_UNDEFINED:
                UCarAdapter.getInstance().notifySwitchDayOrNight(UCarCommon.DayNightMode.UNKNOWN_MODE);
                break;
        }
    }

    public static  <T> ArrayList<UCarCommon.AppDetailInfo> getRemoteAppDetailInfo(String deviceId, List<T> appGeneralList, Function<T, Integer> function) {
        ArrayList<UCarCommon.AppDetailInfo> all;
        if (appGeneralList.size() <= Constants.APP_DETAIL_PAGE_SIZE_LIMIT) {
            ArrayList<Integer> list = new ArrayList<>(appGeneralList.size());
            for (T info : appGeneralList) {
                list.add(function.apply(info));
            }
            all = UCarAdapter.getInstance().getAppDetailInfo(deviceId, list);
        } else {
            all = new ArrayList<>();
            int size = appGeneralList.size();
            int index = 0;
            while (index < size) {
                ArrayList<Integer> list = new ArrayList<>(Math.min(Constants.APP_DETAIL_PAGE_SIZE_LIMIT, size - index));
                for (int count = 0; index < size && count < Constants.APP_DETAIL_PAGE_SIZE_LIMIT; index++, count++) {
                    list.add(function.apply(appGeneralList.get(index)));
                }
                ArrayList<UCarCommon.AppDetailInfo> infoList = UCarAdapter.getInstance().getAppDetailInfo(deviceId, list);
                if (infoList != null && infoList.size() > 0) {
                    all.addAll(infoList);
                }
            }
        }
        return all;
    }

    /**
     * 将 CarLinkBean.DeviceHistoryBean 转换为实体类
     */
    public static List<DeviceHistoryDataItemEntity> toEntity(
            CarLinkBean.DeviceHistoryBean deviceHistoryBean) {
        List<DeviceHistoryDataItemEntity> listEntities = new ArrayList<>();

        for (CarLinkBean.DeviceHistoryListBean item : deviceHistoryBean.getData()) {
            DeviceHistoryDataItemEntity entity = new DeviceHistoryDataItemEntity(
                    -1,
                    item.getDeviceName(),
                    item.getDeviceAddress(),
                    item.getDeviceStatus(),
                    item.getLastConnectTime(),
                    item.getConnectMethod()
            );
            listEntities.add(entity);
        }

        return listEntities;
    }

    /**
     * 将实体类转换为 CarLinkBean.DeviceHistoryBean
     */
    public static CarLinkBean.DeviceHistoryBean toBean(
            List<DeviceHistoryDataItemEntity> listEntities) {

        List<CarLinkBean.DeviceHistoryListBean> listBeans = new ArrayList<>();
        for (DeviceHistoryDataItemEntity entity : listEntities) {
            CarLinkBean.DeviceHistoryListBean bean = new CarLinkBean.DeviceHistoryListBean(
                    entity.getDeviceName(),
                    entity.getDeviceAddress(),
                    entity.getDeviceStatus(),
                    entity.getLastConnectTime(),
                    entity.getConnectMethod()
            );
            listBeans.add(bean);
        }

        return new CarLinkBean.DeviceHistoryBean(System.currentTimeMillis(),
                new ArrayList<>(listBeans));
    }

    public static void backToForeground(Context context) {
        Intent foreground = new Intent(context, MainActivity.class);
        foreground.addCategory(Intent.CATEGORY_LAUNCHER);
        foreground.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(foreground);
    }

}
