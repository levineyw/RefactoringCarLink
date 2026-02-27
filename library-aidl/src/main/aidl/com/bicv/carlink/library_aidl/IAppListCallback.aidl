// IAppListCallback.aidl
package com.bicv.carlink.library_aidl;

// Declare any non-default types here with import statements
import com.bicv.carlink.library_aidl.UCarPackageInfoBean;


interface IAppListCallback {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
    void onAppListReceived(in List<UCarPackageInfoBean> list);
}