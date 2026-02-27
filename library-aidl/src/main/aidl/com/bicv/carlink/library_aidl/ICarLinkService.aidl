// ICarLinkService.aidl
package com.bicv.carlink.library_aidl;

// Declare any non-default types here with import statements
import com.bicv.carlink.library_aidl.IAppListCallback;
import com.bicv.carlink.library_aidl.IMediaInfoCallback;
import com.bicv.carlink.library_aidl.UCarPackageInfoBean;
import com.bicv.carlink.library_aidl.IConnectPhoneCallback;
import com.bicv.carlink.library_aidl.IDeviceHistoryCallback;
import com.bicv.carlink.library_aidl.ICallInfoCallback;
import com.bicv.carlink.library_aidl.INavInfoCallback;
import com.bicv.carlink.library_aidl.IAppInForegroundCallback;
import com.bicv.carlink.library_aidl.IDeviceHistoryBean;
import com.bicv.carlink.library_aidl.MusicInfoBean;
import com.bicv.carlink.library_aidl.IDisconnectPhoneCallback;
import com.bicv.carlink.library_aidl.IMobileDeviceBean;

interface ICarLinkService {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */

    // 设备列表回调
    void registerAppListCallback(IAppListCallback callback);
    void unregisterAppListCallback(IAppListCallback callback);

    // 音乐信息回调
    void registerMediaInfoCallback(IMediaInfoCallback callback);
    void unregisterMediaInfoCallback(IMediaInfoCallback callback);

    // 连接状态回调
    void registerConnectStatusCallback(IConnectPhoneCallback callback);
    void unregisterConnectStatusCallback(IConnectPhoneCallback callback);

    // 设备历史回调
    void registerDeviceHistoryCallback(IDeviceHistoryCallback callback);
    void unregisterDeviceHistoryCallback(IDeviceHistoryCallback callback);

    // 呼叫信息回调
    void registerCallInfoCallback(ICallInfoCallback callback);
    void unregisterCallInfoCallback(ICallInfoCallback callback);

    // 导航信息回调
    void registerNavInfoCallback(INavInfoCallback callback);
    void unregisterNavInfoCallback(INavInfoCallback callback);

    // 当前应用是否在前台回调
    void registerAppInForegroundCallback(IAppInForegroundCallback callback);
    void unregisterAppInForegroundCallback(IAppInForegroundCallback callback);

    // 获取手机车机连接状态
    boolean isConnected();
    // 启动app
    void startApp(int appId);
    // 主动获取app列表
    void getAppList();
    // 获取连接设备历史列表
    IDeviceHistoryBean getDeviceHistory();
    // 车机发起连接Carlink连接
    void connectPhone(String deviceAddress);
    // 车机发起断开CarLink连接
    void disconnectPhone();
    // 车机发起断开CarLink连接(需要callback)
    void disconnectPhoneWithCallback(IDisconnectPhoneCallback callback);
    // 车机发起删除历史连接列表所传项
    void deleteConnectPhoneFromHistory(String deviceAddress);
    // 车机反馈呼叫状态 - 接听呼叫
    void callStarted();
    // 车机反馈呼叫状态 - 呼叫结束
    void callEnded();
    // 车机发送CarLink键控手机事件
    void sendCarLinkKeyEvent(int keyEvent, int keyCode);
    // 车机获取已连接的手机型号
    IMobileDeviceBean getMobileDeviceInfo();
    
    // 主动获取当前媒体信息
    MusicInfoBean getMediaInfo();
}