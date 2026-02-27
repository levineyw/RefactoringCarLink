package com.bicv.carlink.manager;

import androidx.annotation.Nullable;

import com.bicv.carlink.util.KLog;
import com.ucar.vehiclesdk.UCarAdapter;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 连接状态管理器，用于统一管理CarLink连接状态，避免多处同时发起连接导致冲突
 */
public class ConnectionManager {

    // 单例实例
    private static final ConnectionManager INSTANCE = new ConnectionManager();

    // 连接状态标志
    private final AtomicBoolean isConnecting = new AtomicBoolean(false);
    private final AtomicBoolean isAdvertiseRunning = new AtomicBoolean(false);

    // 私有构造函数
    private ConnectionManager() {}

    /**
     * 获取单例实例
     */
    public static ConnectionManager getInstance() {
        return INSTANCE;
    }

    /**
     * 开始连接广播
     * @param deviceId 设备ID，如果为null或空则启动普通广播
     * @param forceRestart 是否强制重启，忽略当前运行状态
     * @return true表示成功启动，false表示已在进行中
     */
    public boolean startAdvertise(@Nullable String deviceId, boolean forceRestart) {
        KLog.d("ConnectionManager: startAdvertise调用 - deviceId: " + deviceId +
                ", forceRestart: " + forceRestart + ", isAdvertiseRunning: " +
                isAdvertiseRunning.get() + ", isConnecting: " + isConnecting.get());

        if (isAdvertiseRunning.get() && !forceRestart) {
            KLog.d("ConnectionManager: 广播已在运行中，跳过重复启动");
            return false;
        }

        // 如果是强制重启，先停止当前广播
        if (forceRestart && isAdvertiseRunning.get()) {
            KLog.d("ConnectionManager: 强制重启，先停止当前广播");
            stopAdvertise();
        }

        if (isConnecting.compareAndSet(false, true)) {
            try {
                KLog.d("ConnectionManager: 开始启动连接广播" + (forceRestart ? " (强制重启)" : ""));
                if (deviceId != null && !deviceId.isEmpty()) {
                    KLog.d("ConnectionManager: 定向广播启动 deviceID: " + deviceId);
                    UCarAdapter.getInstance().startAdvertise(deviceId);
                } else {
                    KLog.d("ConnectionManager: 普通广播启动");
                    UCarAdapter.getInstance().startAdvertise();
                }
                UCarAdapter.getInstance().enableUsbDeviceDetection(true);
                isAdvertiseRunning.set(true);
                KLog.d("ConnectionManager: 广播启动成功");
                return true;
            } catch (Exception e) {
                KLog.e("ConnectionManager: 启动广播失败", e);
                isConnecting.set(false);
                return false;
            }
        } else {
            KLog.d("ConnectionManager: 连接正在进行中，跳过重复连接");
            return false;
        }
    }

    /**
     * 开始连接广播 - 重载方法，使用默认参数
     * @param deviceId 设备ID，如果为null或空则启动普通广播
     */
    public boolean startAdvertise(@Nullable String deviceId) {
        return startAdvertise(deviceId, false);
    }

    /**
     * 开始连接广播 - 重载方法，使用默认参数
     */
    public boolean startAdvertise() {
        return startAdvertise(null, false);
    }

    /**
     * 停止连接广播
     */
    public void stopAdvertise() {
        KLog.d("ConnectionManager: stopAdvertise调用 - isAdvertiseRunning: " +
                isAdvertiseRunning.get() + ", isConnecting: " + isConnecting.get());
        if (isAdvertiseRunning.compareAndSet(true, false)) {
            try {
                KLog.d("ConnectionManager: 停止连接广播");
                UCarAdapter.getInstance().stopAdvertise();
                UCarAdapter.getInstance().enableUsbDeviceDetection(false);
                KLog.d("ConnectionManager: 广播停止成功");
            } catch (Exception e) {
                KLog.e("ConnectionManager: 停止广播失败", e);
            }
        } else {
            KLog.d("ConnectionManager: 广播未在运行，无需停止");
        }
        isConnecting.set(false);
    }

    /**
     * 重置连接状态，通常在连接成功或失败后调用
     */
    public void resetConnectionState() {
        KLog.d("ConnectionManager: resetConnectionState调用 - 当前状态 isAdvertiseRunning: " +
                isAdvertiseRunning.get() + ", isConnecting: " + isConnecting.get());
        isConnecting.set(false);
        isAdvertiseRunning.set(false);
        KLog.d("ConnectionManager: 连接状态已重置");
    }

    /**
     * 检查是否正在连接中
     */
    public boolean isConnecting() {
        return isConnecting.get();
    }

    /**
     * 检查广播是否正在运行
     */
    public boolean isAdvertiseRunning() {
        return isAdvertiseRunning.get();
    }
}
