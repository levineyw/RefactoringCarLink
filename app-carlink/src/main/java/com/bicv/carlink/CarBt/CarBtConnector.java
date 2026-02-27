package com.bicv.carlink.CarBt;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import com.bicv.carlink.manager.ThreadPoolManager;
import com.ucar.vehiclesdk.UCarAdapter;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class CarBtConnector {
    private static final String TAG = "CarBtConnector";
    private static final String ACTION_AUDIO_STATE_CHANGED = "android.bluetooth.headsetclient.profile.action.AUDIO_STATE_CHANGED";
    private static final String ACTION_A2DP_CONNECTION_STATE_CHANGED = "android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED";
    private static final String ACTION_HEADSET_CLIENT_CONNECTION_STATE_CHANGED = "android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED";
    private static final int A2DP_SINK = 11;
    private static final int HEADSET_CLIENT = 16;
    private static Class<?> sBluetoothA2dpSinkClass;
    private static Class<?> sBluetoothHeadsetClientClass;

    static {
        try {
            sBluetoothA2dpSinkClass = Class.forName("android.bluetooth.BluetoothA2dpSink");
            sBluetoothHeadsetClientClass = Class.forName("android.bluetooth.BluetoothHeadsetClient");
        } catch (ClassNotFoundException e) {
            Log.e(TAG, "bluetooth a2dp sink class not found.", e);
        }
    }

    public static final int STATE_BLUETOOTH_STATE_OFF = 0;
    public static final int STATE_BLUETOOTH_STATE_TURNING_OFF = 1;
    public static final int STATE_BLUETOOTH_STATE_TURNING_ON = 2;
    public static final int STATE_BLUETOOTH_STATE_ON = 3;
    public static final int STATE_BLUETOOTH_DISCOVER_STARTED = 4;
    public static final int STATE_BLUETOOTH_STATE_BOND_BONDING = 5;
    public static final int STATE_BLUETOOTH_STATE_BOND_BONDED = 6;
    public static final int STATE_BLUETOOTH_STATE_BOND_NONE = 7;
    public static final int STATE_BLUETOOTH_DISCOVER_FINISHED = 8;
    public static final int STATE_BLUETOOTH_CONNECTED = 9;
    public static final int STATE_BLUETOOTH_HFP_CONNECTED = 10;
    public static final int STATE_BLUETOOTH_HFP_CONNECTING = 11;
    public static final int STATE_BLUETOOTH_HFP_DISCONNECTED = 12;
    public static final int STATE_BLUETOOTH_A2DP_CONNECTED = 13;
    public static final int STATE_BLUETOOTH_A2DP_DISCONNECTED = 14;
    public static final int STATE_BLUETOOTH_DISCONNECTED = 15;

    private final Context mContext;
    private BluetoothAdapter mBluetoothAdapter;
    private final AtomicBoolean mNeedConnectCarlinkDevice = new AtomicBoolean(false);
    private final AtomicBoolean mNeedBondCarlinkDevice = new AtomicBoolean(false);
    private final AtomicBoolean mNeedDisconnectA2DP = new AtomicBoolean(false);
    private final AtomicBoolean mNeedDisconnectHFP = new AtomicBoolean(false);
    private Object mBluetoothHeadSetClient;
    private Object mBluetoothA2dpSink;
    private BluetoothDevice mDisconnectedA2dpDevice;
    private BluetoothDevice mDisconnectedHeadSetDevice;
    private String mNeedConnectDeviceMac;
    private final OnStateChangeListener mListener;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final BroadcastReceiver mBluetoothEventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG, "device name: " + device.getName() + "\n" + "device address: " + device.getAddress() + "\n");
                if (TextUtils.equals(device.getAddress(), mNeedConnectDeviceMac)) {
                    connectBluetoothHeadSetClientInAsync(device);
                } else if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                    tryBondCarlinkPhone(device);
                }
            } else if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                Log.i(TAG, "discover started");
                notifyStep(STATE_BLUETOOTH_DISCOVER_STARTED, null);
            } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                Log.i(TAG, "discover finished");
                notifyStep(STATE_BLUETOOTH_DISCOVER_FINISHED, null);
            } else if (BluetoothDevice.ACTION_BOND_STATE_CHANGED.equals(action)) {
                BluetoothDevice device = intent
                        .getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                switch (device.getBondState()) {
                    case BluetoothDevice.BOND_BONDING:
                        Log.d(TAG, "bonding......");
                        notifyStep(STATE_BLUETOOTH_STATE_BOND_BONDING, device.getAddress());
                        break;
                    case BluetoothDevice.BOND_BONDED:
                        Log.d(TAG, "bonded");
                        notifyStep(STATE_BLUETOOTH_STATE_BOND_BONDED, device.getAddress());
                        rethinkBtBonded(device);
                        break;
                    case BluetoothDevice.BOND_NONE:
                        Log.d(TAG, "bond none");
                        notifyStep(STATE_BLUETOOTH_STATE_BOND_NONE, device.getAddress());
                    default:
                        break;
                }
            } else if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                int bluetoothState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0);
                Log.i(TAG, "bluetooth state changed, new status: " + bluetoothState);
                if (bluetoothState == BluetoothAdapter.STATE_ON) {
                    notifyStep(STATE_BLUETOOTH_STATE_ON, null);
                    rethinkBtStateOn();
                } else if (bluetoothState == BluetoothAdapter.STATE_OFF) {
                    notifyStep(STATE_BLUETOOTH_STATE_OFF, null);
                    rethinkBtStateOff();
                } else if (bluetoothState == BluetoothAdapter.STATE_TURNING_OFF) {
                    notifyStep(STATE_BLUETOOTH_STATE_TURNING_OFF, null);
                } else {
                    notifyStep(STATE_BLUETOOTH_STATE_TURNING_ON, null);
                }
            } else if (BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED.equals(action)) {
                int bluetoothState = intent.getIntExtra(BluetoothAdapter.EXTRA_CONNECTION_STATE, 0);
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG, "connection state changed, state: " + bluetoothState
                        + " device name: " + device.getName() + ", device address: " + device.getAddress());
                if (bluetoothState == BluetoothAdapter.STATE_CONNECTED) {
                    Log.i(TAG, "connection state changed, state: " + bluetoothState
                            + " device name: " + device.getName() + ", device address: " + device.getAddress());
                    notifyStep(STATE_BLUETOOTH_CONNECTED, device.getAddress());
                    rethinkDeviceConnected(device);
                } else if (bluetoothState == BluetoothAdapter.STATE_DISCONNECTED) {
                    notifyStep(STATE_BLUETOOTH_DISCONNECTED, device.getAddress());
                }
            } else if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG, "acl connected, device name:" + device.getName()
                        + ", device address:" + device.getAddress());
            } else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG, "acl disconnected, device name:" + device.getName()
                        + ", device address:" + device.getAddress());
            } else if (ACTION_AUDIO_STATE_CHANGED.equals(action)) {
                int audioState = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, 0);
                Log.i(TAG, "head set audio status changed: " + audioState);
            } else if (ACTION_A2DP_CONNECTION_STATE_CHANGED.equals(action)) {
                int state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, 0);
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG, "a2dpState changed, state: " + state
                        + " device name: " + device.getName()
                        + ", device address: " + device.getAddress());
                if (state == BluetoothProfile.STATE_CONNECTED) {
                    notifyStep(STATE_BLUETOOTH_A2DP_CONNECTED, device.getAddress());
                    rethinkA2DPConnected(device);
                } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    notifyStep(STATE_BLUETOOTH_A2DP_DISCONNECTED, device.getAddress());
                }
            } else if (ACTION_HEADSET_CLIENT_CONNECTION_STATE_CHANGED.equals(action)) {
                int state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, 0);
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                Log.i(TAG, "hfp changed, state: " + state
                        + " device name: " + device.getName()
                        + ", device address: " + device.getAddress());
                if (state == BluetoothProfile.STATE_CONNECTED) {
                    notifyStep(STATE_BLUETOOTH_HFP_CONNECTED, device.getAddress());
                    rethinkHFPConnected(device);
                } else if (state == BluetoothProfile.STATE_CONNECTING) {
                    notifyStep(STATE_BLUETOOTH_HFP_CONNECTING, device.getAddress());
                } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    notifyStep(STATE_BLUETOOTH_HFP_DISCONNECTED, device.getAddress());
                }
            } else if (BluetoothDevice.ACTION_PAIRING_REQUEST.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (device == null) {
                    Log.i(TAG, "pairing request, but bt device is null");
                    return;
                }
                Log.i(TAG, "pairing request device name: " + device.getName()
                        + ", device address: " + device.getAddress());
                //如果是已连接的Carlink设备配对蓝牙，则直接同意请求，不再弹出配对请求弹窗
                if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                    device.setPairingConfirmation(true);
                    // 终止有序广播
                    abortBroadcast();
                }
            }
        }
    };

    public interface OnStateChangeListener {
        void onStateChanged(int state, String address);
    }

    public CarBtConnector(Context context, OnStateChangeListener listener) {
        mContext = context;
        mListener = listener;
        BluetoothManager bluetoothManager = (BluetoothManager) mContext.getSystemService(Context.BLUETOOTH_SERVICE);
        if (bluetoothManager != null) {
            mBluetoothAdapter = bluetoothManager.getAdapter();
        }

        IntentFilter intentFilter = new IntentFilter();
        //蓝牙搜索服务已经开启
        intentFilter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
        //蓝牙搜索服务已经结束
        intentFilter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        //搜索到新的蓝牙设备
        intentFilter.addAction(BluetoothDevice.ACTION_FOUND);
        /*设备绑定状态改变
        BluetoothDevice.BOND_NONE    //无状态
        BluetoothDevice.BOND_BONDING //配对中
        BluetoothDevice.BOND_BONDED  //已配对
        */
        intentFilter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        //设备已链接（值得注意的是，配对过程中系统会发送这个广播，但这个时候只是处于配对过程并不是已经可以链接并通讯的状态，所以不能以这个为准是否已经可以通讯）
        intentFilter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        //已经与设备断开链接
        intentFilter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        //正在配对
        intentFilter.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
        //蓝牙状态
        intentFilter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        //音频状态
        intentFilter.addAction(ACTION_AUDIO_STATE_CHANGED);
        //a2dp状态
        intentFilter.addAction(ACTION_A2DP_CONNECTION_STATE_CHANGED);
        //hfp状态
        intentFilter.addAction(ACTION_HEADSET_CLIENT_CONNECTION_STATE_CHANGED);
        //蓝牙配对广播
        intentFilter.addAction(BluetoothDevice.ACTION_PAIRING_REQUEST);
        //设置高优先级,接收到蓝牙配对广播并处理后执行abortBroadcast方法，防止广播继续传播
        intentFilter.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);

        mContext.registerReceiver(mBluetoothEventReceiver, intentFilter);
    }

    public void tryConnectDevice(String mac) {
        ThreadPoolManager.getInstance().execute(() -> {
            disconnectAllBluetoothHeadSetClient();
            mNeedConnectDeviceMac = mac;
            startDiscover();
        });
    }

    public void cancelConnectDevice(String mac) {
        ThreadPoolManager.getInstance().execute(() -> {
            if (TextUtils.equals(mNeedConnectDeviceMac, mac)) {
                mNeedConnectDeviceMac = null;
                cancelDiscover();
            }
        });
    }

    private void notifyStep(int step, String deviceMac) {
        mMainHandler.post(() -> {
            if (mListener != null) {
                mListener.onStateChanged(step, deviceMac);
            }
        });
    }

    public void clearStatus() {
        mNeedBondCarlinkDevice.set(false);
        mNeedConnectCarlinkDevice.set(false);
        mNeedDisconnectA2DP.set(false);
        mNeedDisconnectHFP.set(false);
        mDisconnectedHeadSetDevice = null;
        mDisconnectedA2dpDevice = null;
    }

    public void release() {
        try {
            mContext.unregisterReceiver(mBluetoothEventReceiver);
        } catch (Exception ignored) {
        }
        clearStatus();
    }

    public void tryConnectHFPToCarlinkPhone() {
        ThreadPoolManager.getInstance().execute(() -> {
            Log.i(TAG, "try connect hfp to carlink phone");
            if (mBluetoothAdapter == null) {
                return;
            }
            mNeedDisconnectHFP.set(false);
            mNeedConnectCarlinkDevice.set(true);
            if (!mBluetoothAdapter.isEnabled()) {
                checkBtState();
            } else {
                tryConnectHFPToCarlinkPhoneInner();
            }
        });
    }

    public void stopHFP() {
        ThreadPoolManager.getInstance().execute(() -> {
            mNeedDisconnectHFP.set(true);
            if (isHFPConnect()) {
                Log.i(TAG, "HFP is connected, need stop");
                boolean result = stopBluetoothHeadSetClient();
                Log.i(TAG, "stop profile HFP, result: " + result);
            } else {
                Log.i(TAG, "HFP is not connected, no need to stop profile HFP");
            }
        });
    }

    public void stopA2DP() {
        ThreadPoolManager.getInstance().execute(() -> {
            mNeedDisconnectA2DP.set(true);
            if (isA2DPSinkConnect()) {
                Log.i(TAG, "A2DP is connected, need stop");
                boolean result = stopBluetoothA2DPSink();
                Log.i(TAG, "stop profile A2DP, result: " + result);
            } else {
                Log.i(TAG, "A2DP is not connected, no need to stop profile A2DP_SINK");
            }
        });
    }

    public void tryReconnectHFPIfNeed() {
        ThreadPoolManager.getInstance().execute(() -> {
            mNeedDisconnectHFP.set(false);
            if (mDisconnectedHeadSetDevice != null) {
                connectBluetoothHeadSetClient(mDisconnectedA2dpDevice);
                mDisconnectedHeadSetDevice = null;
            }
        });
    }

    public void tryReconnectA2DPIfNeed() {
        ThreadPoolManager.getInstance().execute(() -> {
            mNeedDisconnectA2DP.set(false);
            if (mDisconnectedA2dpDevice != null) {
                connectBluetoothA2DPSink(mDisconnectedA2dpDevice);
            }
        });
    }

    private void tryBondCarlinkPhone(BluetoothDevice device) {
        ThreadPoolManager.getInstance().execute(() -> {
            if (mNeedBondCarlinkDevice.get()) {
                boolean result;
                Log.i(TAG, "try bond mobile phone");
                mBluetoothAdapter.cancelDiscovery();
                result = createBond(device);
                Log.i(TAG, "try bond mobile phone result: " + result);
            }
        });
    }

    private void rethinkDeviceConnected(BluetoothDevice device) {
        ThreadPoolManager.getInstance().execute(() -> {
            if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                Log.i(TAG, "connect to carlink device success");
                mNeedConnectCarlinkDevice.set(false);
                if (mNeedDisconnectA2DP.get()) {
                    Log.i(TAG, "try stop A2DP profile of carlink device");
                    boolean result = stopBluetoothA2DPSink();
                    Log.i(TAG, "stop A2DP profile of carlink device, result: " + result);
                }
            } else {
                Log.i(TAG, "user manually connected a new device, no need to " +
                        "reconnect carlink device when disconnected");
                clearStatus();
            }
        });
    }

    private void rethinkBtStateOn() {
        ThreadPoolManager.getInstance().execute(() -> {
            if (mNeedConnectCarlinkDevice.get()) {
                tryConnectHFPToCarlinkPhoneInner();
            }
        });
    }

    public void rethinkBtStateOff() {
        ThreadPoolManager.getInstance().execute(this::clearStatus);
    }

    private void rethinkBtBonded(BluetoothDevice device) {
        ThreadPoolManager.getInstance().execute(() -> {
            if (mNeedBondCarlinkDevice.compareAndSet(true, false)) {
                if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                    connectBluetoothHeadSetClient(device);
                }
            }
        });
    }

    private void rethinkA2DPConnected(BluetoothDevice device) {
        ThreadPoolManager.getInstance().execute(() -> {
            if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                if (mNeedDisconnectA2DP.get()) {
                    stopBluetoothA2DPSink();
                } else {
                    Log.i(TAG, "no need to disconnect A2DP");
                }
            } else {
                Log.i(TAG, "current connected a2dp device is not connected carlink device");
            }
        });
    }

    private void rethinkHFPConnected(BluetoothDevice device) {
        ThreadPoolManager.getInstance().execute(() -> {
            if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                if (mNeedDisconnectHFP.get()) {
                    stopBluetoothHeadSetClient();
                }
            }
        });
    }

    private boolean isHFPConnect() {
        int state = mBluetoothAdapter.getProfileConnectionState(HEADSET_CLIENT);
        if (state == BluetoothAdapter.STATE_CONNECTED) {
            Log.i(TAG, "HFP CLIENT already connected");
            return true;
        }
        Log.i(TAG, "HFP CLIENT not connected, " + state);
        return false;
    }

    private boolean isA2DPSinkConnect() {
        int state = mBluetoothAdapter.getProfileConnectionState(A2DP_SINK);
        if (state == BluetoothAdapter.STATE_CONNECTED) {
            Log.i(TAG, "A2DP SINK already connected");
            return true;
        }
        Log.i(TAG, "A2DP SINK not connected, " + state);
        return false;
    }

    private void checkBtState() {
        if (mBluetoothAdapter != null) {
            if (!mBluetoothAdapter.isEnabled()) {
                boolean enableAction = mBluetoothAdapter.enable();
                Log.i(TAG, "Enabling Bluetooth Action: " + enableAction);
            }
        }
    }

    private void cancelDiscover() {
        if (mBluetoothAdapter.isDiscovering()) {
            mBluetoothAdapter.cancelDiscovery();
        }
    }

    private void startDiscover() {
        cancelDiscover();
        mBluetoothAdapter.startDiscovery();
    }

    public boolean createBond(BluetoothDevice btDevice) {
        try {
            Method createBondMethod = BluetoothDevice.class.getMethod("createBond");
            return (Boolean) createBondMethod.invoke(btDevice);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            Log.e(TAG, "createBond exception", e);
        }
        return false;
    }

    private BluetoothProfile getProfileProxy(int type) {
        Log.i(TAG, "getProfileProxy: " + type);
        CountDownLatch profileLatch = new CountDownLatch(1);
        final BluetoothProfile[] profileProxy = {null};
        mBluetoothAdapter.getProfileProxy(mContext, new BluetoothProfile.ServiceListener() {
            @Override
            public void onServiceConnected(int profile, BluetoothProfile proxy) {
                Log.i(TAG, "onServiceConnected, profile = " + profile);
                profileProxy[0] = proxy;
                profileLatch.countDown();
            }

            @Override
            public void onServiceDisconnected(int profile) {
                if (profile == type) {
                    Log.i(TAG, "onServiceDisconnected, profile = " + profile);
                }
            }
        }, type);
        boolean result;
        try {
            result = profileLatch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        if (result) {
            Log.i(TAG, "getProfileProxy: " + type + " success");
            return profileProxy[0];
        }
        Log.i(TAG, "getProfileProxy: " + type + " failed");
        return null;
    }

    private void tryConnectHFPToCarlinkPhoneInner() {
        final int state = getConnectionState(mBluetoothAdapter);
        if (state == BluetoothAdapter.STATE_CONNECTING || state == BluetoothAdapter.STATE_CONNECTED) {
            Log.d(TAG, "There is already a connected hfp device, can't connect carlink phone");
            mNeedConnectCarlinkDevice.set(false);
            return;
        }
        if (mNeedConnectDeviceMac == null) {
            BluetoothDevice carlinkDevice = getCarlinkDeviceIfBonded();
            if (carlinkDevice == null) {
                mNeedBondCarlinkDevice.set(true);
                startDiscover();
            } else {
                connectBluetoothHeadSetClient(carlinkDevice);
            }
        } else {
            startDiscover();
        }
    }


    public List<BluetoothDevice> getCarlinkBondedDevice() {
        Log.d(TAG, "Get carlink bounded devices");
        HashMap<String, BluetoothDevice> map = new HashMap<>();
        Set<BluetoothDevice> bondedDevices = mBluetoothAdapter.getBondedDevices();
        for (BluetoothDevice device : bondedDevices) {
            Log.d(TAG, "Bounded device name: " + device.getName() + ", mac: " + device.getAddress());
            if (UCarAdapter.getPhoneIdByBtMac(device.getAddress(), mContext) != null) {
                Log.d(TAG, "Carlink bounded device name: " + device.getName() + ", mac: " + device.getAddress());
                map.put(device.getAddress(), device);
            }
        }
        List<BluetoothDevice> devices = new ArrayList<>(map.values());
        map.clear();
        return devices;
    }

    private BluetoothDevice getCarlinkDeviceIfBonded() {
        Log.d(TAG, "Get connected carlink bounded devices");
        Set<BluetoothDevice> bondedDevices = mBluetoothAdapter.getBondedDevices();
        for (BluetoothDevice device : bondedDevices) {
            if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                Log.d(TAG, "Get connected carlink bounded devices, device name: " + device.getName() + ", mac: " + device.getAddress());
                return device;
            }
        }
        return null;
    }

    private boolean stopBluetoothA2DPSink() {
        if (getBluetoothA2dpSink() == null) {
            return false;
        }
        List<BluetoothDevice> bluetoothDevices;
        try {
            Method getConnectedDevicesMethod = sBluetoothA2dpSinkClass.getMethod("getConnectedDevices");
            bluetoothDevices = (List<BluetoothDevice>) getConnectedDevicesMethod.invoke(mBluetoothA2dpSink);
            if (bluetoothDevices == null) {
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "get connected devices exception.", e);
            return false;
        }
        BluetoothDevice connectedA2dpDevice = null;

        for (BluetoothDevice device : bluetoothDevices) {
            Log.d(TAG, "A2DP profile connected device, name: " + device.getName()
                    + ", address: " + device.getAddress());
            if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                connectedA2dpDevice = device;
                break;
            }
        }

        if (connectedA2dpDevice != null) {
            try {
                Method disconnect = sBluetoothA2dpSinkClass.getMethod("disconnect", BluetoothDevice.class);
                boolean result = (Boolean) disconnect.invoke(mBluetoothA2dpSink, connectedA2dpDevice);
                if (result) {
                    mDisconnectedA2dpDevice = connectedA2dpDevice;
                }
                return result;
            } catch (Exception e) {
                Log.e(TAG, "disconnect a2dp sink exception.", e);
            }
        }
        Log.i(TAG, "A2DP profile of carlink device is not already connected");
        return false;
    }

    public String getDeviceName(String mac) {
        return mBluetoothAdapter.getRemoteDevice(mac).getName();
    }

    private Object getBluetoothHeadSetClient() {
        if (mBluetoothHeadSetClient == null) {
            mBluetoothHeadSetClient = getProfileProxy(HEADSET_CLIENT);
        }
        return mBluetoothHeadSetClient;
    }

    private Object getBluetoothA2dpSink() {
        if (mBluetoothA2dpSink == null) {
            mBluetoothA2dpSink = getProfileProxy(A2DP_SINK);
        }
        return mBluetoothA2dpSink;
    }

    public List<BluetoothDevice> getConnectedBluetoothHeadSetDevices() {
        if (getBluetoothHeadSetClient() == null) {
            return null;
        }
        List<BluetoothDevice> bluetoothDevices;
        try {
            Method getConnectedDevicesMethod = sBluetoothHeadsetClientClass.getMethod("getConnectedDevices");
            bluetoothDevices = (List<BluetoothDevice>) getConnectedDevicesMethod.invoke(mBluetoothHeadSetClient);
            if (bluetoothDevices == null) {
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "get connected devices exception.", e);
            return null;
        }
        return bluetoothDevices;
    }

    private boolean stopBluetoothHeadSetClient() {
        List<BluetoothDevice> bluetoothDevices = getConnectedBluetoothHeadSetDevices();
        if (bluetoothDevices == null) {
            return false;
        }
        BluetoothDevice connectedHeadSetDevice = null;
        for (BluetoothDevice device : bluetoothDevices) {
            if (UCarAdapter.getInstance().isConnectedMDevice(device.getAddress())) {
                connectedHeadSetDevice = device;
                break;
            }
        }
        if (connectedHeadSetDevice != null) {
            try {
                boolean result = stopBluetoothHeadSetClientInner(mBluetoothHeadSetClient,
                        connectedHeadSetDevice);
                if (result) {
                    mDisconnectedHeadSetDevice = connectedHeadSetDevice;
                }
                return result;
            } catch (Exception e) {
                Log.e(TAG, "disconnect headset client exception.", e);
            }
        }
        Log.i(TAG, "HEADSET profile of carlink device is not already connected");
        return false;
    }

    private void disconnectAllBluetoothHeadSetClient() {
        List<BluetoothDevice> bluetoothDevices = getConnectedBluetoothHeadSetDevices();
        if (bluetoothDevices != null) {
            for (BluetoothDevice device : bluetoothDevices) {
                try {
                    stopBluetoothHeadSetClientInner(mBluetoothHeadSetClient, device);
                } catch (Exception e) {
                    Log.e(TAG, "disconnect headset client exception.", e);
                }
            }
        }
    }

    private boolean stopBluetoothHeadSetClientInner(Object headsetClient,
                                                    BluetoothDevice connectedHeadSetDevice) {
        try {
            Method disconnect = sBluetoothHeadsetClientClass.getMethod("disconnect", BluetoothDevice.class);
            return (boolean) (Boolean) disconnect.invoke(headsetClient, connectedHeadSetDevice);
        } catch (Exception e) {
            Log.e(TAG, "disconnect headset client exception.", e);
        }
        return false;
    }

    private void connectBluetoothHeadSetClientInAsync(BluetoothDevice device) {
        ThreadPoolManager.getInstance().execute(() -> connectBluetoothHeadSetClient(device));
    }

    private boolean connectBluetoothHeadSetClient(BluetoothDevice device) {
        if (device != null) {
            Log.d(TAG, "try connect hfp device, address: " + device.getAddress());
            if (getBluetoothHeadSetClient() == null) {
                return false;
            }

            try {
                Method connect = sBluetoothHeadsetClientClass.getMethod("connect", BluetoothDevice.class);
                return (boolean) (Boolean) connect.invoke(mBluetoothHeadSetClient, device);
            } catch (Exception e) {
                Log.e(TAG, "connect headset client exception.", e);
            }
        }
        return false;
    }

    private boolean connectBluetoothA2DPSink(BluetoothDevice device) {
        if (device != null) {
            Log.d(TAG, "try connect a2dp device, address: " + device.getAddress());
            if (getBluetoothA2dpSink() == null) {
                return false;
            }

            try {
                Method connect = sBluetoothA2dpSinkClass.getMethod("connect", BluetoothDevice.class);
                return (boolean) (Boolean) connect.invoke(mBluetoothA2dpSink, device);
            } catch (Exception e) {
                Log.e(TAG, "connect a2dp sink exception.", e);
            }
        }
        return false;
    }

    private int getConnectionState(BluetoothAdapter adapter) {
        try {
            Method connect = BluetoothAdapter.class.getMethod("getConnectionState");
            return (int) connect.invoke(adapter);
        } catch (Exception e) {
            Log.e(TAG, "connect a2dp sink exception.", e);
            return BluetoothAdapter.STATE_DISCONNECTED;
        }
    }
}
