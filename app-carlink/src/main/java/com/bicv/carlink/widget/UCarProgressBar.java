/***********************************************************
 ** Copyright (C), 2008-2016, OPPO Mobile Comm Corp., Ltd.
 ** VENDOR_EDIT
 ** File: - UCarProgressBar.java
 ** Description: 
 ** Version: 1.0
 ** Date : 2021/05/20	
 ** Author: zhoupeng12@oppo.com
 **
 ** ---------------------Revision History: ---------------------
 **  <author>	        <data> 	  <version >	   <desc>
 **  zhoupeng12@oppo.com     2021/05/20     1.0     build this module
 ****************************************************************/
package com.bicv.carlink.widget;

import android.app.Activity;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.bicv.carlink.R;

public class UCarProgressBar {
    private Activity mActivity;
    private TextView mProgress;
    private TextView mPhoneModel;
    private View mRootView;
    private boolean mIsShowing = false;

    public UCarProgressBar(Activity activity) {
        mActivity = activity;
        mRootView = LayoutInflater.from(activity).inflate(R.layout.dialog_progess, null);
        mProgress = mRootView.findViewById(R.id.tv_progress);
        mPhoneModel = mRootView.findViewById(R.id.tv_model);
    }

    /**
     * 刷新进度条，总进度100
     *
     * @param percent 当前进度， >= 0 and <= 100
     */
    public void updateProgress(String model, int percent) {
        mPhoneModel.setText(model);
        if (percent >= 0 && percent <= 100) {
            mProgress.setText(percent + "%");
        } else {
            mProgress.setText("");
        }
    }

    public void show() {
        if (!mIsShowing) {
            FrameLayout decorView = mActivity.findViewById(android.R.id.content);
            if (decorView != null && mRootView != null) {
                decorView.addView(mRootView, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER));
            }
            mIsShowing = true;
        }
    }

    public boolean isShowing() {
        return mIsShowing;
    }

    public void hide() {
        if (mIsShowing && mRootView != null) {
            FrameLayout decorView = mActivity.findViewById(android.R.id.content);
            if (decorView != null) {
                decorView.removeView(mRootView);
            }
            mIsShowing = false;
        }
    }
}
