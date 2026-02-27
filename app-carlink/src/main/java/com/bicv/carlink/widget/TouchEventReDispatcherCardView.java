package com.bicv.carlink.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;

/**
 * 触摸事件二次分发的CardView参考实现
 * <p>
 * 通过二次分发事件，将小窗Surface外围的事件在触摸进入小窗Surface区域时进行注入
 */
public class TouchEventReDispatcherCardView extends CardView {
    private static final String TAG = "TouchEventReDispatcherCardView";
    private final float[] mCachedFloatPoint = new float[2];
    private String mRedispatchInnerTargetTag;
    private View mTargetView;
    private MotionEvent mLastMotionEvent;
    private static final int MAX_COUNT = 10;
    private final MotionEvent.PointerCoords[] mTempPointerCoords = new MotionEvent.PointerCoords[MAX_COUNT];
    private final MotionEvent.PointerProperties[] mTempPointerProperties = new MotionEvent.PointerProperties[MAX_COUNT];
    private boolean mReleaseWhileOutside = false;

    public TouchEventReDispatcherCardView(@NonNull Context context) {
        this(context, null);
    }

    public TouchEventReDispatcherCardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TouchEventReDispatcherCardView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        for (int i = 0; i < MAX_COUNT; i++) {
            mTempPointerCoords[i] = new MotionEvent.PointerCoords();
            mTempPointerProperties[i] = new MotionEvent.PointerProperties();
        }
    }

    /**
     * 设置需要二次分发的视图的TAG
     *
     * @param tag 分发视图TAG
     */
    public void setRedispatchInnerTargetTag(String tag) {
        mRedispatchInnerTargetTag = tag;
    }

    /**
     * 设置检测当触摸点移动到二次分发视图的外围时是否结束分发
     *
     * @param detect 是否检测
     */
    public void setReleaseWhileOutside(boolean detect) {
        if (mLastMotionEvent != null) {
            throw new RuntimeException("can not change params while in once touching.");
        }
        mReleaseWhileOutside = detect;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        boolean dispatched = super.dispatchTouchEvent(ev);
        final int actionMasked = ev.getActionMasked();
        int index = ev.getActionIndex();
        if (!dispatched) {
            switch (actionMasked) {
                case MotionEvent.ACTION_MOVE:
                    if (mReleaseWhileOutside) {
                        View view = ensureTargetView(this, ev.getX(index), ev.getY(index));
                        if (view != null) {
                            int action;
                            if (mTargetView == null) {
                                mTargetView = view;
                                action = MotionEvent.ACTION_DOWN;
                            } else {
                                action = actionMasked;
                            }
                            reDispatchTouchEventWhileInside(view, action, ev);
                        } else if (mTargetView != null && mLastMotionEvent != null) {
                            reDispatchTouchEventWhileOutside(mTargetView, mLastMotionEvent, ev);
                            mTargetView = null;
                        }
                    } else {
                        if (mTargetView == null) {
                            View view = ensureTargetView(this, ev.getX(index), ev.getY(index));
                            if (view != null) {
                                mTargetView = view;
                                reDispatchTouchEventWhileInside(view, MotionEvent.ACTION_DOWN, ev);
                            }
                        } else {
                            reDispatchTouchEventWhileInside(mTargetView, ev.getAction(), ev);
                        }
                    }
                    break;
                case MotionEvent.ACTION_DOWN:
                    // 按下无需处理，因为如果按下事件在小窗的Surface区域内触发一定是完成了分发的
                    break;
                default:
                    if (mTargetView != null) {
                        if (mReleaseWhileOutside) {
                            View view = ensureTargetView(this, ev.getX(index), ev.getY(index));
                            if (view != null) {
                                reDispatchTouchEventWhileInside(view, ev.getAction(), ev);
                            } else if (mLastMotionEvent != null) {
                                reDispatchTouchEventWhileOutside(mTargetView, mLastMotionEvent, ev);
                                mTargetView = null;
                            }
                        } else {
                            reDispatchTouchEventWhileInside(mTargetView, ev.getAction(), ev);
                        }
                    }
                    break;
            }
        }
        if (actionMasked == MotionEvent.ACTION_CANCEL || actionMasked == MotionEvent.ACTION_UP) {
            mTargetView = null;
            if (mLastMotionEvent != null) {
                mLastMotionEvent.recycle();
                mLastMotionEvent = null;
            }
        } else {
            mLastMotionEvent = MotionEvent.obtain(ev);
        }
        return dispatched;
    }

    private float[] mapLeftAndRight(View target) {
        View newTarget = target;
        mCachedFloatPoint[0] = 0;
        mCachedFloatPoint[1] = 0;
        while (newTarget != this) {
            mCachedFloatPoint[0] += newTarget.getScrollX() - newTarget.getLeft();
            mCachedFloatPoint[1] += newTarget.getScrollY() - newTarget.getTop();
            newTarget = (View) newTarget.getParent();
        }
        return mCachedFloatPoint;
    }

    private void reDispatchTouchEventWhileInside(View target, int action, MotionEvent event) {
        float[] leftAndRight = mapLeftAndRight(target);
        int count = event.getPointerCount();
        if (count > 1 && action == MotionEvent.ACTION_DOWN) {
            mTempPointerProperties[0].clear();
            mTempPointerProperties[0].id = event.getPointerId(0);
            mTempPointerProperties[0].toolType = event.getToolType(0);
            mTempPointerCoords[0].clear();
            mTempPointerCoords[0].x = event.getX(0) + leftAndRight[0];
            mTempPointerCoords[0].y = event.getY(0) + leftAndRight[1];
            mTempPointerCoords[0].pressure = event.getPressure(0);
            MotionEvent mapped = MotionEvent.obtain(event.getDownTime(), event.getEventTime(), action, 1,
                    mTempPointerProperties, mTempPointerCoords, event.getMetaState(), event.getButtonState(),
                    event.getXPrecision(), event.getYPrecision(), event.getDeviceId(), event.getEdgeFlags(),
                    event.getSource(), event.getFlags());
            target.onTouchEvent(mapped);
            mapped.recycle();
            for (int i = 1; i < count; i++) {
                for (int j = 1; j <= i; j++) {
                    mTempPointerProperties[j].clear();
                    mTempPointerProperties[j].id = event.getPointerId(j);
                    mTempPointerProperties[j].toolType = event.getToolType(j);
                    mTempPointerCoords[j].clear();
                    mTempPointerCoords[j].x = event.getX(i) + leftAndRight[0];
                    mTempPointerCoords[j].y = event.getY(i) + leftAndRight[1];
                    mTempPointerCoords[j].pressure = event.getPressure(j);
                }
                mapped = MotionEvent.obtain(event.getDownTime() + i, event.getEventTime() + i,
                        i << MotionEvent.ACTION_POINTER_INDEX_SHIFT | MotionEvent.ACTION_POINTER_DOWN,
                        i + 1, mTempPointerProperties, mTempPointerCoords, event.getMetaState(),
                        event.getButtonState(), event.getXPrecision(), event.getYPrecision(), event.getDeviceId(),
                        event.getEdgeFlags(), event.getSource(), event.getFlags());
                target.onTouchEvent(mapped);
                mapped.recycle();
            }
        } else {
            for (int i = 0; i < count; i++) {
                mTempPointerProperties[i].clear();
                mTempPointerProperties[i].id = event.getPointerId(i);
                mTempPointerProperties[i].toolType = event.getToolType(i);
                mTempPointerCoords[i].clear();
                mTempPointerCoords[i].x = event.getX(i) + leftAndRight[0];
                mTempPointerCoords[i].y = event.getY(i) + leftAndRight[1];
                mTempPointerCoords[i].pressure = event.getPressure(i);
            }
            MotionEvent mapped = MotionEvent.obtain(event.getDownTime(), event.getEventTime(), action, count,
                    mTempPointerProperties, mTempPointerCoords, event.getMetaState(), event.getButtonState(),
                    event.getXPrecision(), event.getYPrecision(), event.getDeviceId(), event.getEdgeFlags(),
                    event.getSource(), event.getFlags());
            target.onTouchEvent(mapped);
            mapped.recycle();
        }
    }

    private void reDispatchTouchEventWhileOutside(View target, MotionEvent last, MotionEvent current) {
        float[] leftAndRight = mapLeftAndRight(target);
        int count = last.getPointerCount();
        if (count > 1) {
            for (int i = count - 1; i >= 1; i--) {
                for (int j = 0; j <= i; j++) {
                    mTempPointerProperties[j].clear();
                    mTempPointerProperties[j].id = last.getPointerId(j);
                    mTempPointerProperties[j].toolType = last.getToolType(j);
                    mTempPointerCoords[j].clear();
                    mTempPointerCoords[i].x = last.getX(i) + leftAndRight[0];
                    mTempPointerCoords[i].y = last.getY(i) + leftAndRight[1];
                    mTempPointerCoords[i].pressure = last.getPressure(i);
                }
                MotionEvent mapped = MotionEvent.obtain(current.getDownTime(), current.getEventTime(),
                        i << MotionEvent.ACTION_POINTER_INDEX_SHIFT | MotionEvent.ACTION_POINTER_UP,
                        i + 1, mTempPointerProperties, mTempPointerCoords, last.getMetaState(),
                        last.getButtonState(), last.getXPrecision(), last.getYPrecision(), last.getDeviceId(),
                        last.getEdgeFlags(), last.getSource(), last.getFlags());
                target.onTouchEvent(mapped);
                mapped.recycle();
            }
        }
        mTempPointerProperties[0].clear();
        mTempPointerProperties[0].id = last.getPointerId(0);
        mTempPointerProperties[0].toolType = last.getToolType(0);
        mTempPointerCoords[0].clear();
        mTempPointerCoords[0].x = last.getX(0) + leftAndRight[0];
        mTempPointerCoords[0].y = last.getY(0) + leftAndRight[1];
        mTempPointerCoords[0].pressure = last.getPressure(0);
        MotionEvent mapped = MotionEvent.obtain(current.getDownTime(), current.getEventTime(), MotionEvent.ACTION_CANCEL, 1,
                mTempPointerProperties, mTempPointerCoords, last.getMetaState(), last.getButtonState(),
                last.getXPrecision(), last.getYPrecision(), last.getDeviceId(), last.getEdgeFlags(),
                last.getSource(), last.getFlags());
        target.onTouchEvent(mapped);
        mapped.recycle();
    }

    protected View ensureTargetView(View target, float x, float y) {
        if (target.getVisibility() != VISIBLE || target.getAnimation() != null) {
            return null;
        }
        if (mRedispatchInnerTargetTag != null && mRedispatchInnerTargetTag.equals(target.getTag())) {
            return target;
        }
        if (target instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) target;
            final int count = group.getChildCount();
            for (int i = count - 1; i >= 0; i--) {
                View child = group.getChildAt(i);
                if (isTransformedTouchPointInView(x, y, group, child)) {
                    View view = ensureTargetView(child, x + mCachedFloatPoint[0], y + mCachedFloatPoint[1]);
                    if (view != null) {
                        return view;
                    }
                }
            }
        }
        return null;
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

}
