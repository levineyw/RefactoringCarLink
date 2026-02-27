// IAppInForegroundCallback.aidl
package com.bicv.carlink.library_aidl;

// Declare any non-default types here with import statements

interface IAppInForegroundCallback {
    /**
     * Demonstrates some basic types that you can use as parameters
     * and return values in AIDL.
     */
    void isAppInForeground(in boolean isForeground);
}