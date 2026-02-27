package com.bicv.carlink.sensor;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.Nullable;

import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.UCarConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * 车辆传感器数据管理
 */
public class CarSensorManager {
    private static final String TAG = CarSensorManager.class.getSimpleName();

    private final List<CarSensorListener> mObservers = new ArrayList<>();

    private volatile static CarSensorManager INSTANCE;
    private final Context mContext;
    private UCarCommon.GearState mGearState;
    private UCarCommon.GearState mLastGearState;

    private CarSensorManager(Context context) {
        mContext = context.getApplicationContext();
    }

    public static void init(Context context) {
        if (INSTANCE == null) {
            synchronized (CarSensorManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new CarSensorManager(context);
                }
            }
        }
    }

    public static CarSensorManager getInstance() {
        if (INSTANCE == null) {
            throw new IllegalStateException("instance is null.");
        }
        return INSTANCE;
    }

    /**
     * 设置档位
     * @param gearState 档位状态
     * @param currentSpeed 当前车速
     */
    public void setGearState(UCarCommon.GearState gearState, float currentSpeed) {
        if (gearState == mGearState) {
            return;
        }
        mLastGearState = mGearState;
        mGearState = gearState;
        Log.d(TAG, "setGearState gearState: " + gearState + ", mLastGearState: " + mLastGearState);
        if (mLastGearState.getValue() != mGearState.getValue()) {
            SharedPreferences sp = mContext.getSharedPreferences(UCarConstants.SP_NAME_CAR_INFO, Context.MODE_PRIVATE);
            sp.edit().putInt(UCarConstants.KEY_CAR_INFO_GEAR_STATE, mGearState.getValue()).apply();
        }
        UCarAdapter.getInstance().sendGearStateInfo(new UCarCommon.GearStateInfo(gearState, currentSpeed, System.currentTimeMillis()));
        notifyGear(mGearState, mLastGearState);
    }

    public UCarCommon.GearState getGearState() {
        if (mGearState == null) {
            mGearState = UCarCommon.GearState.fromInt(
                    mContext.getSharedPreferences(UCarConstants.SP_NAME_CAR_INFO, Context.MODE_PRIVATE)
                            .getInt(UCarConstants.KEY_CAR_INFO_GEAR_STATE, UCarCommon.GearState.GEAR_PARK.getValue())
            );
        }
        return mGearState;
    }

    public boolean isGearP() {
        return getGearState() == UCarCommon.GearState.GEAR_PARK;
    }

    private void notifyGear(UCarCommon.GearState gearState, UCarCommon.GearState lastGearState) {
        synchronized (mObservers) {
            for (CarSensorListener observer : mObservers) {
                observer.onGearState(gearState, lastGearState);
            }
        }
    }

    public void registerCarSensorObserver(CarSensorListener observer) {
        synchronized (mObservers) {
            if (!mObservers.contains(observer)) {
                mObservers.add(observer);
            }
        }
    }

    public void unregisterCarSensorObserver(CarSensorListener observer) {
        synchronized (mObservers) {
            mObservers.remove(observer);
        }
    }

    public interface CarSensorListener {
        /**
         * 档位变化
         *
         * @param gearState 变化后的挡位
         */
        void onGearState(UCarCommon.GearState gearState, @Nullable UCarCommon.GearState lastGearState);

    }
}
