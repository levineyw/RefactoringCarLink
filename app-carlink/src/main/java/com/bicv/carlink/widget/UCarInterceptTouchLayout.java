package com.bicv.carlink.widget;


import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class UCarInterceptTouchLayout extends FrameLayout {
    private boolean mIsInterceptTouch;
    private boolean mIsInterceptTouchInOnceTouching;

    public UCarInterceptTouchLayout(@NonNull Context context) {
        this(context, null);
    }

    public UCarInterceptTouchLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public UCarInterceptTouchLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public UCarInterceptTouchLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public void setInterceptTouch(boolean interceptTouch) {
        mIsInterceptTouch = interceptTouch;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            mIsInterceptTouchInOnceTouching = mIsInterceptTouch;
        }
        if (mIsInterceptTouchInOnceTouching) return false;
        return super.dispatchTouchEvent(ev);
    }
}