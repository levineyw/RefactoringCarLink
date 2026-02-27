// IDeviceHistoryCallback.aidl
package com.bicv.carlink.library_aidl;

// Declare any non-default types here with import statements
import com.bicv.carlink.library_aidl.IDeviceHistoryBean;
import com.bicv.carlink.library_aidl.IDeviceHistoryListBean;

interface IDeviceHistoryCallback {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
    void onDeviceHistoryRefreshed(in IDeviceHistoryBean list);
}