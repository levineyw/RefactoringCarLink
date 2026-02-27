package com.bicv.carlink.data.bean;

import com.bicv.carlink.library_aidl.IDeviceHistoryBean;
import com.bicv.carlink.library_aidl.IDeviceHistoryListBean;

import java.util.ArrayList;
import java.util.List;

public class CarLinkBean {

    public static class DeviceHistoryBean {
        private final long timeStamp;
        private final List<DeviceHistoryListBean> data;

        public DeviceHistoryBean(long timeStamp, List<DeviceHistoryListBean> data) {
            this.timeStamp = timeStamp;
            this.data = data;
        }

        public long getTimeStamp() {
            return timeStamp;
        }

        public List<DeviceHistoryListBean> getData() {
            return data;
        }

        @Override
        public String toString() {
            return "DeviceHistoryBean{" +
                    "timeStamp=" + timeStamp +
                    ", data=" + data +
                    '}';
        }

        public IDeviceHistoryBean toIDeviceHistoryBean() {
            List<IDeviceHistoryListBean> list = new ArrayList<>();
            if (getData() != null) {
                for (CarLinkBean.DeviceHistoryListBean item : getData()) {
                    list.add(toIDeviceHistoryListBean(item));
                }
            }
            return new IDeviceHistoryBean(getTimeStamp(), list);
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

    }

    public static class DeviceHistoryListBean {
        private final String deviceName;
        private final String deviceAddress;
        // true: 已连接 false: 未连接
        private final boolean deviceStatus;
        private final long lastConnectTime;
        private final int connectMethod;

        public DeviceHistoryListBean(String deviceName, String deviceAddress,
                                     boolean deviceStatus, long lastConnectTime, int connectMethod) {
            this.deviceName = deviceName;
            this.deviceAddress = deviceAddress;
            this.deviceStatus = deviceStatus;
            this.lastConnectTime = lastConnectTime;
            this.connectMethod = connectMethod;
        }

        public String getDeviceName() {
            return deviceName;
        }

        public String getDeviceAddress() {
            return deviceAddress;
        }

        public boolean getDeviceStatus() {
            return deviceStatus;
        }

        public long getLastConnectTime() {
            return lastConnectTime;
        }

        public int getConnectMethod() {
            return connectMethod;
        }

        @Override
        public String toString() {
            return "DeviceHistoryListBean{" +
                    "deviceName='" + deviceName + '\'' +
                    ", deviceAddress='" + deviceAddress + '\'' +
                    ", deviceStatus=" + deviceStatus +
                    ", lastConnectTime=" + lastConnectTime +
                    ", connectMethod=" + connectMethod +
                    '}';
        }

    }

}
