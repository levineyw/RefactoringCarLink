package com.bicv.carlink.widget;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class UCarDragFrameLayout extends FrameLayout {
    private static final int DRAG_THRESHOLD_TIME = 100;
    private static final int INVALID_POINTER = -1;
    private int mTouchPointerId;
    private View mDragTargetView;
    private float mLastRawMotionX;
    private float mLastRawMotionY;
    private float mInitialMotionX;
    private float mInitialMotionY;
    private String mDragInnerTargetTag;
    private final int mTouchSlop;
    private final float mMaxVelocity;
    private boolean mDetectedMoved;
    private long mDownTime;
    private final float[] mCachedFloatPoint = new float[2];
    private OnDragLayoutListener mDragLayoutListener;
    private VelocityTracker mVelocityTracker;
    private MotionEvent mLastMotionEvent;

    public interface OnDragLayoutListener {
        void onDragging(int offsetX, int offsetY);

        void onReleased(float xVelocity, float yVelocity);
    }

    public UCarDragFrameLayout(@NonNull Context context) {
        this(context, null);
    }

    public UCarDragFrameLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public UCarDragFrameLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public UCarDragFrameLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        final ViewConfiguration vc = ViewConfiguration.get(context);
        mTouchSlop = vc.getScaledTouchSlop() * 2;
        mMaxVelocity = vc.getScaledMaximumFlingVelocity();
    }

    public void setDragInnerTargetTag(String tag) {
        mDragInnerTargetTag = tag;
    }

    public void setOnDragLayoutListener(OnDragLayoutListener listener) {
        mDragLayoutListener = listener;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        float x, y;
        final int actionIndex = ev.getActionIndex();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                recycleVelocityTracker();
                mDetectedMoved = false;
                mTouchPointerId = ev.getPointerId(actionIndex);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    mInitialMotionX = mLastRawMotionX = ev.getRawX(actionIndex);
                } else {
                    mInitialMotionX = mLastRawMotionX = ev.getRawX();
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    mInitialMotionY = mLastRawMotionY = ev.getRawY(actionIndex);
                } else {
                    mInitialMotionY = mLastRawMotionY = ev.getRawY();
                }
                trackMoveEventVelocity(ev, mLastRawMotionX, mLastRawMotionY);
                x = ev.getX(actionIndex);
                y = ev.getY(actionIndex);
                mDragTargetView = ensureDragTargetView(this, x, y);
                if (mDragTargetView != null) {
                    mDownTime = SystemClock.uptimeMillis();
                    super.dispatchTouchEvent(ev);
                    return true;
                }
                super.dispatchTouchEvent(ev);
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                final int pointerId = ev.getPointerId(actionIndex);
                if (pointerId == mTouchPointerId) {
                    int newActivePointer = INVALID_POINTER;
                    final int pointerCount = ev.getPointerCount();
                    for (int i = 0; i < pointerCount; i++) {
                        final int id = ev.getPointerId(i);
                        if (id == mTouchPointerId) {
                            continue;
                        }
                        newActivePointer = id;
                    }
                    mTouchPointerId = newActivePointer;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (mDragTargetView != null && mTouchPointerId != INVALID_POINTER) {
                    int index = ev.findPointerIndex(mTouchPointerId);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        x = ev.getRawX(index);
                    } else {
                        x = ev.getRawX();
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        y = ev.getRawY(index);
                    } else {
                        y = ev.getRawY();
                    }
                    trackMoveEventVelocity(ev, x, y);
                    if (!mDetectedMoved) {
                        final float dx = x - mInitialMotionX;
                        final float dy = y - mInitialMotionY;
                        boolean moved = (Math.abs(dx) >= mTouchSlop || Math.abs(dy) >= mTouchSlop);
                        if (moved) {
                            mDetectedMoved = true;
                            sendCancelEvent(ev);
                            mDragTargetView.setSelected(true);
                        } else {
                            if (SystemClock.uptimeMillis() - mDownTime >= DRAG_THRESHOLD_TIME) {
                                mDragTargetView.setSelected(true);
                            }
                            break;
                        }
                    }
                    if (mDetectedMoved) {
                        int offsetX = (int) (x - mLastRawMotionX);
                        int offsetY = (int) (y - mLastRawMotionY);
                        mLastRawMotionX = x;
                        mLastRawMotionY = y;
                        if (mDragLayoutListener != null) {
                            mDragLayoutListener.onDragging(offsetX, offsetY);
                        }
                        return true;
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                post(() -> {
                    if (mDragTargetView != null) {
                        mDragTargetView.setSelected(false);
                    }
                    mDragTargetView = null;
                });
                if (mDetectedMoved) {
                    int index = ev.findPointerIndex(mTouchPointerId);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        x = ev.getRawX(index);
                    } else {
                        x = ev.getRawX();
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        y = ev.getRawY(index);
                    } else {
                        y = ev.getRawY();
                    }
                    float xVelocity = 0, yVelocity = 0;
                    if (mVelocityTracker != null) {
                        trackMoveEventVelocity(ev, x, y);
                        mVelocityTracker.computeCurrentVelocity(200, mMaxVelocity);
                        xVelocity = mVelocityTracker.getXVelocity();
                        yVelocity = mVelocityTracker.getYVelocity();
                    }
                    if (mDragLayoutListener != null) {
                        mDragLayoutListener.onReleased(xVelocity, yVelocity);
                    }
                }
                mTouchPointerId = INVALID_POINTER;
                mDetectedMoved = false;
                recycleVelocityTracker();
                break;
        }
        return super.dispatchTouchEvent(ev);
    }

    protected void trackMoveEventVelocity(MotionEvent event, float x, float y) {
        if (mVelocityTracker == null) {
            mVelocityTracker = VelocityTracker.obtain();
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (mLastMotionEvent != null) {
                mLastMotionEvent.recycle();
            }
            mLastMotionEvent = MotionEvent.obtain(event.getDownTime(), event.getEventTime(), event.getAction(),
                    x, y, 0);
            mLastMotionEvent.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            if (mLastMotionEvent != null) {
                final MotionEvent ev = MotionEvent.obtain(mLastMotionEvent.getDownTime(), mLastMotionEvent.getEventTime(), event.getAction(),
                        mLastMotionEvent.getX(), mLastMotionEvent.getY(), 0);
                mLastMotionEvent.recycle();
                mLastMotionEvent = null;
                ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
                mVelocityTracker.addMovement(ev);
                ev.recycle();
            }
        } else if (mLastMotionEvent != null) {
            mVelocityTracker.addMovement(mLastMotionEvent);
            mLastMotionEvent.recycle();
            mLastMotionEvent = MotionEvent.obtain(event.getDownTime(), event.getEventTime(), event.getAction(),
                    x, y, 0);
            mLastMotionEvent.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        }
    }

    private void recycleVelocityTracker() {
        if (mVelocityTracker != null) {
            mVelocityTracker.recycle();
            mVelocityTracker = null;
        }
    }

    protected void sendCancelEvent(MotionEvent event) {
        final long now = SystemClock.uptimeMillis();
        final MotionEvent ev = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, event.getX(), event.getY(), 0);
        ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        super.dispatchTouchEvent(ev);
        ev.recycle();
    }

    protected boolean isTransformedTouchPointInView(float x, float y, ViewGroup group, View child) {
        if (child.getVisibility() != VISIBLE || child.getAnimation() != null) {
            return false;
        }
        mCachedFloatPoint[0] = x;
        mCachedFloatPoint[1] = y;
        transformPointToViewLocal(group, mCachedFloatPoint, child);
        final boolean isInView =
                mCachedFloatPoint[0] >= 0
                        && mCachedFloatPoint[1] >= 0
                        && mCachedFloatPoint[0] < child.getWidth()
                        && mCachedFloatPoint[1] < child.getHeight();
        if (isInView) {
            mCachedFloatPoint[0] = mCachedFloatPoint[0] - x;
            mCachedFloatPoint[1] = mCachedFloatPoint[1] - y;
        }
        return isInView;
    }

    public void transformPointToViewLocal(ViewGroup group, float[] point, View child) {
        point[0] += group.getScrollX() - child.getLeft();
        point[1] += group.getScrollY() - child.getTop();
    }

    protected View ensureDragTargetView(View target, float x, float y) {
        if (target.getVisibility() != VISIBLE || target.getAnimation() != null) {
            return null;
        }
        if (mDragInnerTargetTag.equals(target.getTag())) {
            return target;
        }
        if (target instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) target;
            final int count = group.getChildCount();
            for (int i = count - 1; i >= 0; i--) {
                View child = group.getChildAt(i);
                if (isTransformedTouchPointInView(x, y, group, child)) {
                    View view = ensureDragTargetView(child, x + mCachedFloatPoint[0], y + mCachedFloatPoint[1]);
                    if (view != null) {
                        return view;
                    }
                }
            }
        }
        return null;
    }
}