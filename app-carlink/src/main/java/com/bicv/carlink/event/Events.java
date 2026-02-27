package com.bicv.carlink.event;

import com.bicv.carlink.UCarPackageInfo;
import com.jeremyliao.liveeventbus.core.LiveEvent;
import com.ucar.vehiclesdk.UCarCommon;
import com.ucar.vehiclesdk.UCarCommon.CallInfo;
import com.ucar.vehiclesdk.UCarCommon.NavigationInfo;
import java.util.List;

/**
 * Created by Vergil on 2025/1/9.
 */
public class Events {

    public static class CarLinkNormalEventEvent implements LiveEvent {
        private final String content;

        public CarLinkNormalEventEvent(String content) {
            this.content = content;
        }

        public String getContent() {
            return content;
        }
    }

    public static class CarLinkAppListUpdatedEvent implements LiveEvent {
        private final String content;
        private final List<UCarPackageInfo> msg;

        public CarLinkAppListUpdatedEvent(String content, List<UCarPackageInfo> msg) {
            this.content = content;
            this.msg = msg;
        }

        public String getContent() {
            return content;
        }

        public List<UCarPackageInfo> getMsg() {
            return msg;
        }
    }

    public static class CarLinkMediaInfoUpdatedEvent implements LiveEvent {
        private final String content;
        private final UCarCommon.MusicInfo msg;

        public CarLinkMediaInfoUpdatedEvent(String content, UCarCommon.MusicInfo msg) {
            this.content = content;
            this.msg = msg;
        }

        public String getContent() {
            return content;
        }

        public UCarCommon.MusicInfo getMsg() {
            return msg;
        }
    }

    public static class CarLinkConnectStatusEvent implements LiveEvent {
        private final String content;
        private final boolean isConnect;
        private final List<UCarPackageInfo> list;

        public CarLinkConnectStatusEvent(String content, boolean isConnect, List<UCarPackageInfo> list) {
            this.content = content;
            this.isConnect = isConnect;
            this.list = list;
        }

        public String getContent() {
            return content;
        }

        public boolean isConnect() {
            return isConnect;
        }

        public List<UCarPackageInfo> getList() {
            return list;
        }
    }

    public static class CarLinkStartAppEvent implements LiveEvent {
        private final String content;
        private final int appId;

        public CarLinkStartAppEvent(String content, int appId) {
            this.content = content;
            this.appId = appId;
        }

        public String getContent() {
            return content;
        }

        public int getAppId() {
            return appId;
        }
    }

    public static class CarLinkGetAppListEvent implements LiveEvent {
        private final String content;

        public CarLinkGetAppListEvent(String content) {
            this.content = content;
        }

        public String getContent() {
            return content;
        }
    }

    public static class CarLinkConnectHistoryEvent implements LiveEvent {
        private final String content;

        public CarLinkConnectHistoryEvent(String content) {
            this.content = content;
        }

        public String getContent() {
            return content;
        }
    }

    public static class CarLinkCallInfoEvent implements LiveEvent {
        private final String content;
        private final CallInfo callInfo;

        public CarLinkCallInfoEvent(String content, CallInfo callInfo) {
            this.content = content;
            this.callInfo = callInfo;
        }

        public String getContent() {
            return content;
        }

        public CallInfo getCallInfo() {
            return callInfo;
        }
    }

    public static class CarLinkNavInfoEvent implements LiveEvent {
        private final String content;
        private final NavigationInfo navInfo;

        public CarLinkNavInfoEvent(String content, NavigationInfo navInfo) {
            this.content = content;
            this.navInfo = navInfo;
        }

        public String getContent() {
            return content;
        }

        public NavigationInfo getNavInfo() {
            return navInfo;
        }
    }

    public static class CarLinkAppInForegroundEvent implements LiveEvent {
        private final String content;
        private final boolean isInForeground;

        public CarLinkAppInForegroundEvent(String content, boolean isInForeground) {
            this.content = content;
            this.isInForeground = isInForeground;
        }

        public String getContent() {
            return content;
        }

        public boolean isInForeground() {
            return isInForeground;
        }
    }

    public static class CarLinkMockKeyEventEvent implements LiveEvent {
        private final String content;
        private final int keyEvent;
        private final int keyCode;

        public CarLinkMockKeyEventEvent(String content, int keyEvent, int keyCode) {
            this.content = content;
            this.keyEvent = keyEvent;
            this.keyCode = keyCode;
        }

        public String getContent() {
            return content;
        }

        public int getKeyEvent() {
            return keyEvent;
        }

        public int getKeyCode() {
            return keyCode;
        }
    }

    public static class CarLinkPowerOnEvent implements LiveEvent {
        private final String content;
        private final boolean isPowerOn;

        public CarLinkPowerOnEvent(String content, boolean isPowerOn) {
            this.content = content;
            this.isPowerOn = isPowerOn;
        }

        public String getContent() {
            return content;
        }

        public boolean isPowerOn() {
            return isPowerOn;
        }
    }

    public static class CarLinkRestrictionEvent implements LiveEvent {
        private final String content;
        private final int appId;
        private final boolean isMusic;

        public CarLinkRestrictionEvent(String content, int appId, boolean isMusic) {
            this.content = content;
            this.appId = appId;
            this.isMusic = isMusic;
        }

        public String getContent() {
            return content;
        }

        public int getAppId() {
            return appId;
        }

        public boolean isMusic() {
            return isMusic;
        }
    }
}

