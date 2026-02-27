package com.bicv.carlink.service;

import static com.bicv.carlink.Constants.EVENT_KEY_DISCONNECT_DEVICE;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;

import androidx.annotation.Nullable;

import com.bicv.carlink.Constants;
import com.bicv.carlink.MainActivity;
import com.bicv.carlink.UCarPackageInfo;
import com.bicv.carlink.data.TspRepository;
import com.bicv.carlink.event.Events;
import com.bicv.carlink.event.Events.CarLinkConnectStatusEvent;
import com.bicv.carlink.service.callback.SilentReconnectCallback;
import com.bicv.carlink.service.manager.ConnectionStateManager;
import com.bicv.carlink.service.manager.MainActivityStateManager;
import com.bicv.carlink.util.KLog;
import com.bicv.carlink.util.app.AppUtils;
import com.jeremyliao.liveeventbus.LiveEventBus;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;

import java.util.List;

/**
 * CarLink静默回连服务
 * 负责在后台执行静默回连逻辑，避免UI闪烁问题
 */
public class SilentReconnectService extends Service implements SilentReconnectCallback {

    private static final String TAG = "SilentReconnectService";

    private boolean mIsServiceRunning = false;
    private boolean mIsReconnecting = false;

    private static final long RECONNECT_TIMEOUT = 30000;
    private Handler mTimeoutHandler;
    private Runnable mTimeoutRunnable;

    private String mDeviceId;
    private String mReconnectReason;

    private ConnectionStateManager mConnectionManager;

    private MainActivityStateManager mMainActivityStateManager;

    private String mCurrentDeviceId;

    public class SilentReconnectBinder extends Binder {
        public SilentReconnectService getService() {
            return SilentReconnectService.this;
        }
    }

    private final IBinder mBinder = new SilentReconnectBinder();

    @Override
    public void onCreate() {
        super.onCreate();
        KLog.i("SilentReconnectService onCreate");

        mIsServiceRunning = true;
        mTimeoutHandler = new Handler(Looper.getMainLooper());

        mConnectionManager = ConnectionStateManager.getInstance();
        mConnectionManager.initialize(this, this);

        mMainActivityStateManager = MainActivityStateManager.getInstance();
        mMainActivityStateManager.initialize(this);

        initLiveEventBusObservers();

        KLog.i("静默回连服务已创建");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        KLog.i("SilentReconnectService onStartCommand, flags=" + flags + ", startId=" + startId);

        if (intent != null) {
            mDeviceId = intent.getStringExtra("device_id");
            mReconnectReason = intent.getStringExtra("reconnect_reason");

            KLog.i("收到静默回连请求 - deviceId: " + mDeviceId + ", reason: " + mReconnectReason);

            startSilentReconnect();
        }

        return START_NOT_STICKY;
    }

    /**
     * 初始化LiveEventBus事件监听
     * 处理外部应用通过AIDL调用时发送的事件
     */
    private void initLiveEventBusObservers() {
        KLog.i("初始化LiveEventBus事件监听");

        // 监听启动应用事件
        LiveEventBus.get(Events.CarLinkStartAppEvent.class).observeForever(this::handleStartAppEvent);

        // 监听获取应用列表事件
        LiveEventBus.get(Events.CarLinkGetAppListEvent.class).observeForever(this::handleGetAppListEvent);

        // 监听模拟按键事件
        LiveEventBus.get(Events.CarLinkMockKeyEventEvent.class).observeForever(this::handleMockKeyEvent);

        // 监听断开连接事件
        LiveEventBus.get(Events.CarLinkNormalEventEvent.class).observeForever(this::handleNormalEvent);

        // 监听连接状态变化事件（用于检测SDK层面的连接断开）
        LiveEventBus.get(CarLinkConnectStatusEvent.class).observeForever(this::handleConnectStatusEvent);

        KLog.i("LiveEventBus事件监听初始化完成");
    }

    /**
     * 处理启动应用事件
     */
    private void handleStartAppEvent(Events.CarLinkStartAppEvent event) {
        if (!Constants.EVENT_KEY_START_APP.equals(event.getContent())) {
            return;
        }

        int appId = event.getAppId();
        KLog.d("静默服务收到启动应用事件 - appId: " + appId);

        // 检查连接状态，如果不一致则尝试同步
        if (!ensureConnectionStateSync()) {
            KLog.w("设备未连接，无法启动应用");
            return;
        }

        // 获取当前连接的设备ID
        String deviceId = getCurrentDeviceId();
        if (deviceId == null || deviceId.isEmpty()) {
            KLog.w("设备ID为空，无法启动应用");
            return;
        }

        if (appId == 0) {
            KLog.d("启动应用ID为0，跳转到launcher");
            // 这里可以发送事件通知其他组件跳转到launcher
            return;
        }

        // 启动应用
        KLog.i("尝试启动应用 - deviceId: " + deviceId + ", appId: " + appId);
        boolean success = UCarAdapter.getInstance().startApp(deviceId, appId, true);
        if (success) {
            KLog.d("静默服务成功启动应用 - appId: " + appId);

            // 启动应用成功后拉起MainActivity
            launchMainActivity(appId);
        } else {
            KLog.e("静默服务启动应用失败 - appId: " + appId);
        }
    }

    /**
     * 处理获取应用列表事件
     */
    private void handleGetAppListEvent(Events.CarLinkGetAppListEvent event) {
        if (!Constants.EVENT_KEY_GET_APP_LIST.equals(event.getContent())) {
            return;
        }

        KLog.d("静默服务收到获取应用列表事件");

        // 检查是否已连接
        if (!mConnectionManager.isCastSucceed()) {
            KLog.w("设备未连接，无法获取应用列表");
            return;
        }

        // 触发应用列表刷新（通过ConnectionStateManager处理）
        String deviceId = getCurrentDeviceId();
        if (deviceId != null && !deviceId.isEmpty()) {
            // 这个逻辑已经在UCarAdapterManager中的refreshAppListAndNotify方法中处理
            KLog.d("应用列表将通过UCarAdapterManager自动更新");
        }
    }

    /**
     * 处理模拟按键事件
     */
    private void handleMockKeyEvent(Events.CarLinkMockKeyEventEvent event) {
        if (!Constants.EVENT_KEY_MOCK_KEY_EVENT.equals(event.getContent())) {
            return;
        }

        KLog.d("静默服务收到模拟按键事件 - keyEvent: " + event.getKeyEvent() + ", keyCode: " + event.getKeyCode());

        // 检查连接状态，如果不一致则尝试同步
        if (!ensureConnectionStateSync()) {
            KLog.w("设备未连接，无法发送按键事件");
            return;
        }

        // 发送按键事件
        UCarAdapter.getInstance().sendKeyEvent(
                UCarCommon.KeyEventActionType.fromInt(event.getKeyEvent()),
                UCarCommon.KeyCodeType.fromInt(event.getKeyCode()),
                0
        );

        KLog.d("已发送模拟按键事件");
    }

    /**
     * 处理普通事件（如断开连接）
     */
    private void handleNormalEvent(Events.CarLinkNormalEventEvent event) {
        if ("CLOSE_SILENT_SERVICE".equals(event.getContent())) {
            KLog.i("收到MainActivity关闭静默服务的通知");
            // 立即停止服务，将控制权交给MainActivity
            stopSilentReconnect();
        } else if (Constants.EVENT_KEY_DISCONNECT.equals(event.getContent())) {
            KLog.d("静默服务收到断开连接事件");

            // 更新ConnectionStateManager状态
            if (mConnectionManager != null) {
                mConnectionManager.updateConnectionState(false, null);
            }

            // 更新Repository状态
            TspRepository.getInstance().updateIsConnected(false);
            TspRepository.getInstance().updateDeviceId("");

            // 更新系统设置中的连接状态
            Settings.Global.putInt(this.getContentResolver(), Constants.CARLINK_CONNECT_STATUS, 0);

            // 重置应用状态
            AppUtils.updateLastStartedAppId(-99);
            AppUtils.updateLastStartedMediaAppId(-99);
            TspRepository.getInstance().updateLastConnectApp(-99);

            // 清除HFP设备MAC地址
            AppUtils.clearHfpDeviceMac();

            // 发送连接状态变化事件
            LiveEventBus.get(CarLinkConnectStatusEvent.class).post(new CarLinkConnectStatusEvent(Constants.EVENT_KEY_CONNECT_STATUS_CHANGED, false, null));
            LiveEventBus.get(Events.CarLinkNormalEventEvent.class).post(new Events.CarLinkNormalEventEvent(EVENT_KEY_DISCONNECT_DEVICE));

            KLog.i("断开连接处理完成");
            
            // 连接断开后，延迟停止服务以确保事件处理完成
            mTimeoutHandler.postDelayed(() -> {
                KLog.i("连接已断开，停止静默回连服务");
                stopSilentReconnect();
            }, 1000); // 延迟1秒确保事件处理完成
        }
    }

    /**
     * 处理连接状态变化事件
     */
    private void handleConnectStatusEvent(CarLinkConnectStatusEvent event) {
        KLog.d("静默服务收到连接状态变化事件 - isConnected: ");

    }

    /**
     * 确保连接状态同步
     *
     * @return 是否已连接
     */
    private boolean ensureConnectionStateSync() {
        return TspRepository.getInstance().getIsConnected();
    }

    /**
     * 拉起MainActivity
     */
    private void launchMainActivity(int appId) {
        try {
            KLog.i("启动MainActivity - 从静默服务启动，需要显示SurfaceFragment并关闭静默服务");

            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            // 关键：告诉MainActivity这是从静默服务启动的，需要显示SurfaceFragment
            intent.putExtra("from_silent_service", true);
            intent.putExtra("show_surface_fragment", true);
            intent.putExtra("skip_move_to_back", true); // 跳过自动推栈到后台的逻辑
            intent.putExtra("skip_guide_fragment", true); // 跳过GuideFragment显示
            intent.putExtra("close_silent_service", true); // 通知MainActivity关闭静默服务
            intent.putExtra("silent_start_appId", appId);

            startActivity(intent);

            KLog.i("MainActivity启动成功 - 已设置显示SurfaceFragment标志，准备关闭静默服务");
            
            // 延迟关闭静默服务，确保MainActivity完全启动
            mTimeoutHandler.postDelayed(() -> {
                KLog.i("MainActivity已启动，关闭静默回连服务，控制权交给MainActivity");
                stopSilentReconnect();
            }, 1500); // 延迟1.5秒确保MainActivity完全启动
            
        } catch (Exception e) {
            KLog.e("启动MainActivity失败", e);
        }
    }

    /**
     * 获取当前连接的设备ID
     */
    private String getCurrentDeviceId() {
        // 优先从Repository获取，因为这是最权威的数据源
        String repositoryDeviceId = TspRepository.getInstance().getDeviceId();
        if (repositoryDeviceId != null && !repositoryDeviceId.isEmpty()) {
            return repositoryDeviceId;
        }

        // 备用方案：从ConnectionStateManager获取
        if (mConnectionManager != null) {
            String deviceId = mConnectionManager.getDeviceId();
            if (deviceId != null && !deviceId.isEmpty()) {
                return deviceId;
            }
        }

        // 最后备用方案：使用本地缓存的设备ID
        return mCurrentDeviceId;
    }

    /**
     * 清理LiveEventBus事件监听
     */
    private void cleanupLiveEventBusObservers() {
        KLog.i("清理LiveEventBus事件监听");

        try {
            LiveEventBus.get(Events.CarLinkStartAppEvent.class).removeObserver(this::handleStartAppEvent);
            LiveEventBus.get(Events.CarLinkGetAppListEvent.class).removeObserver(this::handleGetAppListEvent);
            LiveEventBus.get(Events.CarLinkMockKeyEventEvent.class).removeObserver(this::handleMockKeyEvent);
            LiveEventBus.get(Events.CarLinkNormalEventEvent.class).removeObserver(this::handleNormalEvent);
            LiveEventBus.get(CarLinkConnectStatusEvent.class).removeObserver(this::handleConnectStatusEvent);

            KLog.i("LiveEventBus事件监听清理完成");
        } catch (Exception e) {
            KLog.e("清理LiveEventBus事件监听失败", e);
        }
    }

    @Override
    public void onDestroy() {
        KLog.i("SilentReconnectService onDestroy");

        mIsServiceRunning = false;
        mIsReconnecting = false;

        // 清理LiveEventBus事件监听
        cleanupLiveEventBusObservers();

        // 清理超时Handler
        if (mTimeoutHandler != null && mTimeoutRunnable != null) {
            mTimeoutHandler.removeCallbacks(mTimeoutRunnable);
            mTimeoutRunnable = null;
        }

        // 销毁连接状态管理器
        if (mConnectionManager != null) {
            mConnectionManager.destroy();
        }

        // 销毁MainActivity状态管理器
        if (mMainActivityStateManager != null) {
            mMainActivityStateManager.destroy();
        }

        KLog.i("静默回连服务已销毁");
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        KLog.i("SilentReconnectService onBind");
        return mBinder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        KLog.i("SilentReconnectService onUnbind");
        return super.onUnbind(intent);
    }

    /**
     * 开始静默回连
     */
    private void startSilentReconnect() {
        if (mIsReconnecting) {
            KLog.w("静默回连已在进行中，忽略重复请求");
            return;
        }

        if (mDeviceId == null || mDeviceId.isEmpty()) {
            KLog.e("设备ID为空，无法开始静默回连");
            stopSelf();
            return;
        }

        mIsReconnecting = true;
        KLog.i("开始静默回连 - deviceId: " + mDeviceId);

        // 设置超时机制
        setupReconnectTimeout();

        // 使用ConnectionStateManager开始回连
        boolean success = mConnectionManager.startSilentReconnect(mDeviceId);
        if (!success) {
            KLog.e("启动静默回连失败");
            stopSilentReconnect();
        }
    }

    /**
     * 停止静默回连
     */
    private void stopSilentReconnect() {
        KLog.i("停止静默回连");

        mIsReconnecting = false;

        // 清理超时机制
        if (mTimeoutHandler != null && mTimeoutRunnable != null) {
            mTimeoutHandler.removeCallbacks(mTimeoutRunnable);
            mTimeoutRunnable = null;
        }

        // 停止连接管理器
        if (mConnectionManager != null) {
            mConnectionManager.stopSilentReconnect();
        }

        stopSelf();
    }

    /**
     * 设置回连超时机制
     */
    private void setupReconnectTimeout() {
        if (mTimeoutRunnable != null) {
            mTimeoutHandler.removeCallbacks(mTimeoutRunnable);
        }

        mTimeoutRunnable = () -> {
            KLog.w("静默回连超时");
            onReconnectTimeout(mDeviceId);
        };

        mTimeoutHandler.postDelayed(mTimeoutRunnable, RECONNECT_TIMEOUT);
        KLog.d("设置静默回连超时: " + RECONNECT_TIMEOUT + "ms");
    }

    // ========== SilentReconnectCallback 实现 ==========

    @Override
    public void onReconnectStarted(String deviceId) {
        KLog.i("回连开始 - deviceId: " + deviceId);
        // 可以在这里发送通知或更新状态
    }

    @Override
    public void onReconnectProgress(int progress, String message) {
        KLog.d("回连进度 - progress: " + progress + ", message: " + message);
        // 可以在这里更新进度通知
    }

    @Override
    public void onReconnectSuccess(String deviceId, String deviceName) {
        KLog.i("静默回连成功 - deviceId: " + deviceId + ", deviceName: " + deviceName);

        mIsReconnecting = false;
        
        // 更新当前连接的设备ID
        mCurrentDeviceId = deviceId;

        // 清理回连超时机制（因为已经成功）
        if (mTimeoutRunnable != null) {
            mTimeoutHandler.removeCallbacks(mTimeoutRunnable);
            mTimeoutRunnable = null;
        }

        // 回连成功后不停止服务，保持运行以处理后续的回调
        // 服务将继续运行，直到连接断开或手动停止
        KLog.i("静默回连完成，服务继续运行以处理后续回调和LiveEventBus事件");
    }

    @Override
    public void onReconnectFailed(String deviceId, String reason, int errorCode) {
        KLog.e("静默回连失败 - deviceId: " + deviceId + ", reason: " + reason + ", errorCode: " + errorCode);
        stopSilentReconnect();
    }

    @Override
    public void onReconnectTimeout(String deviceId) {
        KLog.w("静默回连超时 - deviceId: " + deviceId);
        stopSilentReconnect();
    }

    @Override
    public void onAppListUpdated(List<UCarPackageInfo> appList) {
        KLog.d("应用列表更新 - 应用数量: " + (appList != null ? appList.size() : 0));
        // 可以在这里处理应用列表更新
    }

    @Override
    public void onConnectionStateChanged(boolean connected, String deviceName) {
        KLog.i("连接状态变化 - connected: " + connected + ", deviceName: " + deviceName);
        // 连接状态变化处理
    }

    @Override
    public void onBluetoothStateChanged(boolean connected, String deviceAddress) {
        KLog.i("蓝牙状态变化 - connected: " + connected + ", deviceAddress: " + deviceAddress);
        // 蓝牙状态变化处理
    }

    // ========== 公共接口 ==========

    /**
     * 获取服务运行状态
     */
    public boolean isServiceRunning() {
        return mIsServiceRunning;
    }

    /**
     * 获取回连状态
     */
    public boolean isReconnecting() {
        return mIsReconnecting;
    }

    /**
     * 获取当前设备ID
     */
    public String getMDeviceId() {
        return mDeviceId;
    }

    /**
     * 获取连接状态管理器
     */
    public ConnectionStateManager getConnectionManager() {
        return mConnectionManager;
    }

    /**
     * 当UCarAdapter初始化完成后调用
     * 由CarLinkInitService在初始化成功后调用
     */
    public void onUCarAdapterInitialized() {
        KLog.i("收到UCarAdapter初始化完成通知");
        if (mConnectionManager != null) {
            mConnectionManager.onUCarAdapterInitialized();
        }
    }
}
