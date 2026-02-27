package com.bicv.carlink;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

public class AidlServiceBackup extends Service {
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
    // 用于保存上一次发送的 fakeInfo，避免重复发送
    /*private MusicInfoBean lastSentFakeMediaInfo = null;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    // 连接状态管理
    private volatile boolean isDisconnecting = false;
    private volatile boolean isConnecting = false;

    // 缓存当前媒体信息，用于主动获取
    private volatile UCarCommon.MusicInfo currentMediaInfo = null;

    private final List<IAppListCallback> appListCallbacks = new ArrayList<>();
    private final List<IMediaInfoCallback> mediaInfoCallbacks = new ArrayList<>();
    private final List<IConnectPhoneCallback> connectStatusCallbacks = new ArrayList<>();
    private final List<IDeviceHistoryCallback> deviceHistoryCallbacks = new ArrayList<>();
    private final List<ICallInfoCallback> callInfoCallbacks = new ArrayList<>();
    private final List<INavInfoCallback> navInfoCallbacks = new ArrayList<>();
    private final List<IAppInForegroundCallback> appInForegroundCallbacks = new ArrayList<>();
    private final List<IDisconnectPhoneCallback> disconnectPhoneCallbacks = new ArrayList<>();

    private final ICarLinkService.Stub binder = new ICarLinkService.Stub() {

        @Override
        public void registerAppListCallback(IAppListCallback callback) {
            if (callback != null && !appListCallbacks.contains(callback)) {
                KLog.d("registerAppListCallback");
                appListCallbacks.add(callback);
            }
        }

        @Override
        public void unregisterAppListCallback(IAppListCallback callback) {
            if (callback != null) {
                KLog.d("unregisterAppListCallback");
                appListCallbacks.remove(callback);
            }
        }

        @Override
        public void registerMediaInfoCallback(IMediaInfoCallback callback) {
            if (callback != null && !mediaInfoCallbacks.contains(callback)) {
                KLog.d("registerMediaInfoCallback");
                mediaInfoCallbacks.add(callback);
            }
        }

        @Override
        public void unregisterMediaInfoCallback(IMediaInfoCallback callback) {
            if (callback != null) {
                KLog.d("unregisterMediaInfoCallback");
                mediaInfoCallbacks.remove(callback);
            }
        }

        @Override
        public void registerConnectStatusCallback(IConnectPhoneCallback callback) {
            if (callback != null && !connectStatusCallbacks.contains(callback)) {
                KLog.d("registerConnectStatusCallback");
                connectStatusCallbacks.add(callback);
            }
        }

        @Override
        public void unregisterConnectStatusCallback(IConnectPhoneCallback callback) {
            if (callback != null) {
                KLog.d("unregisterConnectStatusCallback");
                connectStatusCallbacks.remove(callback);
            }
        }

        @Override
        public void registerDeviceHistoryCallback(IDeviceHistoryCallback callback) {
            if (callback != null && !deviceHistoryCallbacks.contains(callback)) {
                KLog.d("registerDeviceHistoryCallback");
                deviceHistoryCallbacks.add(callback);
            }
        }

        @Override
        public void unregisterDeviceHistoryCallback(IDeviceHistoryCallback callback) {
            if (callback != null) {
                KLog.d("unregisterDeviceHistoryCallback");
                deviceHistoryCallbacks.remove(callback);
            }
        }

        @Override
        public void registerCallInfoCallback(ICallInfoCallback callback) {
            if (callback != null && !callInfoCallbacks.contains(callback)) {
                KLog.d("registerCallInfoCallback");
                callInfoCallbacks.add(callback);
                // 这里给到的信息中connectedTime是旧的不准确的，目前蓝牙电话模块说他从收到信息的时间点来不要求和实际通话时间匹配。
                // 如果后面要改需求，这里应对再结合新的时间。
                UCarCommon.CallInfo lastCallInfo = TspRepositoryKt.getRepository().getLastCallInfo();
                if (lastCallInfo != null) {
                    notifyCallInfoChanged(lastCallInfo);
                }
            }
        }

        @Override
        public void unregisterCallInfoCallback(ICallInfoCallback callback) {
            if (callback != null) {
                KLog.d("unregisterCallInfoCallback");
                callInfoCallbacks.remove(callback);
            }
        }

        @Override
        public void registerNavInfoCallback(INavInfoCallback callback) {
            if (callback != null && !navInfoCallbacks.contains(callback)) {
                KLog.d("registerNavInfoCallback");
                navInfoCallbacks.add(callback);
            }
        }

        @Override
        public void unregisterNavInfoCallback(INavInfoCallback callback) {
            if (callback != null) {
                KLog.d("unregisterNavInfoCallback");
                navInfoCallbacks.remove(callback);
            }
        }

        @Override
        public void registerAppInForegroundCallback(IAppInForegroundCallback callback) {
            if (callback != null && !appInForegroundCallbacks.contains(callback)) {
                KLog.d("registerAppInForegroundCallback");
                appInForegroundCallbacks.add(callback);
            }
        }

        @Override
        public void unregisterAppInForegroundCallback(IAppInForegroundCallback callback) {
            if (callback != null) {
                KLog.d("unregisterAppInForegroundCallback");
                appInForegroundCallbacks.remove(callback);
            }
        }

        @Override
        public boolean isConnected() {
            boolean isConnected = TspRepositoryKt.getRepository().getIsConnected();
            KLog.d("isConnected: " + isConnected);
            return isConnected;
        }

        @Override
        public void startApp(int appId) {
            KLog.d("startApp: " + appId);

            String deviceId = TspRepositoryKt.getRepository().getDeviceId();
            List<UCarPackageInfo> appList = UCarAdapter.getInstance().getAppList(deviceId);
            KLog.d("应用列表获取成功，数量: " + appList.size());

            UCarCommon.AppCategory appCategory = null;
            for (UCarPackageInfo app : appList) {
                if (app.appId == appId) {
                    appCategory = app.category;
                    break;
                }
            }
            KLog.d("找到要打开的应用类别: " + appCategory);

            if (AppUtils.getLimitDrivingWatchVideoSwitchStatus()) {
                KLog.d("已开启行车限制开关");
                if (appCategory != null) {
                    KLog.d("应用类别不为空，检查是否为媒体，并且车辆档位状态不为P档");
                    if ((appCategory == UCarCommon.AppCategory.MEDIA) &&
                            !TspRepositoryKt.getRepository().getVehicleGearIsP() &&
                            TspRepositoryKt.getRepository().getVehicleGear() != 0 &&
                            TspRepositoryKt.getRepository().getVehicleGear() != -1) {

                        if (TspRepositoryKt.getRepository().getDontRestrictionForever()) {
                            KLog.d("已勾选不再提醒，不显示行车限制弹窗");
                            LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));
                        } else {
                            KLog.d("当前应用是音乐，未勾选不再提醒，退出应用并弹窗");
                            LiveEventBus.get(CarLinkRestrictionEvent.class).post(new CarLinkRestrictionEvent(Constant.EVENT_KEY_TRAFFIC_RESTRICTION, appId, true));
                        }
                    } else if ((appCategory == UCarCommon.AppCategory.VIDEO ||
                            appCategory == UCarCommon.AppCategory.NEWS ||
                            appCategory == UCarCommon.AppCategory.MEETING) &&
                            !TspRepositoryKt.getRepository().getVehicleGearIsP() &&
                            TspRepositoryKt.getRepository().getVehicleGear() != 0 &&
                            TspRepositoryKt.getRepository().getVehicleGear() != -1) {
                        KLog.d("当前应用是视频或新闻或会议，退出应用并弹窗");
                        LiveEventBus.get(CarLinkRestrictionEvent.class).post(new CarLinkRestrictionEvent(Constant.EVENT_KEY_TRAFFIC_RESTRICTION, appId, false));
                    } else {
                        KLog.d("当前应用不是游戏或视频或音乐，或车辆齿轮状态为P档，未执行弹窗操作，直接进应用\n具体原因：分类：" + appCategory + "、是否是P档：" +
                                TspRepositoryKt.getRepository().getVehicleGearIsP() + "、什么档：" + TspRepositoryKt.getRepository().getVehicleGear());
                        LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));
                    }
                } else {
                    KLog.d("无法获取应用类别");
                    LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));
                }
            } else {
                KLog.d("没开行车限制开关，不用管应用分类和档位");
                LiveEventBus.get(CarLinkStartAppEvent.class).post(new CarLinkStartAppEvent(Constant.EVENT_KEY_START_APP, appId));
            }
        }

        @Override
        public void getAppList() {
            KLog.d("getAppList");
            LiveEventBus.get(CarLinkGetAppListEvent.class).post(new CarLinkGetAppListEvent(Constant.EVENT_KEY_GET_APP_LIST));
        }

        @Override
        public IDeviceHistoryBean getDeviceHistory() {
            try {
                CarLinkBean.DeviceHistoryBean deviceHistoryBean = TspRepositoryKt.getRepository().getDeviceHistoryFromDB();
                if (deviceHistoryBean != null) {
                    KLog.d("getDeviceHistory - 成功获取数据, timeStamp: " + deviceHistoryBean.getTimeStamp() + ", dataSize: " + deviceHistoryBean.getData().size());
                    return toIDeviceHistoryBean(deviceHistoryBean);
                } else {
                    KLog.w("getDeviceHistory - 数据库中无数据，返回默认空对象");
                    return toIDeviceHistoryBean(new CarLinkBean.DeviceHistoryBean(-1, new ArrayList<>()));
                }
            } catch (Exception e) {
                KLog.e("getDeviceHistory - 获取设备历史数据异常", e);
                return toIDeviceHistoryBean(new CarLinkBean.DeviceHistoryBean(-1, new ArrayList<>()));
            }
        }

        @Override
        public void connectPhone(String deviceAddress) {
            KLog.d("connectPhone: " + deviceAddress);

            executor.submit(() -> {
                // 等待断开连接完成
                if (isDisconnecting) {
                    KLog.d("connectPhone: 正在断开连接中，等待断开完成...");
                    int waitCount = 0;
                    while (isDisconnecting && waitCount < 50) { // 最多等待5秒
                        try {
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                        waitCount++;
                    }

                    if (isDisconnecting) {
                        KLog.w("connectPhone: 等待断开连接超时，取消连接操作");
                        return;
                    }
                    KLog.d("connectPhone: 断开连接完成，继续连接流程");
                }

                // 检查是否正在连接
                if (isConnecting) {
                    KLog.w("connectPhone: 正在连接中，请勿重复操作");
                    return;
                }

                // 如果当前已连接且设备相同，无需重复连接
                if (TspRepositoryKt.getRepository().getIsConnected() &&
                        TspRepositoryKt.getRepository().getDeviceId().equals(deviceAddress)) {
                    KLog.d("connectPhone: 设备已连接，无需重复连接");
                    return;
                }

                isConnecting = true;

                UCarAdapter.getInstance().stopAdvertise();
                Intent intent = new Intent(AidlService.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.putExtra("device_id", deviceAddress);
                AidlService.this.startActivity(intent);

                // 连接操作启动后重置状态（实际连接状态通过连接回调来管理）
                executor.submit(() -> {
                    try {
                        Thread.sleep(1000); // 给连接流程一些时间
                        isConnecting = false;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            });
        }

        @Override
        public void disconnectPhone() {
            KLog.d("disconnectPhone");

            // 检查是否正在连接
            if (isConnecting) {
                KLog.w("disconnectPhone: 正在连接中，请先等待连接完成");
                return;
            }

            // 如果当前未连接，无需断开
            if (!TspRepositoryKt.getRepository().getIsConnected()) {
                KLog.d("disconnectPhone: 设备未连接，无需断开");
                return;
            }

            isDisconnecting = true;

            // 通过LiveEventBus发送断开连接事件，确保静默服务也能收到
            LiveEventBus.get(CarLinkNormalEventEvent.class).post(new CarLinkNormalEventEvent(Constant.EVENT_KEY_DISCONNECT));

            UCarAdapter.getInstance().disconnect();
        }

        @Override
        public void disconnectPhoneWithCallback(IDisconnectPhoneCallback callback) {
            if (callback != null) {
                KLog.d("registerDisconnectPhoneCallback");
                disconnectPhoneCallbacks.add(callback);
            }

            // 检查是否正在连接
            if (isConnecting) {
                KLog.w("disconnectPhoneWithCallback: 正在连接中，请先等待连接完成");
                return;
            }

            // 如果当前未连接，无需断开
            if (!TspRepositoryKt.getRepository().getIsConnected()) {
                KLog.d("disconnectPhoneWithCallback: 设备未连接，无需断开");
                if (callback != null) {
                    try {
                        callback.onSuccess();
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
                return;
            }

            KLog.d("start disconnectPhoneWithCallback");
            isDisconnecting = true;

            // 通过LiveEventBus发送断开连接事件，确保静默服务也能收到
            LiveEventBus.get(CarLinkNormalEventEvent.class).post(new CarLinkNormalEventEvent(Constant.EVENT_KEY_DISCONNECT));

            UCarAdapter.getInstance().disconnect();
        }

        @Override
        public void deleteConnectPhoneFromHistory(String deviceAddress) {
            KLog.d("deleteConnectPhoneFromHistory: " + deviceAddress);
            executor.submit(() -> {
                if (deviceAddress != null) {
                    int result = TspRepositoryKt.getRepository().deleteDeviceHistoryDataItemToDBByAddress(deviceAddress);
                    UCarAdapter.deletePhoneById(KtxKt.getAppContext(), deviceAddress);
                    KLog.d("删除了：" + result + " 条");
                    notifyDeviceHistoryChanged();
                }
            });
        }

        @Override
        public void callStarted() {
            UCarAdapter.getInstance().notifyPickUpCall();
        }

        @Override
        public void callEnded() {
            UCarAdapter.getInstance().notifyHungUpCall();
        }

        @Override
        public void sendCarLinkKeyEvent(int keyEvent, int keyCode) {
            KLog.d("sendCarLinkKeyEvent: keyEvent: " + keyEvent + ", keyCode: " + keyCode);
            LiveEventBus.get(CarLinkMockKeyEventEvent.class).post(new CarLinkMockKeyEventEvent(Constant.EVENT_KEY_MOCK_KEY_EVENT, keyEvent, keyCode));
        }

        @Override
        public IMobileDeviceBean getMobileDeviceInfo() {
            if (TspRepositoryKt.getRepository().getIsConnected()) {
                String mDeviceId = TspRepositoryKt.getRepository().getDeviceId();
                if (mDeviceId != null && !mDeviceId.isEmpty() && !mDeviceId.isBlank()) {
                    UCarCommon.MobileDevice mobileDevice = UCarAdapter.getInstance().getMobileDevice(mDeviceId);
                    IMobileDeviceBean result = toIMobileDeviceBean(mobileDevice);
                    KLog.d("getMobileDeviceInfo: " + result);
                    return result;
                }
            }
            return new IMobileDeviceBean("", "", -1, "", "", new byte[0]);
        }

        @Override
        public MusicInfoBean getMediaInfo() {
            boolean isConnected = TspRepositoryKt.getRepository().getIsConnected();
            KLog.d("getMediaInfo: isConnected=" + isConnected);

            if (!isConnected) {
                KLog.d("getMediaInfo: 设备未连接，返回null");
                return null;
            }

            UCarCommon.MusicInfo cachedInfo = currentMediaInfo;
            if (cachedInfo == null) {
                KLog.d("getMediaInfo: 没有缓存的媒体信息");
                return null;
            }

            MusicInfoBean result;
            if (!isCurrentAudioFocusCarlink()) {
                KLog.d("getMediaInfo: 音源焦点不在carlink，返回假数据");
                // 返回假数据（停止状态）
                result = new MusicInfoBean(
                        cachedInfo.artistName, cachedInfo.albumName, cachedInfo.coverArt, "", 0, cachedInfo.title,
                        cachedInfo.authorName, cachedInfo.writerName, cachedInfo.composerName, 0,
                        cachedInfo.isFavorite, false // isPlaying设为false
                );
                result.cover = cachedInfo.cover;
                result.isDestroyed = cachedInfo.isDestroyed;
                result.appId = cachedInfo.appId;
            } else {
                KLog.d("getMediaInfo: 音源焦点在carlink，返回真实数据");
                result = toMusicInfoBean(cachedInfo);
            }

            KLog.d("getMediaInfo: 返回媒体信息 - " + result);
            return result;
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        KLog.i("AidlService onBind");
        return binder;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        LiveEventBus.get(CarLinkAppListUpdatedEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent() + ", msg: " + event.getMsg());
            if (Constant.EVENT_KEY_APP_LIST_UPDATED.equals(event.getContent())) {
                notifyAppListChanged(event.getMsg());
            }
        });

        LiveEventBus.get(CarLinkMediaInfoUpdatedEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent() + ", msg: " + event.getMsg());
            if (Constant.EVENT_KEY_MEDIA_INFO_UPDATED.equals(event.getContent())) {
                notifyMediaInfoChanged(event.getMsg());
            }
        });

        LiveEventBus.get(CarLinkConnectStatusEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent() + ", isConnect:" + event.isConnect() + ", msg: " + event.getList());
            if (Constant.EVENT_KEY_CONNECT_STATUS_CHANGED.equals(event.getContent())) {
                // 根据连接状态重置状态标志
                if (!event.isConnect()) {
                    KLog.d("断开连接，重置断开状态标志和清理媒体信息缓存");
                    isDisconnecting = false;
                    isConnecting = false;
                    // 断开连接时清理媒体信息缓存
                    currentMediaInfo = null;
                    lastSentFakeMediaInfo = null;
                }
                notifyConnectStatusChanged(event.isConnect(), event.getList());
            }
        });

        LiveEventBus.get(CarLinkConnectHistoryEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent());
            if (Constant.EVENT_KEY_DEVICE_HISTORY_UPDATED.equals(event.getContent())) {
                notifyDeviceHistoryChanged();
            }
        });

        LiveEventBus.get(CarLinkCallInfoEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent() + ", callInfo: " + event.getCallInfo());
            if (Constant.EVENT_KEY_CALL_INFO_RECEIVED.equals(event.getContent())) {
                notifyCallInfoChanged(event.getCallInfo());
            }
        });

        LiveEventBus.get(CarLinkNavInfoEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent() + ", navInfo: " + event.getNavInfo());
            if (Constant.EVENT_KEY_NAV_INFO_RECEIVED.equals(event.getContent())) {
                notifyNavInfoChanged(event.getNavInfo());
            }
        });

        LiveEventBus.get(CarLinkAppInForegroundEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent() + ", isInForeground: " + event.isInForeground());
            if (Constant.EVENT_KEY_APP_IN_FOREGROUND.equals(event.getContent())) {
                TspRepositoryKt.getRepository().updateAppIsInForeground(event.isInForeground());
                notifyAppIsInForeground(event.isInForeground());
            }
        });

        LiveEventBus.get(CarLinkNormalEventEvent.class).observeForever(event -> {
            KLog.d("event: " + event.getContent());
            if (Constant.EVENT_KEY_DISCONNECT_DEVICE.equals(event.getContent())) {
                notifyDisconnectDevice();
            }
        });
    }

    // 扩展函数转换为普通静态方法
    private List<UCarPackageInfoBean> toUCarPackageInfoBeanList(List<UCarPackageInfo> list) {
        if (list == null) {
            return new ArrayList<>();
        }
        List<UCarPackageInfoBean> result = new ArrayList<>();
        for (UCarPackageInfo info : list) {
            if (info != null) {
                result.add(new UCarPackageInfoBean(
                        info.id, info.icon, info.appCategory, info.packageName, info.name, info.iconSize
                ));
            }
        }
        return result;
    }

    private ICallInfoBean toICallInfoBean(UCarCommon.CallInfo callInfo) {
        if (callInfo == null) {
            return null;
        }
        return new ICallInfoBean(
                toLibraryAidlCallState(callInfo.callState),
                callInfo.number != null ? callInfo.number : "",
                callInfo.name != null ? callInfo.name : "",
                callInfo.isIPCall,
                callInfo.connectedTime,
                callInfo.isNeedShowFloatingWindow,
                callInfo.inCallAppId
        );
    }

    private CallState toLibraryAidlCallState(UCarCommon.CallState state) {
        if (state == null) {
            return CallState.UNKNOWN;
        }
        switch (state) {
            case IDLE:
                return CallState.IDLE;
            case RINGING:
                return CallState.RINGING;
            case DIALING:
                return CallState.DIALING;
            case CONNECTED:
                return CallState.CONNECTED;
            default:
                return CallState.UNKNOWN;
        }
    }

    private INavInfoBean toINavInfoBean(UCarCommon.NavigationInfo navInfo) {
        if (navInfo == null) {
            return null;
        }
        return new INavInfoBean(
                navInfo.isNavigating,
                navInfo.directionIcon,
                navInfo.distance,
                navInfo.distanceUnit,
                navInfo.operation,
                navInfo.where,
                navInfo.title1,
                navInfo.title2,
                navInfo.appId
        );
    }

    private MusicInfoBean toMusicInfoBean(UCarCommon.MusicInfo musicInfo) {
        if (musicInfo == null) {
            return null;
        }
        MusicInfoBean result = new MusicInfoBean(
                musicInfo.artistName != null ? musicInfo.artistName : "",
                musicInfo.albumName != null ? musicInfo.albumName : "",
                musicInfo.coverArt != null ? musicInfo.coverArt : "",
                musicInfo.lyrics != null ? musicInfo.lyrics : "",
                musicInfo.totalTimesMs,
                musicInfo.title != null ? musicInfo.title : "",
                musicInfo.authorName != null ? musicInfo.authorName : "",
                musicInfo.writerName != null ? musicInfo.writerName : "",
                musicInfo.composerName != null ? musicInfo.composerName : "",
                musicInfo.playingCurrentTimeMs,
                musicInfo.isFavorite,
                musicInfo.isPlaying
        );
        result.cover = musicInfo.cover;
        result.isDestroyed = musicInfo.isDestroyed;
        result.appId = musicInfo.appId;
        return result;
    }

    private IDeviceHistoryBean toIDeviceHistoryBean(CarLinkBean.DeviceHistoryBean deviceHistoryBean) {
        List<IDeviceHistoryListBean> list = new ArrayList<>();
        if (deviceHistoryBean.getData() != null) {
            for (CarLinkBean.DeviceHistoryListBean item : deviceHistoryBean.getData()) {
                list.add(toIDeviceHistoryListBean(item));
            }
        }
        return new IDeviceHistoryBean(deviceHistoryBean.getTimeStamp(), list);
    }

    private IDeviceHistoryListBean toIDeviceHistoryListBean(CarLinkBean.DeviceHistoryListBean deviceHistoryListBean) {
        return new IDeviceHistoryListBean(
                deviceHistoryListBean.getDeviceName(),
                deviceHistoryListBean.getDeviceAddress(),
                deviceHistoryListBean.getDeviceStatus(),
                deviceHistoryListBean.getLastConnectTime(),
                deviceHistoryListBean.getConnectMethod()
        );
    }

    private IMobileDeviceBean toIMobileDeviceBean(UCarCommon.MobileDevice mobileDevice) {
        if (mobileDevice == null) {
            return new IMobileDeviceBean("", "", -1, "", "", new byte[0]);
        }
        return new IMobileDeviceBean(
                mobileDevice.id,
                mobileDevice.model,
                mobileDevice.connectType,
                mobileDevice.productName,
                mobileDevice.productIconName,
                mobileDevice.productIcon
        );
    }

    private void notifyAppListChanged(List<UCarPackageInfo> list) {
        for (IAppListCallback callback : new ArrayList<>(appListCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyAppListChanged: " + (list != null ? list.size() : 0));
                    callback.onAppListReceived(toUCarPackageInfoBeanList(list));
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void notifyMediaInfoChanged(UCarCommon.MusicInfo musicInfo) {
        // 缓存最新的媒体信息
        currentMediaInfo = musicInfo;

        for (IMediaInfoCallback callback : new ArrayList<>(mediaInfoCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyMediaInfoChanged: " + musicInfo);
                    callback.onMediaInfoReceived(toMusicInfoBean(musicInfo));
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void notifyCallInfoChanged(UCarCommon.CallInfo callInfo) {
        for (ICallInfoCallback callback : new ArrayList<>(callInfoCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyCallInfoChanged: " + callInfo);
                    callback.onCallInfoReceived(toICallInfoBean(callInfo));
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void notifyNavInfoChanged(UCarCommon.NavigationInfo navInfo) {
        for (INavInfoCallback callback : new ArrayList<>(navInfoCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyNavInfoChanged: " + navInfo);
                    callback.onNacInfoReceived(toINavInfoBean(navInfo));
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void notifyConnectStatusChanged(boolean isConnected, List<UCarPackageInfo> list) {
        for (IConnectPhoneCallback callback : new ArrayList<>(connectStatusCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyConnectStatusChanged: " + isConnected + ", appList: " + (list != null ? list.toString() : "null"));
                    if (isConnected) {
                        callback.onConnected(toUCarPackageInfoBeanList(list));
                    } else {
                        callback.onDisconnected();
                    }
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void notifyDeviceHistoryChanged() {
        for (IDeviceHistoryCallback callback : new ArrayList<>(deviceHistoryCallbacks)) {
            executor.submit(() -> {
                try {
                    CarLinkBean.DeviceHistoryBean deviceHistoryBean = TspRepositoryKt.getRepository().getDeviceHistoryFromDB();
                    IDeviceHistoryBean result;
                    if (deviceHistoryBean != null) {
                        KLog.d("notifyDeviceHistoryChanged - 成功获取数据, timeStamp: " + deviceHistoryBean.getTimeStamp() + ", dataSize: " + deviceHistoryBean.getData().size());
                        result = toIDeviceHistoryBean(deviceHistoryBean);
                    } else {
                        KLog.w("notifyDeviceHistoryChanged - 数据库中无数据，通知空对象");
                        result = toIDeviceHistoryBean(new CarLinkBean.DeviceHistoryBean(-1, new ArrayList<>()));
                    }
                    callback.onDeviceHistoryRefreshed(result);
                } catch (RemoteException e) {
                    KLog.e("notifyDeviceHistoryChanged - RemoteException", e);
                } catch (Exception e) {
                    KLog.e("notifyDeviceHistoryChanged - 其他异常", e);
                }
            });
        }
    }

    private void notifyAppIsInForeground(boolean isInForeground) {
        for (IAppInForegroundCallback callback : new ArrayList<>(appInForegroundCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyAppIsInForeground: " + isInForeground);
                    callback.isAppInForeground(isInForeground);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void notifyDisconnectDevice() {
        for (IDisconnectPhoneCallback callback : new ArrayList<>(disconnectPhoneCallbacks)) {
            executor.submit(() -> {
                try {
                    KLog.d("notifyDisconnectDevice.");
                    callback.onSuccess();
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    *//**
     * 检查当前音频焦点是否在 Carlink
     *//*
    private boolean isCurrentAudioFocusCarlink() {
        // 对于同步调用，使用简单的重试机制
        return isCurrentAudioFocusCarlinkWithRetry(2, 50);
    }

    *//**
     * 检查当前音频焦点是否在 Carlink，支持重试机制
     * @param maxRetries 最大重试次数
     * @param delayMs 重试间隔（毫秒）
     *//*
    private boolean isCurrentAudioFocusCarlinkWithRetry(int maxRetries, long delayMs) {
        for (int attempt = 0; attempt < maxRetries; attempt++) {
            // TODO: 实现音频焦点检查逻辑
            // 由于 Android.car 包依赖问题，这里简化实现
            if (attempt < maxRetries - 1) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        KLog.e("AidlService onDestroyed.");
        executor.shutdown();
    }*/
}
