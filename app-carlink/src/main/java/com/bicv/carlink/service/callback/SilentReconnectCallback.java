package com.bicv.carlink.service.callback;


import com.bicv.carlink.UCarPackageInfo;

import java.util.List;

/**
 * 静默回连回调接口
 * 定义Service与外部组件的通信契约
 */
public interface SilentReconnectCallback {
    
    /**
     * 回连开始
     * @param deviceId 设备ID
     */
    void onReconnectStarted(String deviceId);
    
    /**
     * 回连进度更新
     * @param progress 进度值 (0-100)
     * @param message 进度描述
     */
    void onReconnectProgress(int progress, String message);
    
    /**
     * 回连成功
     * @param deviceId 设备ID
     * @param deviceName 设备名称
     */
    void onReconnectSuccess(String deviceId, String deviceName);
    
    /**
     * 回连失败
     * @param deviceId 设备ID
     * @param reason 失败原因
     * @param errorCode 错误码
     */
    void onReconnectFailed(String deviceId, String reason, int errorCode);
    
    /**
     * 回连超时
     * @param deviceId 设备ID
     */
    void onReconnectTimeout(String deviceId);
    
    /**
     * 应用列表更新
     * @param appList 应用信息列表
     */
    void onAppListUpdated(List<UCarPackageInfo> appList);
    
    /**
     * 连接状态变化
     * @param connected 是否已连接
     * @param deviceName 设备名称
     */
    void onConnectionStateChanged(boolean connected, String deviceName);
    
    /**
     * 蓝牙连接状态变化
     * @param connected 蓝牙是否已连接
     * @param deviceAddress 蓝牙设备地址
     */
    void onBluetoothStateChanged(boolean connected, String deviceAddress);
}
