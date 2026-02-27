package com.bicv.carlink.data.source.local;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bicv.carlink.Constants;
import com.bicv.carlink.MyApplication;
import com.bicv.carlink.data.bean.CarLinkBean;
import com.bicv.carlink.data.source.LocalDataSource;
import com.bicv.carlink.data.source.local.db.DeviceHistoryDatabase;
import com.bicv.carlink.data.source.local.db.dao.DeviceHistoryDataItemDao;
import com.bicv.carlink.data.source.local.db.entity.DeviceHistoryDataItemEntity;
import com.bicv.carlink.util.CommonUtils;
import com.bicv.carlink.util.KLog;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.tencent.mmkv.MMKV;

import java.io.File;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import kotlin.Unit;

/**
 * Created by Vergil on 2025/1/9.
 */
public class LocalDataSourceImpl implements LocalDataSource {

    private final java.util.concurrent.locks.ReentrantReadWriteLock mmkvLock = new java.util.concurrent.locks.ReentrantReadWriteLock();
    private volatile MMKV _mmkv = null;
    private final AtomicBoolean isInitialized = new AtomicBoolean(false);
    private final CompletableFuture<MMKV> initializationFuture = new CompletableFuture<>();

    // 初始化超时时间
    private static final long INIT_TIMEOUT_SECONDS = 10L;

    private static final int MAX_RETRY_COUNT = 3;
    private volatile int retryCount = 0;

    private final Supplier<DeviceHistoryDataItemDao> deviceHistoryDataItemDao = () ->
            DeviceHistoryDatabase.getDatabase(getAppContext()).deviceHistoryDataItemDao();

    private Application getAppContext() {
        return MyApplication.INSTANCE;
    }

    private MMKV getMmkv() {
        // 快路径：如果已初始化，直接返回
        if (isInitialized.get()) {
            mmkvLock.readLock().lock();
            try {
                return _mmkv;
            } finally {
                mmkvLock.readLock().unlock();
            }
        }

        // 慢路径：需要初始化
        mmkvLock.writeLock().lock();
        try {
            if (_mmkv == null) {
                try {
                    KLog.d("LocalDataSourceImpl: 开始初始化MMKV，尝试次数: " + (retryCount + 1));
                    MMKV instance = initializeMMKVWithTimeout();
                    _mmkv = instance;
                    isInitialized.set(true);
                    initializationFuture.complete(instance);
                    retryCount = 0; // 重置重试计数
                    KLog.d("LocalDataSourceImpl: MMKV初始化完成");
                    return instance;
                } catch (Exception e) {
                    KLog.e("LocalDataSourceImpl: MMKV初始化失败，尝试次数: " + (retryCount + 1), e);

                    if (retryCount < MAX_RETRY_COUNT) {
                        retryCount++;
                        // 递归重试，且避免无限递归
                        try {
                            Thread.sleep(100L * retryCount); // 递增延迟
                            return getMmkv();
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("MMKV初始化被中断", ie);
                        }
                    } else {
                        initializationFuture.completeExceptionally(e);
                        throw new RuntimeException("MMKV初始化失败，已达到最大重试次数", e);
                    }
                }
            } else {
                return _mmkv;
            }
        } finally {
            mmkvLock.writeLock().unlock();
        }
    }

    // 异步获取MMKV实例的方法（用于非阻塞场景）
    public CompletableFuture<MMKV> getMmkvAsync() {
        if (isInitialized.get()) {
            return CompletableFuture.completedFuture(_mmkv);
        }

        // 如果正在初始化，返回现有的Future
        if (!initializationFuture.isDone()) {
            return initializationFuture;
        }

        // 异步初始化
        CompletableFuture.runAsync(() -> {
            try {
                getMmkv();
            } catch (Exception e) {
                KLog.e("LocalDataSourceImpl: 异步MMKV初始化失败", e);
            }
        });

        return initializationFuture;
    }

    private MMKV initializeMMKVWithTimeout() throws TimeoutException, ExecutionException, InterruptedException {
        long startTime = System.currentTimeMillis();

        // 使用CompletableFuture实现超时控制
        CompletableFuture<MMKV> future = CompletableFuture.supplyAsync(() -> {
            // 针对频繁开关机场景的特殊处理
            File mmkvDir = new File(getAppContext().getFilesDir(), "mmkv");
            File mmkvFile = new File(mmkvDir, getAppContext().getPackageName() + ".mmkv");

            // 检查MMKV文件完整性
            if (mmkvFile.exists()) {
                long fileSize = mmkvFile.length();
                long lastModified = mmkvFile.lastModified();
                long currentTime = System.currentTimeMillis();

                KLog.d("LocalDataSourceImpl: MMKV文件检查 - 大小: " + fileSize + "bytes, 最后修改: " + (currentTime - lastModified) + "ms前");

                // 如果文件大小为0或者最近被修改（可能是异常断电导致的不完整写入）
                if (fileSize == 0L || (currentTime - lastModified < 5000 && fileSize < 100)) {
                    KLog.w("LocalDataSourceImpl: 检测到可能损坏的MMKV文件，尝试修复");
                    try {
                        // 备份损坏的文件
                        File backupFile = new File(mmkvDir, getAppContext().getPackageName() + ".mmkv.backup." + System.currentTimeMillis());
                        mmkvFile.renameTo(backupFile);

                        // 删除损坏的文件，让MMKV重新创建
                        mmkvFile.delete();
                        new File(mmkvDir, getAppContext().getPackageName() + ".mmkv.crc").delete();

                        KLog.d("LocalDataSourceImpl: 已删除损坏的MMKV文件，将重新创建");
                    } catch (Exception e) {
                        KLog.e("LocalDataSourceImpl: 清理损坏MMKV文件失败", e);
                    }
                }
            }

            // 确保目录存在
            if (!mmkvDir.exists()) {
                mmkvDir.mkdirs();
            }

            MMKV instance = MMKV.mmkvWithID(getAppContext().getPackageName(), MMKV.SINGLE_PROCESS_MODE);

            // 针对频繁开关机场景，跳过可能有问题的enableAutoKeyExpire
            try {
                // 设置更短的超时时间，避免在Native层长时间阻塞
                CompletableFuture<Void> enableFuture = CompletableFuture.runAsync(() -> {
                    instance.enableAutoKeyExpire(MMKV.ExpireNever);
                });
                enableFuture.get(2, TimeUnit.SECONDS); // 只等待2秒
                KLog.d("LocalDataSourceImpl: enableAutoKeyExpire成功");
            } catch (Exception e) {
                KLog.w("LocalDataSourceImpl: enableAutoKeyExpire失败或超时，跳过此步骤继续使用MMKV", e);
                // 不抛出异常，继续使用MMKV实例
            }

            return instance;
        });

        // 设置超时
        MMKV instance = future.get(INIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);

        long duration = System.currentTimeMillis() - startTime;
        KLog.d("LocalDataSourceImpl: MMKV初始化成功，耗时: " + duration + "ms");

        // 验证实例可用性
        try {
            // 使用简单的读写测试，避免复杂操作
            String testKey = "init_test_" + System.currentTimeMillis();
            instance.encode(testKey, "ok");
            String testValue = instance.decodeString(testKey, null);
            instance.remove(testKey);

            if ("ok".equals(testValue)) {
                KLog.d("LocalDataSourceImpl: MMKV实例验证成功");
            } else {
                throw new RuntimeException("MMKV读写验证失败");
            }
        } catch (Exception e) {
            KLog.e("LocalDataSourceImpl: MMKV实例验证失败", e);

            // 如果验证失败，尝试重新创建MMKV
            try {
                KLog.w("LocalDataSourceImpl: 尝试重新创建MMKV实例");
                File mmkvDir = new File(getAppContext().getFilesDir(), "mmkv");
                File mmkvFile = new File(mmkvDir, getAppContext().getPackageName() + ".mmkv");
                File crcFile = new File(mmkvDir, getAppContext().getPackageName() + ".mmkv.crc");

                mmkvFile.delete();
                crcFile.delete();

                MMKV newInstance = MMKV.mmkvWithID(getAppContext().getPackageName(), MMKV.SINGLE_PROCESS_MODE);
                KLog.d("LocalDataSourceImpl: MMKV实例重新创建成功");
                return newInstance;
            } catch (Exception recreateException) {
                KLog.e("LocalDataSourceImpl: MMKV实例重新创建失败", recreateException);
                throw new RuntimeException("MMKV实例不可用且无法重新创建", recreateException);
            }
        }

        return instance;
    }

    private <T> T safeExecute(java.util.function.Function<MMKV, T> operation, T defaultValue) {
        try {
            MMKV mmkv = getMmkv();
            return operation.apply(mmkv);
        } catch (Exception e) {
            KLog.e("LocalDataSourceImpl: MMKV操作失败，使用默认值: " + defaultValue, e);
            return defaultValue;
        }
    }

    // 添加安全的异步执行方法
    private <T> void safeExecuteAsync(java.util.function.Function<MMKV, T> operation, T defaultValue, java.util.function.Consumer<T> callback) {
        try {
            getMmkvAsync().thenAccept(mmkv -> {
                try {
                    T result = operation.apply(mmkv);
                    if (callback != null) {
                        callback.accept(result);
                    }
                } catch (Exception e) {
                    KLog.e("LocalDataSourceImpl: 异步MMKV操作失败，使用默认值: " + defaultValue, e);
                    if (callback != null) {
                        callback.accept(defaultValue);
                    }
                }
            }).exceptionally(throwable -> {
                KLog.e("LocalDataSourceImpl: 异步MMKV获取失败，使用默认值: " + defaultValue, throwable);
                if (callback != null) {
                    callback.accept(defaultValue);
                }
                return null;
            });
        } catch (Exception e) {
            KLog.e("LocalDataSourceImpl: 异步执行启动失败，使用默认值: " + defaultValue, e);
            if (callback != null) {
                callback.accept(defaultValue);
            }
        }
    }

    @Override
    public boolean getIsConnected() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_IS_CONNECTED, false), false);
    }

    @Override
    public void updateIsConnected(boolean isConnected) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_IS_CONNECTED, isConnected);
            return Unit.INSTANCE; // 返回Unit.INSTANCE模拟Kotlin的Unit
        }, Unit.INSTANCE);
    }

    @Nullable
    @Override
    public com.ucar.vehiclesdk.UCarCommon.CallInfo getLastCallInfo() {
        return safeExecute(mmkv -> {
            String jsonString = mmkv.decodeString(Constants.MMKV_KEY_LAST_CALL_INFO, null);
            if (jsonString != null) {
                try {
                    return new Gson().fromJson(jsonString, com.ucar.vehiclesdk.UCarCommon.CallInfo.class);
                } catch (JsonSyntaxException e) {
                    KLog.e("LocalDataSourceImpl: CallInfo反序列化失败", e);
                    return null;
                }
            } else {
                return null;
            }
        }, null);
    }

    @Override
    public void updateLastCallInfo(@NonNull com.ucar.vehiclesdk.UCarCommon.CallInfo callInfo) {
        safeExecute(mmkv -> {
            try {
                mmkv.encode(Constants.MMKV_KEY_LAST_CALL_INFO, new Gson().toJson(callInfo));
            } catch (Exception e) {
                KLog.e("LocalDataSourceImpl: CallInfo序列化失败", e);
            }
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public int getVehicleGear() {
        return safeExecute(mmkv -> mmkv.decodeInt(Constants.MMKV_KEY_VEHICLE_GEAR, -1), -1);
    }

    @Override
    public void updateVehicleGear(int vehicleGear) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_VEHICLE_GEAR, vehicleGear);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getVehicleGearIsP() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_VEHICLE_GEAR_IS_P, false), false);
    }

    @Override
    public void updateVehicleGearIsP(boolean isGearInP) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_VEHICLE_GEAR_IS_P, isGearInP);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getVehiclePowerIsON() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_VEHICLE_POWER_IS_ON, false), false);
    }

    @Override
    public void updateVehiclePowerIsON(boolean isPowerON) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_VEHICLE_POWER_IS_ON, isPowerON);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getAppIsInForeground() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_IS_APP_IN_FOREGROUND, false), false);
    }

    @Override
    public void updateAppIsInForeground(boolean isInForeground) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_IS_APP_IN_FOREGROUND, isInForeground);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public String getDeviceId() {
        return safeExecute(mmkv -> mmkv.decodeString(Constants.MMKV_KEY_DEVICE_ID, ""), "");
    }

    @Override
    public void updateDeviceId(@NonNull String mDeviceId) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_DEVICE_ID, mDeviceId);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public int getLastConnectApp() {
        return safeExecute(mmkv -> mmkv.decodeInt(Constants.MMKV_KEY_LAST_CONNECT_APP, -99), -99);
    }

    @Override
    public void updateLastConnectApp(int lastConnectApp) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_LAST_CONNECT_APP, lastConnectApp);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getNeedBackToTheLink() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_NEED_BACK_TO_THE_LINK, false), false);
    }

    @Override
    public boolean getForceNeedBackToTheLink() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_FORCE_NEED_BACK_TO_THE_LINK, false), false);
    }

    @Override
    public void updateNeedBackToTheLink(boolean needBackToTheLink, int fromWhere) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_NEED_BACK_TO_THE_LINK, needBackToTheLink);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public void updateForceNeedBackToTheLink(boolean needBackToTheLink) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_FORCE_NEED_BACK_TO_THE_LINK, needBackToTheLink);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getIsNavigating() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_IS_NAVIGATING, false), false);
    }

    @Override
    public void updateIsNavigating(boolean isNavigating) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_IS_NAVIGATING, isNavigating);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getFirstFullScreen() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_FIRST_FULL_SCREEN, true), true);
    }

    @Override
    public void updateFirstFullScreen(boolean firstFullScreen) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_FIRST_FULL_SCREEN, firstFullScreen);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getDontRestrictionForever() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_DONT_RESTRICTION_FOREVER, false), false);
    }

    @Override
    public void updateDontRestrictionForever(boolean dontShow) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_DONT_RESTRICTION_FOREVER, dontShow);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public boolean getAlreadyBootCompleted() {
        return safeExecute(mmkv -> mmkv.decodeBool(Constants.MMKV_KEY_ALREADY_BOOT_COMPLATED, false), false);
    }

    @Override
    public void updateAlreadyBootCompleted(boolean alreadyBootCompleted) {
        safeExecute(mmkv -> {
            mmkv.encode(Constants.MMKV_KEY_ALREADY_BOOT_COMPLATED, alreadyBootCompleted);
            return Unit.INSTANCE;
        }, Unit.INSTANCE);
    }

    @Override
    public CarLinkBean.DeviceHistoryBean getDeviceHistoryFromDB() {
        List<DeviceHistoryDataItemEntity> result = deviceHistoryDataItemDao.get().getDeviceHistoryDataItems();
        return CommonUtils.toBean(result);
    }

    @Override
    public void deleteFullDeviceHistoryToDB() {
        deviceHistoryDataItemDao.get().deleteAllDeviceHistoryDataItems();
    }

    @Override
    public CarLinkBean.DeviceHistoryListBean getDeviceHistoryDataItemFromDB(@NonNull String deviceAddress) {
        DeviceHistoryDataItemEntity entity = deviceHistoryDataItemDao.get().getDeviceHistoryDataItemByAddress(deviceAddress);
        if (entity != null) {
            return new CarLinkBean.DeviceHistoryListBean(
                    entity.getDeviceName(),
                    entity.getDeviceAddress(),
                    entity.getDeviceStatus(),
                    entity.getLastConnectTime(),
                    entity.getConnectMethod());
        }
        return null;
    }

    @Override
    public void insertOrUpdateDeviceHistoryDataItemToDB(@NonNull CarLinkBean.DeviceHistoryListBean deviceHistoryListBean) {
        deviceHistoryDataItemDao.get().insertDeviceHistoryDataItem(
                new DeviceHistoryDataItemEntity(
                        /* historyId */ getHistoryId(),
                        deviceHistoryListBean.getDeviceName(),
                        deviceHistoryListBean.getDeviceAddress(),
                        deviceHistoryListBean.getDeviceStatus(),
                        deviceHistoryListBean.getLastConnectTime(),
                        deviceHistoryListBean.getConnectMethod()
                )
        );
    }

    @Override
    public void deleteDeviceHistoryDataItemToDBByAddress(@NonNull String deviceAddress) {
        deviceHistoryDataItemDao.get().deleteDeviceHistoryDataItemByAddress(deviceAddress);
    }

    private long getHistoryId() {
        // 根据实际的Entity类结构获取ID
        return 0L; // 临时返回，需要根据实际情况实现
    }
}
