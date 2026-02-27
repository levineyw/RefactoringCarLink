package com.bicv.carlink.data.source.local.db;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.bicv.carlink.data.source.local.db.dao.DeviceHistoryDataItemDao;
import com.bicv.carlink.data.source.local.db.entity.DeviceHistoryDataItemEntity;

/**
 * Created by Vergil on 2025/1/14.
 */
@Database(
        entities = {DeviceHistoryDataItemEntity.class},
        version = 2,
        exportSchema = false
)
public abstract class DeviceHistoryDatabase extends RoomDatabase {

    public abstract DeviceHistoryDataItemDao deviceHistoryDataItemDao();

    private static volatile DeviceHistoryDatabase INSTANCE;

    public static synchronized DeviceHistoryDatabase getDatabase(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            DeviceHistoryDatabase.class,
                            DeviceHistoryDatabase.class.getSimpleName() + ".db"
                    )
                    /*.addMigrations(DeviceHistoryDatabase_Migrations.build().get(0))*/
            .setJournalMode(JournalMode.TRUNCATE)
                    .build();
        }
        return INSTANCE;
    }
}
