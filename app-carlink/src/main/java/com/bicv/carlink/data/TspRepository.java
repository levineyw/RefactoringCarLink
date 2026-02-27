package com.bicv.carlink.data;

import androidx.annotation.Nullable;

import com.bicv.carlink.Constants;
import com.bicv.carlink.data.bean.CarLinkBean;
import com.bicv.carlink.data.source.LocalDataSource;
import com.bicv.carlink.data.source.local.LocalDataSourceImpl;
import com.bicv.carlink.util.KLog;
import com.ucar.vehiclesdk.UCarCommon;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Created by Vergil on 2025/1/9.
 */
public class TspRepository implements LocalDataSource {

    private static volatile TspRepository INSTANCE = null;
    private static final ReentrantLock lock = new ReentrantLock();

    public static TspRepository getInstance() {
        TspRepository instance = INSTANCE;
        if (instance != null) {
            return instance;
        }

        lock.lock();
        try {
            if (INSTANCE == null) {
                KLog.d("TspRepository: 创建新实例");
                INSTANCE = new TspRepository();
            }
            return INSTANCE;
        } finally {
            lock.unlock();
        }
    }

    private final Supplier<LocalDataSource> mLocalDataSource = () -> {
        KLog.d("TspRepository: 初始化LocalDataSource");
        return new LocalDataSourceImpl();
    };

    // 缓存条目类
    private static class CacheEntry {
        final Object value;
        final long timestamp;

        CacheEntry(Object value) {
            this.value = value;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > 30_000L;
        }
    }

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final Set<String> cacheKeys = Set.of(
            Constants.MMKV_KEY_IS_CONNECTED,
            Constants.MMKV_KEY_IS_APP_IN_FOREGROUND,
            Constants.MMKV_KEY_DEVICE_ID
    );

    private <T> T getCached(String key, Supplier<T> getter) {
        if (cacheKeys.contains(key)) {
            CacheEntry entry = cache.get(key);
            if (entry != null && !entry.isExpired()) {
                @SuppressWarnings("unchecked")
                T cachedValue = (T) entry.value;
                return cachedValue;
            } else {
                try {
                    T value = getter.get();
                    cache.put(key, new CacheEntry(value));
                    return value;
                } catch (Exception e) {
                    KLog.e("TspRepository: 获取缓存值失败，key: " + key, e);
                    // 如果有过期缓存，返回过期值作为降级方案
                    if (entry != null) {
                        KLog.w("TspRepository: 使用过期缓存值作为降级方案，key: " + key);
                        @SuppressWarnings("unchecked")
                        T cachedValue = (T) entry.value;
                        return cachedValue;
                    } else {
                        throw e;
                    }
                }
            }
        } else {
            try {
                return getter.get();
            } catch (Exception e) {
                KLog.e("TspRepository: 获取非缓存值失败，key: " + key, e);
                throw e;
            }
        }
    }

    private <T> void setCached(String key, T value, java.util.function.Consumer<T> setter) {
        try {
            if (cacheKeys.contains(key)) {
                cache.put(key, new CacheEntry(value));
            }
            setter.accept(value);
        } catch (Exception e) {
            KLog.e("TspRepository: 设置缓存值失败，key: " + key + ", value: " + value, e);
            // 即使设置失败，也要更新缓存，保证数据一致性
            if (cacheKeys.contains(key)) {
                cache.put(key, new CacheEntry(value));
            }
            throw e;
        }
    }

    // 清理过期缓存
    public void clearExpiredCache() {
        try {
            cache.entrySet().removeIf(entry -> entry.getValue().isExpired());

            // 重新计算过期数量（实际上上面的 removeIf 已经完成了清理）
            int expiredCount = 0;
            for (CacheEntry entry : cache.values()) {
                if (entry.isExpired()) {
                    expiredCount++;
                }
            }

            if (expiredCount > 0) {
                KLog.d("TspRepository: 清理了 " + expiredCount + " 个过期缓存项");
            }
        } catch (Exception e) {
            KLog.e("TspRepository: 清理过期缓存失败", e);
        }
    }

    // 强制刷新缓存
    public void refreshCache(String key) {
        try {
            cache.remove(key);
            KLog.d("TspRepository: 强制刷新缓存，key: " + key);
        } catch (Exception e) {
            KLog.e("TspRepository: 强制刷新缓存失败，key: " + key, e);
        }
    }

    @Override
    public boolean getIsConnected() {
        return getCached(Constants.MMKV_KEY_IS_CONNECTED, () ->
                mLocalDataSource.get().getIsConnected());
    }

    @Override
    public void updateIsConnected(boolean isConnected) {
        setCached(Constants.MMKV_KEY_IS_CONNECTED, isConnected, value ->
                mLocalDataSource.get().updateIsConnected(value));
    }

    @Nullable
    @Override
    public UCarCommon.CallInfo getLastCallInfo() {
        try {
            return mLocalDataSource.get().getLastCallInfo();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取LastCallInfo失败", e);
            return null;
        }
    }

    @Override
    public void updateLastCallInfo(UCarCommon.CallInfo callInfo) {
        try {
            mLocalDataSource.get().updateLastCallInfo(callInfo);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新LastCallInfo失败", e);
        }
    }

    @Override
    public int getVehicleGear() {
        try {
            return mLocalDataSource.get().getVehicleGear();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取VehicleGear失败", e);
            return -1;
        }
    }

    @Override
    public void updateVehicleGear(int vehicleGear) {
        try {
            mLocalDataSource.get().updateVehicleGear(vehicleGear);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新VehicleGear失败", e);
        }
    }

    @Override
    public boolean getVehicleGearIsP() {
        try {
            return mLocalDataSource.get().getVehicleGearIsP();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取VehicleGearIsP失败", e);
            return false;
        }
    }

    @Override
    public void updateVehicleGearIsP(boolean isGearInP) {
        try {
            mLocalDataSource.get().updateVehicleGearIsP(isGearInP);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新VehicleGearIsP失败", e);
        }
    }

    @Override
    public boolean getVehiclePowerIsON() {
        try {
            return mLocalDataSource.get().getVehiclePowerIsON();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取VehiclePowerIsON失败", e);
            return false;
        }
    }

    @Override
    public void updateVehiclePowerIsON(boolean isPowerON) {
        try {
            mLocalDataSource.get().updateVehiclePowerIsON(isPowerON);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新VehiclePowerIsON失败", e);
        }
    }

    @Override
    public boolean getAppIsInForeground() {
        return getCached(Constants.MMKV_KEY_IS_APP_IN_FOREGROUND, () ->
                mLocalDataSource.get().getAppIsInForeground());
    }

    @Override
    public void updateAppIsInForeground(boolean isInForeground) {
        setCached(Constants.MMKV_KEY_IS_APP_IN_FOREGROUND, isInForeground, value ->
                mLocalDataSource.get().updateAppIsInForeground(value));
    }

    @Override
    public String getDeviceId() {
        return getCached(Constants.MMKV_KEY_DEVICE_ID, () ->
                mLocalDataSource.get().getDeviceId());
    }

    @Override
    public void updateDeviceId(String mDeviceId) {
        setCached(Constants.MMKV_KEY_DEVICE_ID, mDeviceId, value ->
                mLocalDataSource.get().updateDeviceId(value));
    }

    @Override
    public int getLastConnectApp() {
        try {
            return mLocalDataSource.get().getLastConnectApp();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取LastConnectApp失败", e);
            return -99;
        }
    }

    @Override
    public void updateLastConnectApp(int lastConnectApp) {
        try {
            mLocalDataSource.get().updateLastConnectApp(lastConnectApp);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新LastConnectApp失败", e);
        }
    }

    @Override
    public boolean getNeedBackToTheLink() {
        try {
            return mLocalDataSource.get().getNeedBackToTheLink();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取NeedBackToTheLink失败", e);
            return false;
        }
    }

    @Override
    public boolean getForceNeedBackToTheLink() {
        try {
            return mLocalDataSource.get().getForceNeedBackToTheLink();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取ForceNeedBackToTheLink失败", e);
            return false;
        }
    }

    @Override
    public void updateNeedBackToTheLink(boolean needBackToTheLink, int fromWhere) {
        try {
            KLog.d("更新需要回连字段，需要回连吗：" + needBackToTheLink + ", from: " + fromWhere);
            mLocalDataSource.get().updateNeedBackToTheLink(needBackToTheLink, fromWhere);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新NeedBackToTheLink失败", e);
        }
    }

    @Override
    public void updateForceNeedBackToTheLink(boolean needBackToTheLink) {
        try {
            KLog.d("更新强制需要回连字段，需要回连吗：" + needBackToTheLink);
            mLocalDataSource.get().updateForceNeedBackToTheLink(needBackToTheLink);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新ForceNeedBackToTheLink失败", e);
        }
    }

    @Override
    public boolean getIsNavigating() {
        try {
            return mLocalDataSource.get().getIsNavigating();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取IsNavigating失败", e);
            return false;
        }
    }

    @Override
    public void updateIsNavigating(boolean isNavigating) {
        try {
            mLocalDataSource.get().updateIsNavigating(isNavigating);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新IsNavigating失败", e);
        }
    }

    @Override
    public boolean getFirstFullScreen() {
        /*try {
            return mLocalDataSource.get().getFirstFullScreen();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取FirstFullScreen失败", e);
            return true;
        }*/
        return false;
    }

    @Override
    public void updateFirstFullScreen(boolean firstFullScreen) {
        try {
            mLocalDataSource.get().updateFirstFullScreen(firstFullScreen);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新FirstFullScreen失败", e);
        }
    }

    @Override
    public boolean getDontRestrictionForever() {
        try {
            return mLocalDataSource.get().getDontRestrictionForever();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取DontRestrictionForever失败", e);
            return false;
        }
    }

    @Override
    public void updateDontRestrictionForever(boolean dontShow) {
        try {
            mLocalDataSource.get().updateDontRestrictionForever(dontShow);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新DontRestrictionForever失败", e);
        }
    }

    @Override
    public boolean getAlreadyBootCompleted() {
        try {
            return mLocalDataSource.get().getAlreadyBootCompleted();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取AlreadyBootCompleted失败", e);
            return false;
        }
    }

    @Override
    public void updateAlreadyBootCompleted(boolean alreadyBootCompleted) {
        try {
            mLocalDataSource.get().updateAlreadyBootCompleted(alreadyBootCompleted);
        } catch (Exception e) {
            KLog.e("TspRepository: 更新AlreadyBootCompleted失败", e);
        }
    }

    @Override
    public CarLinkBean.DeviceHistoryBean getDeviceHistoryFromDB() {
        try {
            return mLocalDataSource.get().getDeviceHistoryFromDB();
        } catch (Exception e) {
            KLog.e("TspRepository: 获取DeviceHistoryFromDB失败", e);
            return null;
        }
    }

    @Override
    public void deleteFullDeviceHistoryToDB() {
        try {
            mLocalDataSource.get().deleteFullDeviceHistoryToDB();
        } catch (Exception e) {
            KLog.e("TspRepository: 删除全部DeviceHistoryToDB失败", e);
        }
    }

    @Override
    public CarLinkBean.DeviceHistoryListBean getDeviceHistoryDataItemFromDB(String deviceAddress) {
        try {
            return mLocalDataSource.get().getDeviceHistoryDataItemFromDB(deviceAddress);
        } catch (Exception e) {
            KLog.e("TspRepository: 获取DeviceHistoryDataItemFromDB失败", e);
            return null;
        }
    }

    @Override
    public void insertOrUpdateDeviceHistoryDataItemToDB(CarLinkBean.DeviceHistoryListBean deviceHistoryListBean) {
        try {
            mLocalDataSource.get().insertOrUpdateDeviceHistoryDataItemToDB(deviceHistoryListBean);
        } catch (Exception e) {
            KLog.e("TspRepository: 插入或更新DeviceHistoryDataItemToDB失败", e);
        }
    }

    @Override
    public void deleteDeviceHistoryDataItemToDBByAddress(String deviceAddress) {
        try {
            mLocalDataSource.get().deleteDeviceHistoryDataItemToDBByAddress(deviceAddress);
        } catch (Exception e) {
            KLog.e("TspRepository: 删除DeviceHistoryDataItemToDB失败", e);
        }
    }
}
