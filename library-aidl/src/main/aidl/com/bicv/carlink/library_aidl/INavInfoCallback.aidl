// INavInfoCallback.aidl
package com.bicv.carlink.library_aidl;

// Declare any non-default types here with import statements
import com.bicv.carlink.library_aidl.INavInfoBean;

interface INavInfoCallback {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
    void onNacInfoReceived(in INavInfoBean navInfo);
}