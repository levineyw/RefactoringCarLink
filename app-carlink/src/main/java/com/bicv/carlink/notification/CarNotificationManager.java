package com.bicv.carlink.notification;

import android.util.Log;

import com.ucar.vehiclesdk.common.UCarNotification;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 手机发送到车机的通知管理器
 */
public class CarNotificationManager {
    private static final String TAG = CarNotificationManager.class.getSimpleName();

    private final Map<Integer, UCarNotification> mNotificationMap = new HashMap<>();
    private final List<CarNotificationListener> mObservers = new ArrayList<>();

    private volatile static CarNotificationManager INSTANCE;

    private CarNotificationManager() {
    }

    /**
     * 获取NotificationWindowManger的单例
     *
     * @return 指向NotificationWindowManger实例的引用
     */
    public static CarNotificationManager getInstance() {
        if (INSTANCE == null) {
            synchronized (CarNotificationManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new CarNotificationManager();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * 添加一个通知并显示悬浮通知，如果该悬浮通知之前已经在显示则只改变通知内容
     *
     * @param notification 通知信息
     */
    public void add(UCarNotification notification) {
        synchronized (mNotificationMap) {
            mNotificationMap.put(notification.getId(), notification);
            Log.d(TAG, "add notification notification:" + notification);
            notifyAdded(notification);
        }
    }

    /**
     * 清空通知列表
     */
    public void clearNotificationList() {
        synchronized (mNotificationMap) {
            Log.d(TAG, "clearNotificationList");
            List<Integer> removeList = new ArrayList<>(mNotificationMap.keySet());
            mNotificationMap.clear();
            notifyRemoved(removeList);
        }
    }

    /**
     * 删除指定id通知
     *
     * @param notificationId 通知id
     */
    public void remove(int notificationId) {
        List<Integer> notificationIds = new ArrayList<>();
        notificationIds.add(notificationId);
        remove(notificationIds);
    }

    /**
     * 删除列表中所有通知
     *
     * @param notificationIds 通知id列表
     */
    public void remove(List<Integer> notificationIds) {
        synchronized (mNotificationMap) {
            Log.d(TAG, "remove notification notificationIds:" + notificationIds);
            for (Integer notificationId : notificationIds) {
                mNotificationMap.remove(notificationId);
            }
            notifyRemoved(notificationIds);
        }
    }

    private void notifyAdded(UCarNotification notification) {
        synchronized (mObservers) {
            for (CarNotificationListener observer : mObservers) {
                observer.onNotificationAdded(notification);
            }
        }
    }

    private void notifyRemoved(List<Integer> notificationIds) {
        synchronized (mObservers) {
            for (CarNotificationListener observer : mObservers) {
                observer.onNotificationRemoved(notificationIds);
            }
        }
    }

    public void registerCarNotificationObserver(CarNotificationListener observer) {
        synchronized (mObservers) {
            if (!mObservers.contains(observer)) {
                mObservers.add(observer);
            }
        }
    }

    public void unregisterCarNotificationObserver(CarNotificationListener observer) {
        synchronized (mObservers) {
            mObservers.remove(observer);
        }
    }

    public interface CarNotificationListener {
        /**
         * 新增通知
         * @param notification 通知数据
         */
        void onNotificationAdded(UCarNotification notification);

        /**
         * 列表中的通知被删除
         * @param notificationIds 被删除的通知ID列表
         */
        void onNotificationRemoved(List<Integer> notificationIds);
    }
}
