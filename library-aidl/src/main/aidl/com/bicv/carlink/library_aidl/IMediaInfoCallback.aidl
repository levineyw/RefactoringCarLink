// IMediaInfoCallback.aidl
package com.bicv.carlink.library_aidl;

// Declare any non-default types here with import statements
import com.bicv.carlink.library_aidl.MusicInfoBean;

interface IMediaInfoCallback {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
    void onMediaInfoReceived(in MusicInfoBean mediaInfo);
}