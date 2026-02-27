package com.bicv.carlink.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Interpolator;
import android.webkit.WebView;
import android.widget.AbsListView;
import android.widget.FrameLayout;
import android.widget.OverScroller;
import android.widget.ScrollView;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ScrollingView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.bicv.carlink.R;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UCarDrawerLayout extends FrameLayout {
    private static final String TAG = "UCarDrawerLayout";
    public static final int INVALID_POINTER = -1;
    private static final int DRAG_THRESHOLD_TIME = 300;
    private static final int BASE_SETTLE_DURATION = 200; // ms
    private static final int MAX_SETTLE_DURATION = 500; // ms
    private static final float DRAG_MENU_DRAG_LEFT_PERCENT_THRESHOLD = .25f;
    private static final Interpolator sInterpolator = t -> {
        t -= 1.0f;
        return t * t * t * t * t + 1.0f;
    };

    @IntDef({STATE_IDLE, STATE_DRAGGING, STATE_SETTLING})
    @Retention(RetentionPolicy.SOURCE)
    private @interface DragState {
    }

    @IntDef({STATE_OPENED, STATE_OPENING, STATE_CLOSED})
    @Retention(RetentionPolicy.SOURCE)
    private @interface DrawerState {
    }

    public static final int STATE_IDLE = 0;
    public static final int STATE_DRAGGING = 1;
    public static final int STATE_SETTLING = 2;
    public static final int STATE_OPENED = 0;
    public static final int STATE_OPENING = 1;
    public static final int STATE_CLOSED = 2;
    private final int mDrawerId;
    private final int mMenuDragLeftThreshold;
    private final List<View> mCachedViews = new ArrayList<>();
    private final OverScroller mScroller;
    private final float mMaxVelocity;
    private final float mMinVelocity;
    private final int mTouchSlop;
    private VelocityTracker mVelocityTracker;
    private int mTouchPointerId;
    private long mDownTime;
    private float[] mInitialMotionX;
    private float[] mInitialMotionY;
    private float[] mLastMotionX;
    private float[] mLastMotionY;
    private int mPointersDown;
    private boolean mPreventForAnotherDirection;
    private boolean mDealAnotherDirectionMove;
    private boolean mSendCancelEvent;
    private boolean mDrawerInterceptTouch;
    @DragState
    private int mDragState = STATE_IDLE;
    @DrawerState
    private int mDrawerState = STATE_CLOSED;
    private View mCapturedView;
    private View mDispatchEventView;
    private final Runnable mSetIdleRunnable = () -> setDragState(STATE_IDLE);

    public UCarDrawerLayout(@NonNull Context context) {
        this(context, null);
    }

    public UCarDrawerLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public UCarDrawerLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public UCarDrawerLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray arr = context.obtainStyledAttributes(attrs, R.styleable.UCarDrawerLayout, defStyleAttr, 0);
        if (arr != null) {
            try {
                mDrawerId = arr.getResourceId(R.styleable.UCarDrawerLayout_udl_drawerId, -1);
                mDrawerInterceptTouch = arr.getBoolean(R.styleable.UCarDrawerLayout_udl_drawerInterceptTouch, true);
            } finally {
                arr.recycle();
            }
        } else {
            mDrawerId = -1;
        }
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        final DisplayMetrics metrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getRealMetrics(metrics);
        mMenuDragLeftThreshold = (int) (metrics.widthPixels * DRAG_MENU_DRAG_LEFT_PERCENT_THRESHOLD);
        final ViewConfiguration vc = ViewConfiguration.get(context);
        mTouchSlop = vc.getScaledTouchSlop();
        mMaxVelocity = vc.getScaledMaximumFlingVelocity();
        mMinVelocity = vc.getScaledMinimumFlingVelocity();
        mScroller = new OverScroller(context, sInterpolator);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int count = getChildCount();
        if (count == 0) {
            return;
        }
        int maxHeight = 0;
        int maxWidth = 0;
        int childState = 0;
        mCachedViews.clear();
        final boolean measureMatchParentChildren =
                MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.EXACTLY
                        || MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY;
        for (int i = 0; i < count; i++) {
            final View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            final LayoutParams lp = (LayoutParams) child.getLayoutParams();
            measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0);
            if (measureMatchParentChildren
                    && (lp.width == LayoutParams.MATCH_PARENT
                    || lp.height == LayoutParams.MATCH_PARENT)) {
                mCachedViews.add(child);
            } else if (lp.widthPercent != -1) {
                mCachedViews.add(child);
            }
            maxWidth = Math.max(maxWidth, child.getMeasuredWidth() + lp.leftMargin + lp.rightMargin);
            maxHeight = Math.max(maxHeight, child.getMeasuredHeight() + lp.topMargin + lp.bottomMargin);
            childState = combineMeasuredStates(childState, child.getMeasuredState());
        }
        maxWidth += getPaddingLeft() + getPaddingRight();
        maxHeight += getPaddingTop() + getPaddingBottom();
        maxHeight = Math.max(maxHeight, getSuggestedMinimumHeight());
        maxWidth = Math.max(maxWidth, getSuggestedMinimumWidth());
        setMeasuredDimension(resolveSizeAndState(maxWidth, widthMeasureSpec, childState),
                resolveSizeAndState(maxHeight, heightMeasureSpec, childState << MEASURED_HEIGHT_STATE_SHIFT));
        for (int i = 0; i < mCachedViews.size(); i++) {
            final View child = mCachedViews.get(i);
            final LayoutParams lp = (LayoutParams) child.getLayoutParams();
            measureChild(child, lp, widthMeasureSpec, heightMeasureSpec);
        }
    }

    private void measureChild(View child, LayoutParams lp, int widthMeasureSpec, int heightMeasureSpec) {
        int widthSpec;
        int heightSpec;
        if (lp.widthPercent != -1) {
            final int width = (int) (Math.max(0, getMeasuredWidth() - getPaddingLeft() - getPaddingRight() - lp.leftMargin - lp.rightMargin) * lp.widthPercent);
            widthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
        } else {
            if (lp.width == LayoutParams.MATCH_PARENT) {
                final int width = Math.max(0, getMeasuredWidth() - getPaddingLeft() - getPaddingRight() - lp.leftMargin - lp.rightMargin);
                widthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
            } else {
                widthSpec = getChildMeasureSpec(widthMeasureSpec, getPaddingLeft() + getPaddingRight() + lp.leftMargin + lp.rightMargin, lp.width);
            }
        }
        if (lp.height == LayoutParams.MATCH_PARENT) {
            final int height = Math.max(0, getMeasuredHeight() - getPaddingTop() - getPaddingBottom() - lp.topMargin - lp.bottomMargin);
            heightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        } else {
            heightSpec = getChildMeasureSpec(heightMeasureSpec, getPaddingTop() + getPaddingBottom() + lp.topMargin + lp.bottomMargin, lp.height);
        }
        child.measure(widthSpec, heightSpec);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        final int count = getChildCount();
        final int parentLeft = getPaddingLeft();
        final int parentRight = right - left - getPaddingRight();
        final int parentTop = getPaddingTop();
        final int parentBottom = bottom - top - getPaddingBottom();
        for (int i = 0; i < count; i++) {
            final View child = getChildAt(i);
            final LayoutParams lp = (LayoutParams) child.getLayoutParams();
            if (child.getVisibility() != GONE) {
                if (!isDrawerView(child)) {
                    final int width = child.getMeasuredWidth();
                    final int height = child.getMeasuredHeight();
                    int childLeft;
                    int childTop;
                    int gravity = lp.gravity;
                    if (gravity == -1) {
                        gravity = Gravity.TOP | Gravity.START;
                    }
                    final int layoutDirection = getLayoutDirection();
                    final int absoluteGravity = Gravity.getAbsoluteGravity(gravity, layoutDirection);
                    final int verticalGravity = gravity & Gravity.VERTICAL_GRAVITY_MASK;
                    switch (absoluteGravity & Gravity.HORIZONTAL_GRAVITY_MASK) {
                        case Gravity.CENTER_HORIZONTAL:
                            childLeft = parentLeft + (parentRight - parentLeft - width) / 2 +
                                    lp.leftMargin - lp.rightMargin;
                            break;
                        case Gravity.RIGHT:
                            childLeft = parentRight - width - lp.rightMargin;
                            break;
                        case Gravity.LEFT:
                        default:
                            childLeft = parentLeft + lp.leftMargin;
                    }
                    switch (verticalGravity) {
                        case Gravity.CENTER_VERTICAL:
                            childTop = parentTop + (parentBottom - parentTop - height) / 2 +
                                    lp.topMargin - lp.bottomMargin;
                            break;
                        case Gravity.BOTTOM:
                            childTop = parentBottom - height - lp.bottomMargin;
                            break;
                        default:
                            childTop = parentTop + lp.topMargin;
                    }
                    child.layout(childLeft, childTop, childLeft + width, childTop + height);
                } else {
                    final int width = child.getMeasuredWidth();
                    final int height = child.getMeasuredHeight();
                    final int childLeft = -width + (int) (width * lp.onScreenLeft);
                    final float newOffset = (float) (width + childLeft) / width;
                    child.layout(childLeft, parentTop + lp.topMargin, childLeft + width,
                            parentTop + lp.topMargin + height);
                    final boolean changeOffset = (newOffset - lp.onScreenLeft) != 0;
                    if (changeOffset) {
                        setViewScreenLeft(child, newOffset);
                    }
                }
            }
        }
    }

    public void addView(View child, int index, ViewGroup.LayoutParams params) {
        if (params == null) {
            params = generateDefaultLayoutParams();
        } else {
            params = generateLayoutParams(params);
        }
        super.addView(child, index, params);
    }

    @Override
    protected FrameLayout.LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams lp) {
        return lp instanceof LayoutParams;
    }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams lp) {
        if (lp instanceof LayoutParams) {
            return lp;
        } else if (lp instanceof MarginLayoutParams) {
            return new LayoutParams((MarginLayoutParams) lp);
        } else {
            return new LayoutParams(lp);
        }
    }

    @Override
    public FrameLayout.LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }

    public void openDrawer() {
        openDrawer(true);
    }

    public void openDrawer(boolean animate) {
        View drawerView = findDrawer();
        if (drawerView == null) {
            throw new IllegalArgumentException("Drawer view is can not be null");
        }
        openDrawer(drawerView, true);
    }

    public void openDrawer(View drawerView, boolean animate) {
        if (animate) {
            mCapturedView = drawerView;
            mTouchPointerId = INVALID_POINTER;
            boolean continueSliding = forceSettleCapturedViewAt(drawerView, drawerView.getWidth(), drawerView.getTop(), 0, 0);
            if (!continueSliding && mDragState == STATE_IDLE && mCapturedView != null) {
                mCapturedView = null;
            }
        } else {
            moveDrawerToOffset(drawerView, 1f);
            updateDrawerState(drawerView);
        }
        invalidate();
    }

    public void closeDrawer() {
        closeDrawer(true);
    }

    public void closeDrawer(boolean animate) {
        View drawerView = findDrawer();
        if (drawerView == null) {
            throw new IllegalArgumentException("Drawer view is can not be null");
        }
        closeDrawer(drawerView, true);
    }

    private void closeDrawer(@NonNull View drawerView, boolean animate) {
        if (animate) {
            mCapturedView = drawerView;
            mTouchPointerId = INVALID_POINTER;
            boolean continueSliding = forceSettleCapturedViewAt(drawerView, -drawerView.getWidth(), drawerView.getTop(), 0, 0);
            if (!continueSliding && mDragState == STATE_IDLE && mCapturedView != null) {
                mCapturedView = null;
            }
        } else {
            moveDrawerToOffset(drawerView, 0);
            updateDrawerState(drawerView);
        }
        invalidate();
    }

    void moveDrawerToOffset(View drawerView, float slideOffset) {
        final float oldOffset = getDrawerViewLeftOffset(drawerView);
        final int width = drawerView.getWidth();
        final int oldPos = (int) (width * oldOffset);
        final int newPos = (int) (width * slideOffset);
        final int dx = newPos - oldPos;
        ViewCompat.offsetLeftAndRight(drawerView, dx);
        setViewScreenLeft(drawerView, slideOffset);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (mDrawerId == -1) return super.dispatchTouchEvent(ev);
        final int action = ev.getActionMasked();
        final int actionIndex = ev.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN) {
            cancel();
        }
        if (mVelocityTracker == null) {
            mVelocityTracker = VelocityTracker.obtain();
        }
        mVelocityTracker.addMovement(ev);
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                final float x = ev.getX();
                final float y = ev.getY();
                int pointerId = ev.getPointerId(0);
                saveInitialMotion(x, y, pointerId);
                mDownTime = SystemClock.uptimeMillis();
                if (mDrawerState != STATE_CLOSED) {
                    View topView = findTopChildViewUnder(x, y);
                    if (isDrawerView(topView) && mDrawerInterceptTouch) {
                        mDispatchEventView = topView;
                    }
                }
                super.dispatchTouchEvent(ev);
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN: {
                final int pointerId = ev.getPointerId(actionIndex);
                final float x = ev.getX(actionIndex);
                final float y = ev.getY(actionIndex);
                saveInitialMotion(x, y, pointerId);
                return dispatchTouchEventSuper(ev);
            }
            case MotionEvent.ACTION_MOVE: {
                if (mPreventForAnotherDirection) {
                    return dispatchTouchEventSuper(ev);
                }
                if (!mDealAnotherDirectionMove) {
                    final int pointerCount = ev.getPointerCount();
                    for (int i = 0; i < pointerCount; i++) {
                        final int pointerId = ev.getPointerId(i);
                        if (isInvalidPointer(pointerId)) continue;
                        final float x = ev.getX(i);
                        final float y = ev.getY(i);
                        final float dx = x - mInitialMotionX[pointerId];
                        final float dy = y - mInitialMotionY[pointerId];
                        boolean moved = (Math.abs(dx) >= mTouchSlop || Math.abs(dy) >= mTouchSlop);
                        if (mDrawerState == STATE_CLOSED && SystemClock.uptimeMillis() - mDownTime < DRAG_THRESHOLD_TIME) {
                            if (moved) {
                                mPreventForAnotherDirection = true;
                                mDealAnotherDirectionMove = true;
                            }
                        }
                        if (mPreventForAnotherDirection) {
                            return dispatchTouchEventSuper(ev);
                        }
                        final View toCapture;
                        if (mDrawerState == STATE_CLOSED) {
                            if (x <= mMenuDragLeftThreshold) {
                                toCapture = findDrawer();
                            } else {
                                toCapture = findTopChildViewUnder(x, y);
                            }
                        } else if (mDrawerState == STATE_OPENING) {
                            toCapture = findDrawer();
                        } else {
                            toCapture = findTopChildViewUnder(x, y);
                        }
                        if (isDrawerView(toCapture)) {
                            if (Math.abs(dx) < mTouchSlop && Math.abs(dy) < mTouchSlop) {
                                mDealAnotherDirectionMove = false;
                                mPreventForAnotherDirection = false;
                            } else {
                                mDealAnotherDirectionMove = true;
                                if (mDrawerState == STATE_CLOSED) {
                                    mPreventForAnotherDirection = !(Math.abs(dx) >= mTouchSlop) || !(Math.abs(dx) > Math.abs(dy));
                                } else {
                                    if (moved) {
                                        mPreventForAnotherDirection = false;
                                        if (Math.abs(dy) > Math.abs(dx)) {
                                            View view = ensureScrollTargetView(toCapture, x, y, new float[2]);
                                            if (view != null) {
                                                mPreventForAnotherDirection = true;
                                            }
                                        }
                                    } else {
                                        mPreventForAnotherDirection = true;
                                    }
                                }
                            }
                            if (!mDealAnotherDirectionMove || mPreventForAnotherDirection) {
                                return dispatchTouchEventSuper(ev);
                            }
                            if (tryCaptureViewForDrag(toCapture, pointerId)) {
                                sendCancelEvent(ev);
                                saveLastMotion(ev);
                                return true;
                            }
                        } else {
                            closeDrawer();
                            mPreventForAnotherDirection = true;
                            mDealAnotherDirectionMove = true;
                            return dispatchTouchEventSuper(ev);
                        }
                    }
                }
                if (mDragState == STATE_DRAGGING) {
                    if (isInvalidPointer(mTouchPointerId)) break;
                    final int index = ev.findPointerIndex(mTouchPointerId);
                    final float x = ev.getX(index);
                    final int idx = (int) (x - mLastMotionX[mTouchPointerId]);
                    dragTo(mCapturedView.getLeft() + idx, idx);
                }
                saveLastMotion(ev);
                break;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                final int pointerId = ev.getPointerId(actionIndex);
                if (mDragState == STATE_DRAGGING && pointerId == mTouchPointerId) {
                    int newActivePointer = INVALID_POINTER;
                    final int pointerCount = ev.getPointerCount();
                    for (int i = 0; i < pointerCount; i++) {
                        final int id = ev.getPointerId(i);
                        if (id == mTouchPointerId) {
                            continue;
                        }
                        newActivePointer = id;
                    }
                    if (newActivePointer == INVALID_POINTER) {
                        releaseViewForPointerUp();
                    } else {
                        mTouchPointerId = newActivePointer;
                    }
                }
                clearMotionHistory(pointerId);
                break;
            }
            case MotionEvent.ACTION_UP: {
                if (mDragState == STATE_DRAGGING) {
                    releaseViewForPointerUp();
                } else if (mDrawerState != STATE_CLOSED) {
                    final int pointerId = ev.getPointerId(0);
                    if (!isInvalidPointer(pointerId)) {
                        final float x = ev.getX(0);
                        final float y = ev.getY(0);
                        View toCapture = findTopChildViewUnder(x, y);
                        if (!isDrawerView(toCapture)) {
                            closeDrawer();
                        }
                    }
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL: {
                if (mDragState == STATE_DRAGGING) {
                    dispatchViewReleased(0);
                }
                break;
            }
        }
        return dispatchTouchEventSuper(ev);
    }

    private boolean dispatchTouchEventSuper(MotionEvent ev) {
        boolean dispatched;
        if (mDrawerInterceptTouch && mDispatchEventView != null) {
            mDispatchEventView.dispatchTouchEvent(ev);
            dispatched = true;
        } else {
            dispatched = super.dispatchTouchEvent(ev);
        }
        if (ev.getActionMasked() == MotionEvent.ACTION_CANCEL
                || ev.getActionMasked() == MotionEvent.ACTION_UP) {
            mDispatchEventView = null;
            cancel();
        }
        return dispatched;
    }

    protected boolean isTransformedTouchPointInView(float x, float y, ViewGroup group, View child, float[] point) {
        if (child.getVisibility() != VISIBLE || child.getAnimation() != null) {
            return false;
        }
        point[0] = x;
        point[1] = y;
        transformPointToViewLocal(group, point, child);
        final boolean isInView = point[0] >= 0 && point[1] >= 0
                && point[0] < child.getWidth()
                && point[1] < child.getHeight();
        if (isInView) {
            point[0] = point[0] - x;
            point[1] = point[1] - y;
        }
        return isInView;
    }

    private void transformPointToViewLocal(ViewGroup group, float[] point, View child) {
        point[0] += group.getScrollX() - child.getLeft();
        point[1] += group.getScrollY() - child.getTop();
    }

    protected View ensureScrollTargetView(View target, float x, float y, float[] point) {
        if (target.getVisibility() != VISIBLE || target.getAnimation() != null) {
            return null;
        }
        if (isScrollingView(target)) {
            return target;
        }
        if (target instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) target;
            final int count = group.getChildCount();
            for (int i = count - 1; i >= 0; i--) {
                View child = group.getChildAt(i);
                if (isTransformedTouchPointInView(x, y, group, child, point)) {
                    View view = ensureScrollTargetView(child, x + point[0], y + point[1], point);
                    if (view != null) {
                        return view;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isScrollingView(View view) {
        if (view instanceof AbsListView || view instanceof ScrollView || view instanceof WebView) {
            return true;
        }
        if (view instanceof RecyclerView) {
            RecyclerView recyclerView = (RecyclerView) view;
            RecyclerView.LayoutManager manager = recyclerView.getLayoutManager();
            if (manager != null) {
                if (manager instanceof LinearLayoutManager) {
                    LinearLayoutManager linearManager = ((LinearLayoutManager) manager);
                    return linearManager.getOrientation() == RecyclerView.VERTICAL;
                } else if (manager instanceof StaggeredGridLayoutManager) {
                    StaggeredGridLayoutManager gridLayoutManager =
                            (StaggeredGridLayoutManager) manager;
                    return gridLayoutManager.getOrientation() == RecyclerView.VERTICAL;
                }
            }
            return true;
        } else {
            return view instanceof ScrollingView;
        }
    }

    private void releaseViewForPointerUp() {
        mVelocityTracker.computeCurrentVelocity(1000, mMaxVelocity);
        final float xvel = clampMag(mVelocityTracker.getXVelocity(mTouchPointerId),
                mMinVelocity, mMaxVelocity);
        dispatchViewReleased(xvel);
    }

    protected void sendCancelEvent(MotionEvent event) {
        if (mSendCancelEvent) return;
        final long now = SystemClock.uptimeMillis();
        final MotionEvent ev = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL,
                event.getX(), event.getY(), 0);
        ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        super.dispatchTouchEvent(ev);
        ev.recycle();
        mSendCancelEvent = true;
    }

    private void dragTo(int left, int dx) {
        int clampedX = left;
        final int oldLeft = mCapturedView.getLeft();
        if (dx != 0) {
            clampedX = Math.max(-mCapturedView.getWidth(), Math.min(left, 0));
            ViewCompat.offsetLeftAndRight(mCapturedView, clampedX - oldLeft);
        }
        if (dx != 0) {
            onViewPositionChanged(mCapturedView, clampedX);
        }
    }

    private void updateDrawerState(View activeDrawer) {
        if (activeDrawer != null) {
            final LayoutParams lp = (LayoutParams) activeDrawer.getLayoutParams();
            if (lp.onScreenLeft == 0) {
                mDrawerState = STATE_CLOSED;
            } else if (lp.onScreenLeft == 1) {
                mDrawerState = STATE_OPENED;
            } else {
                mDrawerState = STATE_OPENING;
            }
        }
    }

    public View findTopChildViewUnder(float x, float y) {
        final int childCount = getChildCount();
        for (int i = childCount - 1; i >= 0; i--) {
            final View child = getChildAt(i);
            if (x >= child.getLeft() && x < child.getRight()
                    && y >= child.getTop() && y < child.getBottom()) {
                return child;
            }
        }
        return null;
    }

    private boolean isDrawerView(View child) {
        return child != null && child.getId() == mDrawerId;
    }

    private void setViewScreenLeft(View drawerView, float slideOffset) {
        final LayoutParams lp = (LayoutParams) drawerView.getLayoutParams();
        if (slideOffset == lp.onScreenLeft) {
            return;
        }
        lp.onScreenLeft = slideOffset;
        updateDrawerState(drawerView);
    }

    @Override
    public void computeScroll() {
        boolean leftSettling = continueSettling(true);
        if (leftSettling) {
            ViewCompat.postInvalidateOnAnimation(this);
        }
    }

    private float getDrawerViewLeftOffset(View drawerView) {
        return ((LayoutParams) drawerView.getLayoutParams()).onScreenLeft;
    }

    private View findDrawer() {
        for (int i = 0; i < getChildCount(); i++) {
            if (getChildAt(i).getId() == mDrawerId) {
                return getChildAt(i);
            }
        }
        return null;
    }

    private void cancel() {
        mDealAnotherDirectionMove = false;
        mPreventForAnotherDirection = false;
        mSendCancelEvent = false;
        mTouchPointerId = INVALID_POINTER;
        clearMotionHistory();

        if (mVelocityTracker != null) {
            mVelocityTracker.recycle();
            mVelocityTracker = null;
        }
    }

    private boolean settleCapturedViewAt(View capturedView, int finalLeft, int finalTop) {
        return forceSettleCapturedViewAt(capturedView, finalLeft, finalTop,
                (int) mVelocityTracker.getXVelocity(mTouchPointerId),
                (int) mVelocityTracker.getYVelocity(mTouchPointerId));
    }

    private boolean forceSettleCapturedViewAt(View capturedView, int finalLeft, int finalTop, int xvel, int yvel) {
        final int startLeft = capturedView.getLeft();
        final int startTop = capturedView.getTop();
        final int dx = finalLeft - startLeft;
        final int dy = finalTop - startTop;
        if (dx == 0 && dy == 0) {
            mScroller.abortAnimation();
            setDragState(STATE_IDLE);
            return false;
        }
        final int duration = computeSettleDuration(capturedView, dx, dy, xvel, yvel);
        mScroller.startScroll(startLeft, startTop, dx, dy, duration);
        setDragState(STATE_SETTLING);
        return true;
    }

    private int computeSettleDuration(View child, int dx, int dy, int xvel, int yvel) {
        xvel = clampMag(xvel, (int) mMinVelocity, (int) mMaxVelocity);
        yvel = clampMag(yvel, (int) mMinVelocity, (int) mMaxVelocity);
        final int absDx = Math.abs(dx);
        final int absDy = Math.abs(dy);
        final int absXVel = Math.abs(xvel);
        final int absYVel = Math.abs(yvel);
        final int addedVel = absXVel + absYVel;
        final int addedDistance = absDx + absDy;
        final float weight = xvel != 0 ? (float) absXVel / addedVel : (float) absDx / addedDistance;
        int duration = computeAxisDuration(dx, xvel, getViewHorizontalDragRange(child));
        return (int) (duration * weight);
    }

    private int computeAxisDuration(int delta, int velocity, int motionRange) {
        if (delta == 0) {
            return 0;
        }
        final int width = getWidth();
        final int halfWidth = width / 2;
        final float distanceRatio = Math.min(1f, (float) Math.abs(delta) / width);
        final float distance = halfWidth + halfWidth
                * distanceInfluenceForSnapDuration(distanceRatio);
        int duration;
        velocity = Math.abs(velocity);
        if (velocity > 0) {
            duration = 4 * Math.round(1000 * Math.abs(distance / velocity));
        } else {
            final float range = (float) Math.abs(delta) / motionRange;
            duration = (int) ((range + 1) * BASE_SETTLE_DURATION);
        }
        return Math.min(duration, MAX_SETTLE_DURATION);
    }

    private int clampMag(int value, int absMin, int absMax) {
        final int absValue = Math.abs(value);
        if (absValue < absMin) return 0;
        if (absValue > absMax) return value > 0 ? absMax : -absMax;
        return value;
    }

    private float clampMag(float value, float absMin, float absMax) {
        final float absValue = Math.abs(value);
        if (absValue < absMin) return 0;
        if (absValue > absMax) return value > 0 ? absMax : -absMax;
        return value;
    }

    private float distanceInfluenceForSnapDuration(float f) {
        f -= 0.5f;
        f *= 0.3f * (float) Math.PI / 2.0f;
        return (float) Math.sin(f);
    }

    public boolean continueSettling(boolean deferCallbacks) {
        if (mDragState == STATE_SETTLING) {
            boolean keepGoing = mScroller.computeScrollOffset();
            final int x = mScroller.getCurrX();
            final int dx = x - mCapturedView.getLeft();
            if (dx != 0) {
                ViewCompat.offsetLeftAndRight(mCapturedView, dx);
            }
            if (dx != 0) {
                onViewPositionChanged(mCapturedView, x);
            }
            if (keepGoing && x == mScroller.getFinalX()) {
                mScroller.abortAnimation();
                keepGoing = false;
            }
            if (!keepGoing) {
                if (deferCallbacks) {
                    post(mSetIdleRunnable);
                } else {
                    setDragState(STATE_IDLE);
                }
            }
        }
        return mDragState == STATE_SETTLING;
    }

    void setDragState(int state) {
        removeCallbacks(mSetIdleRunnable);
        if (mDragState != state) {
            mDragState = state;
            if (mDragState == STATE_IDLE) {
                mCapturedView = null;
            }
            updateDrawerState(findDrawer());
        }
    }

    private void dispatchViewReleased(float xvel) {
        onViewReleased(mCapturedView, xvel);
        if (mDragState == STATE_DRAGGING) {
            setDragState(STATE_IDLE);
        }
    }

    private void clearMotionHistory() {
        if (mInitialMotionX == null) {
            return;
        }
        Arrays.fill(mInitialMotionX, 0);
        Arrays.fill(mInitialMotionY, 0);
        Arrays.fill(mLastMotionX, 0);
        Arrays.fill(mLastMotionY, 0);
        mPointersDown = 0;
    }

    private void clearMotionHistory(int pointerId) {
        if (mInitialMotionX == null || isInvalidPointer(pointerId)) {
            return;
        }
        mInitialMotionX[pointerId] = 0;
        mInitialMotionY[pointerId] = 0;
        mLastMotionX[pointerId] = 0;
        mLastMotionY[pointerId] = 0;
        mPointersDown &= ~(1 << pointerId);
    }

    private void ensureMotionHistorySizeForId(int pointerId) {
        if (mInitialMotionX == null || mInitialMotionX.length <= pointerId) {
            float[] imx = new float[pointerId + 1];
            float[] imy = new float[pointerId + 1];
            float[] lmx = new float[pointerId + 1];
            float[] lmy = new float[pointerId + 1];
            if (mInitialMotionX != null) {
                System.arraycopy(mInitialMotionX, 0, imx, 0, mInitialMotionX.length);
                System.arraycopy(mInitialMotionY, 0, imy, 0, mInitialMotionY.length);
                System.arraycopy(mLastMotionX, 0, lmx, 0, mLastMotionX.length);
                System.arraycopy(mLastMotionY, 0, lmy, 0, mLastMotionY.length);
            }

            mInitialMotionX = imx;
            mInitialMotionY = imy;
            mLastMotionX = lmx;
            mLastMotionY = lmy;
        }
    }

    private void saveInitialMotion(float x, float y, int pointerId) {
        ensureMotionHistorySizeForId(pointerId);
        mInitialMotionX[pointerId] = mLastMotionX[pointerId] = x;
        mInitialMotionY[pointerId] = mLastMotionY[pointerId] = y;
        mPointersDown |= 1 << pointerId;
    }

    private void saveLastMotion(MotionEvent ev) {
        final int pointerCount = ev.getPointerCount();
        for (int i = 0; i < pointerCount; i++) {
            final int pointerId = ev.getPointerId(i);
            // If pointer is invalid then skip saving on ACTION_MOVE.
            if (isInvalidPointer(pointerId)) {
                continue;
            }
            final float x = ev.getX(i);
            final float y = ev.getY(i);
            mLastMotionX[pointerId] = x;
            mLastMotionY[pointerId] = y;
        }
    }

    private boolean isInvalidPointer(int pointerId) {
        return (mPointersDown & 1 << pointerId) == 0;
    }

    boolean tryCaptureViewForDrag(View toCapture, int pointerId) {
        if (toCapture == mCapturedView && mTouchPointerId == pointerId) {
            return true;
        }
        if (isDrawerView(toCapture)) {
            mTouchPointerId = pointerId;
            mCapturedView = toCapture;
            setDragState(STATE_DRAGGING);
            return true;
        }
        return false;
    }

    public void onViewPositionChanged(View changedView, int left) {
        float offsetLeft;
        final int childWidth = changedView.getWidth();
        offsetLeft = (float) (childWidth + left) / childWidth;
        setViewScreenLeft(changedView, offsetLeft);
        updateDrawerState(changedView);
        invalidate();
    }

    public void onViewReleased(View releasedChild, float xvel) {
        final float offset = getDrawerViewLeftOffset(releasedChild);
        final int childWidth = releasedChild.getWidth();
        int left = xvel > 0 || (xvel == 0 && offset > 0.5f) ? 0 : -childWidth;
        settleCapturedViewAt(releasedChild, left, releasedChild.getTop());
        invalidate();
    }

    public int getViewHorizontalDragRange(View child) {
        return isDrawerView(child) ? child.getWidth() : 0;
    }

    public static class LayoutParams extends FrameLayout.LayoutParams {
        float onScreenLeft;
        float widthPercent;

        public LayoutParams(Context c, AttributeSet attrs) {
            super(c, attrs);
            final TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.UCarDrawerLayout_Layout);
            widthPercent = a.getFloat(R.styleable.UCarDrawerLayout_Layout_udl_widthPercent, -1);
            a.recycle();
        }

        public LayoutParams(int width, int height) {
            super(width, height);
        }

        public LayoutParams(ViewGroup.LayoutParams source) {
            super(source);
        }

        public LayoutParams(MarginLayoutParams source) {
            super(source);
        }
    }

}
