package com.bicv.carlink.data.source.local.db.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.bicv.carlink.data.source.local.db.entity.DeviceHistoryDataItemEntity;

import java.util.List;

/**
 * Created by Vergil on 2025/1/14.
 */
@Dao
public interface DeviceHistoryDataItemDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertDeviceHistoryDataItem(DeviceHistoryDataItemEntity dataItem);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertDeviceHistoryDataItems(List<DeviceHistoryDataItemEntity> dataItems);

    @Query("SELECT * FROM device_history_data_item")
    List<DeviceHistoryDataItemEntity> getDeviceHistoryDataItems();

    @Query("SELECT * FROM device_history_data_item WHERE historyId = :historyId Order BY lastConnectTime DESC")
    List<DeviceHistoryDataItemEntity> getDeviceHistoryDataItemsByHistoryId(long historyId);

    @Query("SELECT * FROM device_history_data_item WHERE deviceAddress = :deviceAddress")
    DeviceHistoryDataItemEntity getDeviceHistoryDataItemByAddress(String deviceAddress);

    @Query("DELETE FROM device_history_data_item WHERE deviceAddress = :deviceAddress")
    int deleteDeviceHistoryDataItemByAddress(String deviceAddress);

    @Query("DELETE FROM device_history_data_item")
    void deleteAllDeviceHistoryDataItems();
}
