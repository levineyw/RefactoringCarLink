package com.bicv.carlink.data.source;

import androidx.annotation.Nullable;

import com.bicv.carlink.data.bean.CarLinkBean;
import com.ucar.vehiclesdk.UCarCommon;

/**
 * Created by Vergil on 2025/1/9.
 */
public interface LocalDataSource {

    /**
     * MMKV
     */
    boolean getIsConnected();
    void updateIsConnected(boolean isConnected);

    @Nullable
    UCarCommon.CallInfo getLastCallInfo();
    void updateLastCallInfo(UCarCommon.CallInfo callInfo);

    int getVehicleGear();
    void updateVehicleGear(int vehicleGear);

    boolean getVehicleGearIsP();
    void updateVehicleGearIsP(boolean isGearInP);

    boolean getVehiclePowerIsON();
    void updateVehiclePowerIsON(boolean isPowerON);

    boolean getAppIsInForeground();
    void updateAppIsInForeground(boolean isInForeground);

    String getDeviceId();
    void updateDeviceId(String mDeviceId);

    int getLastConnectApp();
    void updateLastConnectApp(int lastConnectApp);

    boolean getNeedBackToTheLink();
    boolean getForceNeedBackToTheLink();
    void updateNeedBackToTheLink(boolean needBackToTheLink, int fromWhere);
    void updateForceNeedBackToTheLink(boolean needBackToTheLink);

    boolean getIsNavigating();
    void updateIsNavigating(boolean isNavigating);

    boolean getFirstFullScreen();
    void updateFirstFullScreen(boolean firstFullScreen);

    boolean getDontRestrictionForever();
    void updateDontRestrictionForever(boolean dontShow);

    boolean getAlreadyBootCompleted();
    void updateAlreadyBootCompleted(boolean alreadyBootCompleted);


    /**
     * Room数据库
     */
    CarLinkBean.DeviceHistoryBean getDeviceHistoryFromDB();

    void deleteFullDeviceHistoryToDB();

    CarLinkBean.DeviceHistoryListBean getDeviceHistoryDataItemFromDB(String deviceAddress);

    void insertOrUpdateDeviceHistoryDataItemToDB(CarLinkBean.DeviceHistoryListBean deviceHistoryListBean);

    void deleteDeviceHistoryDataItemToDBByAddress(String deviceAddress);
}
