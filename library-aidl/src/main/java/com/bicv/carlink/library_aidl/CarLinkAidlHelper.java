package com.bicv.carlink.library_aidl;

import static android.content.Context.BIND_AUTO_CREATE;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;

import com.bicv.carlink.library_aidl.annotation.Description;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Created by Vergil on 2025/1/9.
 */
public class CarLinkAidlHelper {

    private static final String TAG = "CarLinkAidlHelper";

    private ICarLinkService iCarLinkService;
    private final AtomicBoolean isBound = new AtomicBoolean(false);
    private final Object serviceInitLock = new Object();
    private static volatile CarLinkAidlHelper instance;
    private final Context context;
    private Runnable onServiceConnectedCallback;
    private Runnable onServiceDisconnectedCallback;
    private final HandlerThread handlerThread;
    private final Handler handler;

    private static int bindRetryDelayMs = 3000;
    private static final int BIND_TIMEOUT_MS = 10000;
    private boolean isUnbinding = false;

    private final IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() {

        @Override
        public void binderDied() {
            // 解绑当前监听，重新启动服务
            iCarLinkService.asBinder().unlinkToDeath(mDeathRecipient, 0);
            if (iCarLinkService != null) {
                handler.postDelayed(CarLinkAidlHelper.this::bindService, bindRetryDelayMs);
            }
        }
    };

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            synchronized (serviceInitLock) {
                iCarLinkService = ICarLinkService.Stub.asInterface(service);
                isBound.set(true);
                isUnbinding = false;
                Log.d(TAG, "onServiceConnected: bindService: isBound = true");
                serviceInitLock.notifyAll();
                try {
                    if (iCarLinkService != null) {
                        iCarLinkService.asBinder().linkToDeath(mDeathRecipient, 0);
                    }
                } catch (RemoteException e) {
                    Log.e(TAG, "onServiceConnected: ", e);
                }
            }
            if (onServiceConnectedCallback != null) {
                onServiceConnectedCallback.run();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            synchronized (serviceInitLock) {
                isBound.set(false);
                iCarLinkService = null;
            }
            if (onServiceDisconnectedCallback != null) {
                onServiceDisconnectedCallback.run();
            }
            if (bindRetryDelayMs < 0) {
                return;
            }
            if (!isUnbinding) {
                Log.d(TAG, "onServiceDisconnected: Attempting to reconnect...");
                handler.postDelayed(CarLinkAidlHelper.this::bindService, bindRetryDelayMs);
            } else {
                Log.d(TAG, "onServiceDisconnected: Skipping reconnect due to unbind.");
            }
        }

        @Override
        public void onBindingDied(ComponentName name) {
            synchronized (serviceInitLock) {
                isBound.set(false);
                iCarLinkService = null;
            }
            Log.d(TAG, "onBindingDied: Binding to service died. Attempting to reconnect...");

            if (bindRetryDelayMs >= 0) {
                handler.postDelayed(CarLinkAidlHelper.this::bindService, bindRetryDelayMs);
            } else {
                Log.d(TAG, "onBindingDied: Retry delay is negative, skipping reconnect.");
            }
        }
    };

    private CarLinkAidlHelper(Context context) {
        this.context = context.getApplicationContext();
        handlerThread = new HandlerThread("CarLinkAidlHelperThread");
        handlerThread.start();
        handler = new Handler(handlerThread.getLooper());
    }

    public static CarLinkAidlHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (CarLinkAidlHelper.class) {
                if (instance == null) {
                    instance = new CarLinkAidlHelper(context);
                }
            }
        }
        return instance;
    }

    public void setOnServiceConnectedCallback(Runnable callback) {
        this.onServiceConnectedCallback = callback;
    }

    public void setOnServiceDisconnectedCallback(Runnable callback) {
        this.onServiceDisconnectedCallback = callback;
    }

    public void bindService() {
        if (!isBound.get()) {
            Intent intent = new Intent();
            intent.setClassName("com.bicv.carlink", "com.bicv.carlink.service.AidlService");
            boolean success = context.bindService(intent, serviceConnection, BIND_AUTO_CREATE);
            Log.d(TAG, "bindService: binding..., packageName = " + context.getPackageName());
            if (bindRetryDelayMs < 0) return;
            if (!success) {
                Log.d(TAG, "bindService: Failed to bind to service, retrying...");
                handler.postDelayed(this::bindService, bindRetryDelayMs);
            }
        }
    }

    public void unbindService() {
        synchronized (serviceInitLock) {
            if (isBound.get()) {
                try {
                    isUnbinding = true;
                    context.unbindService(serviceConnection);
                    isBound.set(false);
                    iCarLinkService = null;
                    Log.d(TAG, "unbindService: isBound = false");
                    if (onServiceDisconnectedCallback != null) {
                        onServiceDisconnectedCallback.run();
                    }
                } catch (IllegalArgumentException e) {
                    Log.e(TAG, "unbindService: Service not registered", e);
                }
            }
        }
    }


    public void executeAsyncTask(Runnable task) {
        handler.post(task);
    }

//    private boolean waitForService() {
//        synchronized (serviceInitLock) {
//            if (iCarLinkService != null) {
//                return true;
//            }
//
//            long startTime = System.currentTimeMillis();
//            while (iCarLinkService == null) {
//                try {
//                    long elapsedTime = System.currentTimeMillis() - startTime;
//                    if (elapsedTime >= BIND_TIMEOUT_MS) {
//                        Log.e(TAG, "waitForService: Timeout while waiting for service");
//                        return false;
//                    }
//                    serviceInitLock.wait(BIND_TIMEOUT_MS - elapsedTime);
//                } catch (InterruptedException e) {
//                    Thread.currentThread().interrupt();
//                    Log.e(TAG, "waitForService: Interrupted while waiting for service", e);
//                    return false;
//                }
//            }
//            return true;
//        }
//    }

    public boolean isCarLinkServiceBound() {
        return isBound.get();
    }

    public void setReconnectInterval(int interval) {
        bindRetryDelayMs = interval;
    }

    @Description(
            "/**\n" +
                    " * 注册融合桌面列表回调：\n" +
                    " *\n" +
                    " * @param callback 接收列表信息的回调接口\n" +
                    " */"
    )
    public void registerAppListCallback(IAppListCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerAppListCallback callback: " + callback);
                    iCarLinkService.registerAppListCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerAppListCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册融合桌面列表回调：\n" +
                    " *\n" +
                    " * @param callback 接收列表信息的回调接口\n" +
                    " */"
    )
    public void unregisterAppListCallback(IAppListCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterAppListCallback callback: " + callback);
                    iCarLinkService.unregisterAppListCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterAppListCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 注册媒体信息回调：\n" +
                    " *\n" +
                    " * @param callback 接收媒体信息的回调接口\n" +
                    " */"
    )
    public void registerMediaInfoCallback(IMediaInfoCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerMediaInfoCallback callback: " + callback);
                    iCarLinkService.registerMediaInfoCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerMediaInfoCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册融合桌面媒体信息回调：\n" +
                    " *\n" +
                    " * @param callback 接收媒体信息的回调接口\n" +
                    " */"
    )
    public void unregisterMediaInfoCallback(IMediaInfoCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterMediaInfoCallback callback: " + callback);
                    iCarLinkService.unregisterMediaInfoCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterMediaInfoCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 注册连接状态回调：\n" +
                    " *\n" +
                    " * @param callback 接收连接后应用列表的回调接口\n" +
                    " */"
    )
    public void registerConnectStatusCallback(IConnectPhoneCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerConnectPhoneCallback callback: " + callback);
                    iCarLinkService.registerConnectStatusCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerConnectPhoneCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册连接状态回调：\n" +
                    " *\n" +
                    " * @param callback 解除接收连接后应用列表的回调接口注册\n" +
                    " */"
    )
    public void unregisterConnectStatusCallback(IConnectPhoneCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterPhoneConnectCallback callback: " + callback);
                    iCarLinkService.unregisterConnectStatusCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterPhoneConnectCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 注册设备历史列表回调：\n" +
                    " *\n" +
                    " * @param callback 接收设备历史列表的回调接口\n" +
                    " */"
    )
    public void registerDeviceHistoryCallback(IDeviceHistoryCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerDeviceHistoryCallback callback: " + callback);
                    iCarLinkService.registerDeviceHistoryCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerDeviceHistoryCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册设备历史列表回调：\n" +
                    " *\n" +
                    " * @param callback 解除接收设备历史列表接口注册\n" +
                    " */"
    )
    public void unregisterDeviceHistoryCallback(IDeviceHistoryCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterDeviceHistoryCallback callback: " + callback);
                    iCarLinkService.unregisterDeviceHistoryCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterDeviceHistoryCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 注册电话呼叫信息回调：\n" +
                    " *\n" +
                    " * @param callback 接收电话呼叫信息的回调接口\n" +
                    " */"
    )
    public void registerCallInfoCallback(ICallInfoCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerCallInfoCallback callback: " + callback);
                    iCarLinkService.registerCallInfoCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerCallInfoCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册电话呼叫信息回调：\n" +
                    " *\n" +
                    " * @param callback 解除接收电话呼叫信息接口注册\n" +
                    " */"
    )
    public void unregisterCallInfoCallback(ICallInfoCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterCallInfoCallback callback: " + callback);
                    iCarLinkService.unregisterCallInfoCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterCallInfoCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 注册导航信息回调：\n" +
                    " *\n" +
                    " * @param callback 接收导航信息的回调接口\n" +
                    " */"
    )
    public void registerNavInfoCallback(INavInfoCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerNavInfoCallback callback: " + callback);
                    iCarLinkService.registerNavInfoCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerNavInfoCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册导航信息回调：\n" +
                    " *\n" +
                    " * @param callback 解除接收导航信息接口注册\n" +
                    " */"
    )
    public void unregisterNavInfoCallback(INavInfoCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterNavInfoCallback callback: " + callback);
                    iCarLinkService.unregisterNavInfoCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterNavInfoCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 注册应用在前台回调：\n" +
                    " *\n" +
                    " * @param callback 接收应用在前台的回调接口\n" +
                    " */"
    )
    public void registerAppInForegroundCallback(IAppInForegroundCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "registerAppInForegroundCallback callback: " + callback);
                    iCarLinkService.registerAppInForegroundCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in registerAppInForegroundCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 解除注册应用前台判断回调：\n" +
                    " *\n" +
                    " * @param callback 解除接收应用前台判断接口注册\n" +
                    " */"
    )
    public void unregisterAppInForegroundCallback(IAppInForegroundCallback callback) {
        executeAsyncTask(() -> {
            if (isBound.get()) {
                try {
                    Log.d(TAG, "unregisterAppInForegroundCallback callback: " + callback);
                    iCarLinkService.unregisterAppInForegroundCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in unregisterAppInForegroundCallback", e);
                }
            } else {
                Log.d(TAG, "Service is not bound");
            }
        });
    }

    @Description(
            "/**\n" +
                    " * 获取是否已连接投屏：\n" +
                    " *\n" +
                    " * @param null\n" +
                    " */"
    )
    public Boolean isConnected() {
        if (isBound.get()) {
            try {
                boolean connected = iCarLinkService.isConnected();
                Log.d(TAG, "isConnected return: " + connected);
                return connected;
            } catch (Exception e) {
                Log.e(TAG, "Exception in isConnected", e);
                return false;
            }
        } else {
            Log.d(TAG, "Service is not bound");
            return false;
        }
    }

    @Description(
            "/**\n" +
                    " * 打开某APP：\n" +
                    " *\n" +
                    " * @param appId\n" +
                    " */"
    )
    public void startApp(int appId) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "startApp: " + appId);
                    iCarLinkService.startApp(appId);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in startApp", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 主动获取appList：\n" +
                    " *\n" +
                    " * @param appId\n" +
                    " */"
    )
    public void getAppList() {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "getAppList.");
                    iCarLinkService.getAppList();
                } catch (Exception e) {
                    Log.e(TAG, "Exception in getAppList", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 主动获取DeviceHistoryBean：\n" +
                    " *\n" +
                    " * @param null\n" +
                    " */"
    )
    public void getDeviceHistory(Consumer<IDeviceHistoryBean> callback) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                IDeviceHistoryBean result = null;
                try {
                    Log.d(TAG, "getDeviceHistory.");
                    result = iCarLinkService.getDeviceHistory();
                } catch (Exception e) {
                    Log.e(TAG, "Exception in getDeviceHistory", e);
                }

                IDeviceHistoryBean finalResult = result;
                new Handler(Looper.getMainLooper()).post(() -> callback.accept(finalResult));
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }


    @Description(
            "/**\n" +
                    " * 车机发起连接投屏：\n" +
                    " *\n" +
                    " * @param deviceAddress\n" +
                    " */"
    )
    public void connectPhone(String deviceAddress) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "connectPhone. deviceAddress: " + deviceAddress);
                    iCarLinkService.connectPhone(deviceAddress);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in connectPhone", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 车机断开连接投屏：\n" +
                    " *\n" +
                    " * @param deviceAddress\n" +
                    " */"
    )
    public void disconnectPhone() {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "disconnectPhone.");
                    iCarLinkService.disconnectPhone();
                } catch (Exception e) {
                    Log.e(TAG, "Exception in disconnectPhone", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 车机断开连接投屏：\n" +
                    " *\n" +
                    " * @param deviceAddress\n" +
                    " */"
    )
    public void disconnectPhone(IDisconnectPhoneCallback callback) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "disconnectPhone.");
                    iCarLinkService.disconnectPhoneWithCallback(callback);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in disconnectPhone", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 车机删除连接历史：\n" +
                    " *\n" +
                    " * @param deviceAddress\n" +
                    " */"
    )
    public void deleteConnectPhoneFromHistory(String deviceAddress) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "deleteConnectPhoneFromHistory. deviceAddress: " + deviceAddress);
                    iCarLinkService.deleteConnectPhoneFromHistory(deviceAddress);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in deleteConnectPhoneFromHistory", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 车机反馈呼叫状态 - 接听呼叫：\n" +
                    " *\n" +
                    " * @param null\n" +
                    " */"
    )
    public void callStarted() {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "callStarted.");
                    iCarLinkService.callStarted();
                } catch (Exception e) {
                    Log.e(TAG, "Exception in callStarted", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 车机反馈呼叫状态 - 呼叫结束：\n" +
                    " *\n" +
                    " * @param null\n" +
                    " */"
    )
    public void callEnded() {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "callEnded.");
                    iCarLinkService.callEnded();
                } catch (Exception e) {
                    Log.e(TAG, "Exception in callEnded", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    @Description(
            "/**\n" +
                    " * 车机发送CarLink键控手机事件：\n" +
                    " *\n" +
                    " * @param int keyEvent, int keyCode\n" +
                    " */"
    )
    public void sendCarLinkKeyEvent(int keyEvent, int keyCode) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                try {
                    Log.d(TAG, "sendCarLinkKeyEvent. keyEvent: " + keyEvent + ", keyCode: " + keyCode);
                    iCarLinkService.sendCarLinkKeyEvent(keyEvent, keyCode);
                } catch (Exception e) {
                    Log.e(TAG, "Exception in sendCarLinkKeyEvent", e);
                }
            });
        } else {
            Log.d(TAG, "Service is not bound");
        }
    }

    public IMobileDeviceBean getMobileDeviceInfo() {
        if (isBound.get()) {
            try {
                Log.d(TAG, "getMobileDeviceInfo.");
                return iCarLinkService.getMobileDeviceInfo();
            } catch (Exception e) {
                Log.e(TAG, "Exception in getMobileDeviceInfo", e);
                return new IMobileDeviceBean("", "", -1, "", "", new byte[0]);
            }
        } else {
            Log.d(TAG, "Service is not bound");
            return new IMobileDeviceBean("", "", -1, "", "", new byte[0]);
        }
    }

    @Description(
            "/**\n" +
                    " * 主动获取当前媒体信息（同步方式）：\n" +
                    " *\n" +
                    " * @return MusicInfoBean 当前媒体信息，如果没有媒体信息或服务未连接则返回null\n" +
                    " */"
    )
    public MusicInfoBean getMediaInfo() {
        if (isBound.get()) {
            try {
                Log.d(TAG, "getMediaInfo.");
                return iCarLinkService.getMediaInfo();
            } catch (Exception e) {
                Log.e(TAG, "Exception in getMediaInfo", e);
                return null;
            }
        } else {
            Log.d(TAG, "getMediaInfo: Service is not bound");
            return null;
        }
    }

    /**
     * 异步获取当前媒体信息
     * @param callback 回调接口，在主线程执行
     */
    @Description(
            "/**\n" +
                    " * 异步获取当前媒体信息：\n" +
                    " *\n" +
                    " * @param callback 回调接口，用于接收媒体信息结果\n" +
                    " */"
    )
    public void getMediaInfo(Consumer<MusicInfoBean> callback) {
        if (isBound.get()) {
            executeAsyncTask(() -> {
                MusicInfoBean result = null;
                try {
                    Log.d(TAG, "getMediaInfo async.");
                    result = iCarLinkService.getMediaInfo();
                } catch (Exception e) {
                    Log.e(TAG, "Exception in getMediaInfo async", e);
                }

                MusicInfoBean finalResult = result;
                new Handler(Looper.getMainLooper()).post(() -> callback.accept(finalResult));
            });
        } else {
            Log.d(TAG, "getMediaInfo async: Service is not bound");
            new Handler(Looper.getMainLooper()).post(() -> callback.accept(null));
        }
    }

    public void stopHandlerThread() {
        handlerThread.quitSafely();
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            stopHandlerThread();
        } finally {
            super.finalize();
        }
    }
}
