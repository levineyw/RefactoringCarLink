package com.bicv.carlink.app.floating;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.Size;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewPropertyAnimator;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.OverScroller;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ucar.vehiclesdk.ISurfaceView;
import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.R;
import com.bicv.carlink.UCarConstants;
import com.bicv.carlink.app.floating.adapter.SelectAdapter;
import com.bicv.carlink.app.floating.bean.SelectInfo;
import com.bicv.carlink.util.BlurUtil;
import com.bicv.carlink.util.WindowUtil;
import com.bicv.carlink.widget.TouchEventReDispatcherCardView;
import com.bicv.carlink.widget.UCarDragFrameLayout;

import java.util.List;
import java.util.function.Consumer;

public class UCarFloatingWindow {
    public static final Drawable BLACK_DRAWABLE = new ColorDrawable(Color.BLACK);
    private static final String TAG = "UCarFloatingWindow";
    private static final int MODE_INVALID = -1;
    private static final int ANIMATION_DURATION = 300;
    private static final int TRANSITION_HIDE_ANIMATION_DURATION = 500;
    private static final int BLUR_RADIUS = 35;
    // 边缘自动对齐所对应系统滑动距离的倍数
    private static final float DOCK_TOUCH_SLOP_FACTOR = 3f;
    private static final float MAX_SURFACE_SCREENSHOT_SIZE = 192f;
    private static final float LANDSCAPE_WINDOW_SCALE_FACTOR = .65f;
    private static final float EDGE_BUTTON_MARGIN_FACTOR_IN_BUTTON_MARGIN = 0.61f;
    private static final float MODE_CARD_TOP_MARGIN_FACTOR_IN_BUTTON_SIZE = 0.1f;
    private static final float DOWN_ARROW_WIDTH_FACTOR_IN_BUTTON_SIZE = 0.57f;
    private static final float DRAG_BAR_WIDTH_FACTOR_IN_ACTION_BAR_HEIGHT = 0.6f;
    private static final float DRAG_BAR_TOP_MARGIN_FACTOR_IN_DRAG_BAR_HEIGHT = 1.3f;
    private static final String PROPERTY_X = "x";
    private static final String PROPERTY_Y = "y";
    private static final String PROPERTY_WIDTH = "w";
    private static final String PROPERTY_HEIGHT = "h";
    private static final String PROPERTY_ALPHA = "a";
    private static final int DEFAULT_ELEVATION = 25;
    private static final int DEFAULT_MAX_ELEVATION = 30;
    private static final int MIN_VELOCITY = 200;
    private static final Interpolator sFlingInterpolator = new DecelerateInterpolator(2.8f);
    private static final Interpolator sWindowInterpolator = new AccelerateDecelerateInterpolator();
    private static final Interpolator sTransitionInterpolator = new AccelerateInterpolator(1.5f);
    private final DisplayMetrics mDisplayMetrics = new DisplayMetrics();
    private final WindowManager mWindowManager;
    private final LayoutInflater mLayoutInflater;
    private final ISurfaceView mSurfaceView;
    private final View.OnClickListener mOnClickListener;
    private final Consumer<Bitmap> mFullScreenConsumer;
    private final Consumer<Runnable> mShowSurfaceConsumer;
    private final Consumer<Boolean> mShowCapsuleConsumer;
    private final Consumer<Integer> mModeSwitchConsumer;
    private final int mTouchSlop;
    private final int mFloatingWindowRadius;
    private final int mFloatingWindowBorderWidth;
    private int mDragBarHeight;
    private int mActionBarHeight;
    private int mActionButtonSize;
    private int mActionButtonMargin;
    private TouchEventReDispatcherCardView mWindowContainer;
    private WindowManager.LayoutParams mWindowLayoutParams;
    private UCarCommon.DisplayMode mDisplayMode;
    private int mHorizontalSystemUISize;
    private int mVerticalSystemUISize;
    private int mExpectedDisplayWidth;
    private int mExpectedDisplayHeight;
    private boolean mIsAllowedSwitchMode = false;
    private ValueAnimator mAnimator;
    private ValueAnimator mFlingAnimator;
    private WindowState mCurrentState = WindowState.NONE;
    private final OverScroller mOverScroller;
    /**
     * 切换到最小态之前的最后一帧drawable
     */
    private Drawable mBeForeMinimizeDrawable;
    private List<SelectInfo> mModeList;
    private int mSelectModeId = MODE_INVALID;
    private ViewPropertyAnimator transitionAnimate;

    private final View.OnClickListener mInnerOnClickListener = v -> {
        if (isShowModeSelect()) {
            hideModeSelect();
        }
        if (getOnClickListener() != null) {
            getOnClickListener().onClick(v);
        }
    };

    private enum WindowState {
        NONE,
        // 小浮窗
        SMALL_WINDOW,
        // 小浮窗对其边缘撑满高度
        SMALL_WINDOW_DOCK,
        // 小浮窗显示在可见区域外部
        SMALL_WINDOW_OUT_OF_SCREEN,
        // 动画过渡到全屏的状态，此状态下没有浮窗的Window在窗口树里
        PENDING_FULL_SCREEN,
    }

    public UCarFloatingWindow(Context context,
                              WindowManager windowManager,
                              LayoutInflater layoutInflater,
                              ISurfaceView surfaceView,
                              View.OnClickListener onClickListener,
                              Consumer<Bitmap> fullScreenConsumer,
                              Consumer<Runnable> showSurfaceConsumer,
                              Consumer<Boolean> showCapsuleConsumer,
                              Consumer<Integer> modeSwitchConsumer
    ) {
        mFloatingWindowBorderWidth = context.getResources().getDimensionPixelSize(R.dimen.floating_window_border_width);
        mFloatingWindowRadius = context.getResources().getDimensionPixelSize(R.dimen.floating_window_radius) + mFloatingWindowBorderWidth / 2;
        mWindowManager = windowManager;
        mLayoutInflater = layoutInflater;
        mSurfaceView = surfaceView;
        mOnClickListener = onClickListener;
        mFullScreenConsumer = fullScreenConsumer;
        mShowSurfaceConsumer = showSurfaceConsumer;
        mShowCapsuleConsumer = showCapsuleConsumer;
        mModeSwitchConsumer = modeSwitchConsumer;
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        mOverScroller = new OverScroller(context);
    }

    public void setParams(int horizontalSystemUISize,
                          int verticalSystemUISize,
                          int dragBarHeight,
                          int actionBarHeight,
                          int actionButtonSize,
                          int actionButtonMargin) {
        mHorizontalSystemUISize = horizontalSystemUISize;
        mVerticalSystemUISize = verticalSystemUISize;
        mDragBarHeight = dragBarHeight;
        mActionBarHeight = actionBarHeight;
        mActionButtonSize = actionButtonSize;
        mActionButtonMargin = actionButtonMargin;
    }

    public void setModeList(List<SelectInfo> modeList, int defaultSelectId) {
        this.mModeList = modeList;
        this.mSelectModeId = defaultSelectId;
    }

    private View.OnClickListener getOnClickListener() {
        return mOnClickListener;
    }

    public void removeSurfaceView(@Nullable ViewGroup viewGroup) {
        Log.d(TAG, "removeSurfaceView");
        if (viewGroup == null) return;
        ViewParent parent = mSurfaceView.getView().getParent();
        if (parent instanceof ViewGroup && parent == viewGroup) {
            ViewGroup group = (ViewGroup) parent;
            group.removeView(mSurfaceView.getView());
        }
    }

    void removeFloatingWindow(boolean forceState) {
        Log.d(TAG, "removeFloatingWindow");
        cancelAnimator();
        cancelFlingAnimator();
        if (isShowing()) {
            mWindowManager.removeView(mWindowContainer);
            removeSurfaceView(mWindowContainer.findViewById(R.id.fl_surface_container));
            mWindowContainer = null;
        }
        if (forceState || mCurrentState != WindowState.PENDING_FULL_SCREEN) {
            mCurrentState = WindowState.NONE;
        }
    }

    Drawable makeTransitionDrawable() {
        Log.d(TAG, "makeTransitionDrawable");
        Drawable drawable = null;
        if (mSurfaceView.getView().isAttachedToWindow()) {
            Bitmap bitmap = mSurfaceView.getSurfaceProvider().takeScreenshot(MAX_SURFACE_SCREENSHOT_SIZE
                    / Math.max(mSurfaceView.getHeight(), mSurfaceView.getWidth()));
            bitmap = BlurUtil.stack(bitmap, BLUR_RADIUS);
            if (bitmap != null) {
                drawable = new BitmapDrawable(mSurfaceView.getView().getResources(), bitmap);
            }
        }

        if (drawable == null) {
            if (mBeForeMinimizeDrawable != null) {
                drawable = mBeForeMinimizeDrawable;
            } else {
                drawable = BLACK_DRAWABLE;
            }
        }
        return drawable;
    }

    boolean isAnimating() {
        return mAnimator != null && (mAnimator.isRunning() || mAnimator.getCurrentPlayTime() > mAnimator.getTotalDuration());
    }

    void updateDockSideIfNeeded(boolean onRightEdge) {
        if (mWindowLayoutParams != null) {
            if (onRightEdge) {
                mWindowLayoutParams.x = mDisplayMetrics.widthPixels - mHorizontalSystemUISize + mWindowContainer.getPaddingLeft();
            } else {
                mWindowLayoutParams.x = -mWindowLayoutParams.width;
            }
        }
    }

    private Size getWindowSize(Size surfaceSize) {
        return new Size(surfaceSize.getWidth() + mWindowContainer.getPaddingLeft() + mWindowContainer.getPaddingRight() + mFloatingWindowBorderWidth * 2,
                surfaceSize.getHeight() + mActionBarHeight + mWindowContainer.getPaddingTop() + mWindowContainer.getPaddingBottom() + mFloatingWindowBorderWidth * 2);
    }

    private void setAlpha(float alpha, View... views) {
        for (View view : views) {
            view.setAlpha(alpha);
        }
    }

    void show(UCarCommon.DisplayMode displayMode, int expectedDisplayWidth, int expectedDisplayHeight, boolean isAllowedSwitchMode) {
        Log.d(TAG, "show: displayMode: " + displayMode
                + ", expectedDisplayWidth: " + expectedDisplayWidth
                + ", expectedDisplayHeight: " + expectedDisplayHeight
                + ", mCurrentState: " + mCurrentState);
        boolean isExpectDisplaySizeChanged = mExpectedDisplayWidth != expectedDisplayWidth
                || mExpectedDisplayHeight != expectedDisplayHeight;
        mExpectedDisplayWidth = expectedDisplayWidth;
        mExpectedDisplayHeight = expectedDisplayHeight;
        mIsAllowedSwitchMode = isAllowedSwitchMode;
        hideLoading();
        if (isShowing() && (mCurrentState == WindowState.SMALL_WINDOW
                || mCurrentState == WindowState.SMALL_WINDOW_DOCK)
                && mDisplayMode == displayMode
                && !isExpectDisplaySizeChanged) {
            updateViewIfNeeded();
            Log.w(TAG, "ignored show event");
            if (!isAnimating()) {
                UCarFloatingWindowManager.getInstance().onAnimationEnd();
            }
            return;
        }
        cancelFlingAnimator();
        mDisplayMode = displayMode;
        if (mCurrentState != WindowState.NONE) {
            createViewIfNeeded();
            View transition = mWindowContainer.findViewById(R.id.v_transition);
            showTransition(transition);
            final WindowState lastState = mCurrentState;
            if (lastState == WindowState.PENDING_FULL_SCREEN) {
                makeFullScreenPlaceholder(true);
                if (mDisplayMode.isFullScreen()) {
                    mWindowLayoutParams.x = mDisplayMetrics.widthPixels;
                    mWindowLayoutParams.y = 0;
                }
            }
            mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
            int lastRotation = mWindowManager.getDefaultDisplay().getRotation();
            Size size;
            if (mDisplayMode == UCarCommon.DisplayMode.PORTRAIT_WINDOW) {
                size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(false,
                        mExpectedDisplayWidth, mExpectedDisplayHeight,
                        mDisplayMetrics, mHorizontalSystemUISize,
                        mVerticalSystemUISize + mActionBarHeight);
            } else if (mDisplayMode == UCarCommon.DisplayMode.LANDSCAPE_WINDOW) {
                size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(true,
                        mExpectedDisplayWidth, mExpectedDisplayHeight,
                        (int) (Math.max(mDisplayMetrics.widthPixels, mDisplayMetrics.heightPixels) * LANDSCAPE_WINDOW_SCALE_FACTOR) - mHorizontalSystemUISize + mActionBarHeight
                        , (int) (Math.min(mDisplayMetrics.widthPixels, mDisplayMetrics.heightPixels) * LANDSCAPE_WINDOW_SCALE_FACTOR) - mVerticalSystemUISize);
            } else {
                size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(true,
                        mExpectedDisplayWidth, mExpectedDisplayHeight,
                        mDisplayMetrics, mHorizontalSystemUISize,
                        mVerticalSystemUISize + mActionBarHeight);
            }
            FrameLayout surfaceContainer = mWindowContainer.findViewById(R.id.fl_surface_container);
            UCarFloatingWindowManager.addSurfaceView(mSurfaceView, surfaceContainer);
            mSurfaceView.onPause();
            mSurfaceView.getView().setVisibility(View.GONE);
            View barContainer = mWindowContainer.findViewById(R.id.cstl_surface_bar_container);
            View windowBorderView = mWindowContainer.findViewById(R.id.view_window_border);
            if (lastState == WindowState.PENDING_FULL_SCREEN && mDisplayMode.isWindow()) {
                setAlpha(0, barContainer, windowBorderView);
            } else {
                setAlpha(1, barContainer, windowBorderView);
            }
            setSurfaceContainerSize(size);
            int x, y, width, height;
            if (mDisplayMode.isWindow()) {
                Size windowSize = getWindowSize(size);
                width = windowSize.getWidth();
                height = windowSize.getHeight();
                int offset = 0;
                // 如果是从最小化返回的，则判断下是否是从左侧返回，如果是则不移动到正中心，避免再次最小化时移动到右侧
                if (lastState == WindowState.SMALL_WINDOW_OUT_OF_SCREEN
                        && mWindowLayoutParams.width != 0
                        && mWindowLayoutParams.x <= -mWindowLayoutParams.width) {
                    offset = 1;
                }
                x = (int) ((mDisplayMetrics.widthPixels - mHorizontalSystemUISize - width) / 2f) - offset;
                if (lastState != WindowState.SMALL_WINDOW_OUT_OF_SCREEN || mWindowLayoutParams.y <= 0) {
                    y = (int) ((mDisplayMetrics.heightPixels - mVerticalSystemUISize - mActionBarHeight - height) / 2f);
                } else {
                    y = mWindowLayoutParams.y;
                }
            } else {
                width = mDisplayMetrics.widthPixels - mHorizontalSystemUISize + mWindowContainer.getPaddingLeft() + mWindowContainer.getPaddingRight();
                height = mDisplayMetrics.heightPixels - mVerticalSystemUISize + mWindowContainer.getPaddingTop() + mWindowContainer.getPaddingBottom();
                x = -mWindowContainer.getPaddingLeft();
                y = -mWindowContainer.getPaddingTop();
            }
            WindowState targetState = mDisplayMode.isWindow() ? WindowState.SMALL_WINDOW : WindowState.PENDING_FULL_SCREEN;
            PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt(PROPERTY_X, mWindowLayoutParams.x, x);
            PropertyValuesHolder yHolder = PropertyValuesHolder.ofInt(PROPERTY_Y, mWindowLayoutParams.y, y);
            PropertyValuesHolder wHolder = PropertyValuesHolder.ofInt(PROPERTY_WIDTH, mWindowLayoutParams.width, width);
            PropertyValuesHolder hHolder = PropertyValuesHolder.ofInt(PROPERTY_HEIGHT, mWindowLayoutParams.height, height);
            PropertyValuesHolder aHolder = PropertyValuesHolder.ofFloat(PROPERTY_ALPHA, 0, 1f);
            mAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, yHolder, wHolder, hHolder, aHolder);
            mAnimator.addUpdateListener(animation -> {
                int xValue = (int) mAnimator.getAnimatedValue(PROPERTY_X);
                int yValue = (int) mAnimator.getAnimatedValue(PROPERTY_Y);
                int wValue = (int) mAnimator.getAnimatedValue(PROPERTY_WIDTH);
                int hValue = (int) mAnimator.getAnimatedValue(PROPERTY_HEIGHT);
                float aValue = (float) mAnimator.getAnimatedValue(PROPERTY_ALPHA);
                mWindowLayoutParams.x = xValue;
                mWindowLayoutParams.y = yValue;
                mWindowLayoutParams.width = wValue;
                mWindowLayoutParams.height = hValue;
                if (lastState == WindowState.PENDING_FULL_SCREEN && targetState == WindowState.SMALL_WINDOW) {
                    setAlpha(aValue, barContainer, windowBorderView);
                } else if (targetState == WindowState.PENDING_FULL_SCREEN) {
                    setAlpha(1 - aValue, barContainer, windowBorderView);
                } else {
                    setAlpha(1, barContainer, windowBorderView);
                }
                mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
            });
            mAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    Log.d(TAG, "onAnimationEnd: targetState: " + targetState);
                    mCurrentState = targetState;
                    mBeForeMinimizeDrawable = null;
                    if (mCurrentState == WindowState.PENDING_FULL_SCREEN) {
                        Drawable drawable = transition.getBackground();
                        if (drawable instanceof BitmapDrawable) {
                            BitmapDrawable bitmapDrawable = (BitmapDrawable) drawable;
                            if (bitmapDrawable.getBitmap() != null && !bitmapDrawable.getBitmap().isRecycled()) {
                                mFullScreenConsumer.accept(bitmapDrawable.getBitmap());
                                return;
                            }
                        }
                        mFullScreenConsumer.accept(null);
                    } else {
                        mSurfaceView.getView().setVisibility(View.VISIBLE);
                        mSurfaceView.onResume();
                        mShowSurfaceConsumer.accept(() -> hideTransition(transition));
                        int currentRotation = mWindowManager.getDefaultDisplay().getRotation();
                        if (lastRotation != currentRotation) {
                            handleRotationChanged();
                        }
                    }
                }
            });
            configAndStartAnimator();
        } else if (mDisplayMode.isWindow()) {
            showSmallWindow(false);
            UCarFloatingWindowManager.getInstance().onAnimationEnd();
        } else {
            mCurrentState = WindowState.PENDING_FULL_SCREEN;
            mFullScreenConsumer.accept(null);
        }
    }

    private void configAndStartAnimator() {
        mAnimator.setDuration(ANIMATION_DURATION);
        mAnimator.setInterpolator(sWindowInterpolator);
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                UCarFloatingWindowManager.getInstance().onAnimationStart();
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (mCurrentState != WindowState.PENDING_FULL_SCREEN) {
                    UCarFloatingWindowManager.getInstance().onAnimationEnd();
                }
            }
        });
        mAnimator.start();
    }

    private void detectWhenDragReleased() {
        Log.d(TAG, "detectWhenDragReleased");
        if (isShowing() && !isAnimating()) {
            mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
            if (mCurrentState == WindowState.SMALL_WINDOW &&
                    ((mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mWindowLayoutParams.x - mWindowLayoutParams.width + mWindowContainer.getPaddingRight()) < -mTouchSlop * DOCK_TOUCH_SLOP_FACTOR
                            || mWindowLayoutParams.x - mWindowContainer.getPaddingLeft() < -mTouchSlop * DOCK_TOUCH_SLOP_FACTOR)) {
                shrinkToCapsule(mExpectedDisplayWidth, mExpectedDisplayHeight);
            } else if (mDisplayMetrics.widthPixels > mDisplayMetrics.heightPixels
                    && mDisplayMode == UCarCommon.DisplayMode.PORTRAIT_WINDOW
                    && mCurrentState == WindowState.SMALL_WINDOW
                    && (Math.abs(mWindowLayoutParams.x - mWindowContainer.getPaddingLeft()) <= mTouchSlop * DOCK_TOUCH_SLOP_FACTOR ||
                    Math.abs(mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mWindowLayoutParams.x - mWindowLayoutParams.width + mWindowContainer.getPaddingRight())
                            <= mTouchSlop * DOCK_TOUCH_SLOP_FACTOR)
            ) {
                // 只在横屏车机上支持自动对齐靠边
                collapseSmallWindow(mDisplayMetrics, true);
            } else if (mCurrentState == WindowState.SMALL_WINDOW_DOCK) {
                collapseSmallWindow(mDisplayMetrics, false);
            } else if (mWindowLayoutParams.y < -mWindowContainer.getPaddingTop()
                    || mWindowLayoutParams.y > mDisplayMetrics.heightPixels - mVerticalSystemUISize - mWindowLayoutParams.height / 2f) {
                relayoutWhenYOutBounds(mDisplayMetrics);
            }
        }
    }

    private void relayoutWhenYOutBounds(DisplayMetrics metrics) {
        Log.d(TAG, "relayoutWhenYOutBounds");
        cancelFlingAnimator();
        int target = -mWindowContainer.getPaddingTop();
        mAnimator = ObjectAnimator.ofPropertyValuesHolder(PropertyValuesHolder.ofInt(PROPERTY_Y,
                mWindowLayoutParams.y, mWindowLayoutParams.y < target ? target
                        : metrics.heightPixels - mVerticalSystemUISize - mWindowLayoutParams.height / 2));
        mAnimator.addUpdateListener(animation -> {
            mWindowLayoutParams.y = (int) mAnimator.getAnimatedValue(PROPERTY_Y);
            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        });
        configAndStartAnimator();
    }

    private void cancelAnimator() {
        if (mAnimator != null) {
            mAnimator.removeAllListeners();
            mAnimator.cancel();
        }
    }

    private void cancelFlingAnimator() {
        if (mFlingAnimator != null) {
            mFlingAnimator.removeAllListeners();
            mFlingAnimator.cancel();
        }
    }

    void handleRotationChanged() {
        Log.d(TAG, "handleRotationChanged");
        if (isShowing() && !isAnimating()) {
            if (mCurrentState == WindowState.SMALL_WINDOW
                    || mCurrentState == WindowState.SMALL_WINDOW_DOCK) {
                handleRotationChanged(false);
            } else if (mCurrentState == WindowState.SMALL_WINDOW_OUT_OF_SCREEN) {
                handleRotationChanged(true);
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void createViewIfNeeded() {
        if (!isShowing()) {
            if (mWindowContainer == null) {
                Log.d(TAG, "createViewIfNeeded. create view");
                View view = mLayoutInflater.inflate(R.layout.layout_ucar_floating_surface, null, false);
                mWindowContainer = new TouchEventReDispatcherCardView(view.getContext());
                mWindowContainer.setRedispatchInnerTargetTag(UCarConstants.TAG_SURFACE_VIEW);
                mWindowContainer.setCardElevation(DEFAULT_ELEVATION);
                mWindowContainer.setMaxCardElevation(DEFAULT_MAX_ELEVATION);
                mWindowContainer.setRadius(mFloatingWindowRadius);
                mWindowContainer.setUseCompatPadding(true);
                UCarDragFrameLayout windowContainer = new UCarDragFrameLayout(view.getContext());
                UCarDragFrameLayout.LayoutParams layoutParams = new UCarDragFrameLayout
                        .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                windowContainer.setDragInnerTargetTag(mWindowContainer.getResources().getString(R.string.tag_drag_bar));
                windowContainer.setOnDragLayoutListener(new UCarDragFrameLayout.OnDragLayoutListener() {
                    @Override
                    public void onDragging(int offsetX, int offsetY) {
                        if (isShowing() && !isAnimating()) {
                            View dragBar = mWindowContainer.findViewById(R.id.v_surface_drag_top_bar);
                            dragBar.setSelected(true);
                            mWindowLayoutParams.x = mWindowLayoutParams.x + offsetX;
                            mWindowLayoutParams.y = mWindowLayoutParams.y + offsetY;
                            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
                        }
                    }

                    @Override
                    public void onReleased(float xVelocity, float yVelocity) {
                        Log.d(TAG, "onReleased. xVelocity: " + xVelocity + ", yVelocity: " + yVelocity);
                        if (isShowing() && !isAnimating()) {
                            View dragBar = mWindowContainer.findViewById(R.id.v_surface_drag_top_bar);
                            dragBar.setSelected(false);
                            if ((Math.abs(xVelocity) > MIN_VELOCITY || Math.abs(yVelocity) > MIN_VELOCITY)) {
                                startFlingAnimation((int) xVelocity, (int) yVelocity);
                            } else {
                                detectWhenDragReleased();
                            }
                        }
                    }
                });
                boolean isHideMode = mModeList == null || mModeList.isEmpty();

                CardView.LayoutParams containerLp = new CardView
                        .LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                mWindowContainer.addView(windowContainer, containerLp);
                ConstraintLayout barContainer = view.findViewById(R.id.cstl_surface_bar_container);
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) barContainer.getLayoutParams();
                lp.height = mActionBarHeight;

                View dragBarPlaceholder = view.findViewById(R.id.v_surface_drag_top_bar_placeholder);
                lp = (ViewGroup.MarginLayoutParams) dragBarPlaceholder.getLayoutParams();
                lp.height = mActionBarHeight;
                lp.leftMargin = (mActionButtonSize + mActionButtonMargin) * 3;
                lp.rightMargin = mActionButtonSize + mActionButtonMargin;

                View dragBar = view.findViewById(R.id.v_surface_drag_top_bar);
                lp = (ViewGroup.MarginLayoutParams) dragBar.getLayoutParams();
                lp.width = (int) (mActionBarHeight * DRAG_BAR_WIDTH_FACTOR_IN_ACTION_BAR_HEIGHT);
                lp.height = mDragBarHeight;
                lp.topMargin = (int) (mDragBarHeight * DRAG_BAR_TOP_MARGIN_FACTOR_IN_DRAG_BAR_HEIGHT);

                View backView = view.findViewById(R.id.iv_surface_back);
                lp = (ViewGroup.MarginLayoutParams) backView.getLayoutParams();
                lp.width = lp.height = mActionButtonSize;
                lp.leftMargin = isHideMode ? (int) (mActionButtonMargin * EDGE_BUTTON_MARGIN_FACTOR_IN_BUTTON_MARGIN)
                        : mActionButtonMargin;
                backView.setOnClickListener(mInnerOnClickListener);

                ImageView fullscreenView = view.findViewById(R.id.iv_surface_fullscreen);
                lp = (ViewGroup.MarginLayoutParams) fullscreenView.getLayoutParams();
                lp.width = lp.height = mActionButtonSize;
                lp.rightMargin = mActionButtonMargin;
                fullscreenView.setOnClickListener(mInnerOnClickListener);

                View closeView = view.findViewById(R.id.iv_surface_close);
                lp = (ViewGroup.MarginLayoutParams) closeView.getLayoutParams();
                lp.width = lp.height = mActionButtonSize;
                lp.rightMargin = (int) (mActionButtonMargin * EDGE_BUTTON_MARGIN_FACTOR_IN_BUTTON_MARGIN);
                closeView.setOnClickListener(mInnerOnClickListener);

                View modeCardView = view.findViewById(R.id.cv_mode);
                RecyclerView rvModeList = view.findViewById(R.id.rv_mode_list);
                TextView tvMode = view.findViewById(R.id.tv_mode);
                View downArrowView = view.findViewById(R.id.iv_down_arrow);
                View homeView = view.findViewById(R.id.iv_surface_home);
                View minimizeView = view.findViewById(R.id.iv_surface_minimize);

                rvModeList.setVisibility(View.GONE);

                if (isHideMode) {
                    modeCardView.setVisibility(View.GONE);
                    tvMode.setVisibility(View.GONE);
                    downArrowView.setVisibility(View.GONE);
                    homeView.setVisibility(View.GONE);

                    minimizeView.setVisibility(View.VISIBLE);
                    lp = (ViewGroup.MarginLayoutParams) minimizeView.getLayoutParams();
                    lp.width = lp.height = mActionButtonSize;
                    lp.leftMargin = mActionButtonMargin;
                    minimizeView.setOnClickListener(mInnerOnClickListener);
                } else {
                    modeCardView.setVisibility(View.VISIBLE);
                    tvMode.setVisibility(View.VISIBLE);
                    homeView.setVisibility(View.VISIBLE);
                    minimizeView.setVisibility(View.GONE);
                    if (mModeList.size() > 1) {
                        downArrowView.setVisibility(View.VISIBLE);
                    } else {
                        downArrowView.setVisibility(View.GONE);
                    }

                    view.findViewById(R.id.tv_mode).setOnClickListener(v -> {
                        if (isShowModeSelect()) {
                            hideModeSelect();
                        } else {
                            showModeSelect();
                        }
                    });

                    downArrowView.setOnClickListener(v -> tvMode.performClick());

                    lp = (ViewGroup.MarginLayoutParams) homeView.getLayoutParams();
                    lp.width = lp.height = mActionButtonSize;
                    lp.leftMargin = (int) (mActionButtonMargin * EDGE_BUTTON_MARGIN_FACTOR_IN_BUTTON_MARGIN);
                    homeView.setOnClickListener(mInnerOnClickListener);

                    Context context = rvModeList.getContext();

                    SelectAdapter selectAdapter = new SelectAdapter(context, mModeList, mActionBarHeight);
                    selectAdapter.setOnItemSelectedListener(selectInfo -> {
                        mSelectModeId = selectInfo.getId();
                        hideModeSelect();
                        tvMode.setText(selectInfo.getName());
                        showLoading();
                        mModeSwitchConsumer.accept(selectInfo.getId());
                    });

                    if (mSelectModeId != MODE_INVALID) {
                        selectAdapter.setSelectId(mSelectModeId);
                        for (SelectInfo selectInfo : mModeList) {
                            if (selectInfo.getId() == mSelectModeId) {
                                tvMode.setText(selectInfo.getName());
                                break;
                            }
                        }
                    }

                    rvModeList.setLayoutManager(new LinearLayoutManager(context));
                    rvModeList.setAdapter(selectAdapter);

                    lp = (ViewGroup.MarginLayoutParams) modeCardView.getLayoutParams();
                    lp.topMargin = (int) (mActionBarHeight * MODE_CARD_TOP_MARGIN_FACTOR_IN_BUTTON_SIZE);

                    lp = (ViewGroup.MarginLayoutParams) downArrowView.getLayoutParams();
                    lp.width = (int) (mActionButtonSize * DOWN_ARROW_WIDTH_FACTOR_IN_BUTTON_SIZE);

                    mSurfaceView.getView().setOnTouchListener((v, event) -> {
                        if (event.getAction() == MotionEvent.ACTION_DOWN && isShowModeSelect()) {
                            hideModeSelect();
                        }
                        return false;
                    });
                }

                windowContainer.addView(view, layoutParams);
            }
        }
        if (mWindowLayoutParams == null) {
            mWindowLayoutParams = new WindowManager.LayoutParams();
            mWindowLayoutParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            mWindowLayoutParams.format = PixelFormat.RGBA_8888;
            mWindowLayoutParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
            mWindowLayoutParams.gravity = Gravity.START | Gravity.TOP;
            WindowUtil.reflectRemoveMoveAnimation(mWindowLayoutParams);
        }
        updateViewIfNeeded();
    }

    private void updateViewIfNeeded() {
        if (mWindowContainer != null) {
            ImageView fullscreenView = mWindowContainer.findViewById(R.id.iv_surface_fullscreen);
            boolean isEnabled = mIsAllowedSwitchMode;
            if (isEnabled) {
                fullscreenView.setImageResource(R.drawable.ic_fullscreen_circle);
            } else {
                fullscreenView.setImageResource(R.drawable.ic_fullscreen_circle_enabled_off);
            }
            fullscreenView.setEnabled(isEnabled);
        }
    }

    private void makeFullScreenPlaceholder(boolean swap) {
        Log.d(TAG, "makeFullScreenPlaceholder. swap: " + swap);
        mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
        int width = mDisplayMetrics.widthPixels - mHorizontalSystemUISize + mWindowContainer.getPaddingLeft() + mWindowContainer.getPaddingRight();
        int height = mDisplayMetrics.heightPixels - mVerticalSystemUISize + mWindowContainer.getPaddingTop() + mWindowContainer.getPaddingBottom();
        mWindowLayoutParams.x = -mWindowContainer.getPaddingLeft();
        mWindowLayoutParams.y = -mWindowContainer.getPaddingTop();
        mWindowLayoutParams.width = width;
        mWindowLayoutParams.height = height;
        if (mWindowContainer.getParent() == null) {
            mWindowManager.addView(mWindowContainer, mWindowLayoutParams);
        } else {
            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        }
    }

    private void startFlingAnimation(int xVelocity, int yVelocity) {
        Log.d(TAG, "startFlingAnimation. xVelocity: " + xVelocity + ", yVelocity: " + yVelocity);
        cancelFlingAnimator();
        mOverScroller.abortAnimation();
        mOverScroller.fling(mWindowLayoutParams.x, mWindowLayoutParams.y
                , xVelocity, yVelocity,
                Integer.MIN_VALUE, Integer.MAX_VALUE,
                0, (int) (mDisplayMetrics.heightPixels - mVerticalSystemUISize - mWindowLayoutParams.height / 2f));
        int finalX = mOverScroller.getFinalX();
        int finalY = mOverScroller.getFinalY();
        mOverScroller.abortAnimation();
        PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt(PROPERTY_X, mWindowLayoutParams.x, finalX);
        PropertyValuesHolder yHolder = PropertyValuesHolder.ofInt(PROPERTY_Y, mWindowLayoutParams.y, finalY);
        mFlingAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, yHolder);
        mFlingAnimator.addUpdateListener(animation -> {
            if (isShowing()) {
                int xValue = (int) mFlingAnimator.getAnimatedValue(PROPERTY_X);
                int yValue = (int) mFlingAnimator.getAnimatedValue(PROPERTY_Y);
                mWindowLayoutParams.x = xValue;
                mWindowLayoutParams.y = yValue;
                mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
                if (xValue <= -mWindowLayoutParams.width + mHorizontalSystemUISize + mWindowContainer.getPaddingRight()
                        || xValue >= mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mWindowContainer.getPaddingLeft()) {
                    cancelFlingAnimator();
                    detectWhenDragReleased();
                }
            }
        });
        mFlingAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                detectWhenDragReleased();
            }
        });
        mFlingAnimator.setDuration(ANIMATION_DURATION);
        mFlingAnimator.setInterpolator(sFlingInterpolator);
        mFlingAnimator.start();
    }

    private void setSurfaceContainerSize(Size size) {
        Log.d(TAG, "setSurfaceContainerSize, size: " + size);
        FrameLayout surfaceContainer = mWindowContainer.findViewById(R.id.fl_surface_container);
        FrameLayout.LayoutParams surfaceContainerLayoutParams = (FrameLayout.LayoutParams) surfaceContainer.getLayoutParams();
        surfaceContainerLayoutParams.height = size.getHeight();
        surfaceContainerLayoutParams.width = size.getWidth();
        surfaceContainer.requestLayout();
    }

    private void showSmallWindow(boolean outside) {
        Log.d(TAG, "showSmallWindow, outside: " + outside);
        createViewIfNeeded();
        View barContainer = mWindowContainer.findViewById(R.id.cstl_surface_bar_container);
        View windowBorderView = mWindowContainer.findViewById(R.id.view_window_border);
        setAlpha(1, barContainer, windowBorderView);
        mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
        Size size;
        if (mDisplayMode == UCarCommon.DisplayMode.PORTRAIT_WINDOW) {
            size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(false, mExpectedDisplayWidth, mExpectedDisplayHeight,
                    mDisplayMetrics, mHorizontalSystemUISize, mVerticalSystemUISize + mActionBarHeight);
        } else {
            size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(true,
                    mExpectedDisplayWidth, mExpectedDisplayHeight,
                    (int) (Math.max(mDisplayMetrics.widthPixels, mDisplayMetrics.heightPixels) * LANDSCAPE_WINDOW_SCALE_FACTOR) - mHorizontalSystemUISize + mActionBarHeight
                    , (int) (Math.min(mDisplayMetrics.widthPixels, mDisplayMetrics.heightPixels) * LANDSCAPE_WINDOW_SCALE_FACTOR) - mVerticalSystemUISize);
        }
        FrameLayout surfaceContainer = mWindowContainer.findViewById(R.id.fl_surface_container);
        UCarFloatingWindowManager.addSurfaceView(mSurfaceView, surfaceContainer);
        setSurfaceContainerSize(size);
        mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
        Size windowSize = getWindowSize(size);
        int width = windowSize.getWidth();
        int height = windowSize.getHeight();
        if (outside) {
            mWindowLayoutParams.x = mDisplayMetrics.widthPixels - mHorizontalSystemUISize + mWindowContainer.getPaddingLeft();
            mWindowLayoutParams.y = (int) ((mDisplayMetrics.heightPixels - mVerticalSystemUISize - height) / 2f);
        } else if (mWindowLayoutParams.x <= 0 || mWindowLayoutParams.x >= mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mWindowLayoutParams.width) {
            mWindowLayoutParams.x = (int) ((mDisplayMetrics.widthPixels - mHorizontalSystemUISize - width) / 2f);
            mWindowLayoutParams.y = (int) ((mDisplayMetrics.heightPixels - mVerticalSystemUISize - height) / 2f);
        }
        mWindowLayoutParams.width = width;
        mWindowLayoutParams.height = height;
        if (mWindowContainer.getParent() == null) {
            mWindowManager.addView(mWindowContainer, mWindowLayoutParams);
        } else {
            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        }
        mSurfaceView.getView().requestLayout();
        mSurfaceView.getView().setVisibility(View.VISIBLE);
        mSurfaceView.onResume();
        mCurrentState = outside ? WindowState.SMALL_WINDOW_OUT_OF_SCREEN : WindowState.SMALL_WINDOW;
    }

    private void handleRotationChanged(boolean outside) {
        Log.d(TAG, "handleRotationChanged. outside: " + outside);
        cancelFlingAnimator();
        mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
        Size size;
        if (mDisplayMode == UCarCommon.DisplayMode.PORTRAIT_WINDOW) {
            size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(false, mExpectedDisplayWidth, mExpectedDisplayHeight,
                    mDisplayMetrics, mHorizontalSystemUISize, mVerticalSystemUISize + mActionBarHeight);
        } else {
            size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(true,
                    mExpectedDisplayWidth, mExpectedDisplayHeight,
                    (int) (Math.max(mDisplayMetrics.widthPixels, mDisplayMetrics.heightPixels) * LANDSCAPE_WINDOW_SCALE_FACTOR) - mHorizontalSystemUISize + mActionBarHeight
                    , (int) (Math.min(mDisplayMetrics.widthPixels, mDisplayMetrics.heightPixels) * LANDSCAPE_WINDOW_SCALE_FACTOR) - mVerticalSystemUISize);
        }
        setSurfaceContainerSize(size);
        Size windowSize = getWindowSize(size);
        int width = windowSize.getWidth();
        int height = windowSize.getHeight();
        if (outside) {
            boolean isShrinkOnRightEdge = mWindowLayoutParams.x > 0;
            if (isShrinkOnRightEdge) {
                mWindowLayoutParams.x = mDisplayMetrics.widthPixels - mHorizontalSystemUISize + mWindowContainer.getPaddingLeft();
            } else {
                mWindowLayoutParams.x = -width;
            }
        } else {
            mWindowLayoutParams.x = (int) ((mDisplayMetrics.widthPixels - mHorizontalSystemUISize - width) / 2f);
        }
        mWindowLayoutParams.y = (int) ((mDisplayMetrics.heightPixels - mVerticalSystemUISize - height) / 2f);
        mWindowLayoutParams.width = width;
        mWindowLayoutParams.height = height;
        mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
    }

    private void collapseSmallWindow(DisplayMetrics metrics, boolean dock) {
        Log.d(TAG, "collapseSmallWindow. dock: " + dock);
        cancelFlingAnimator();
        View transition = mWindowContainer.findViewById(R.id.v_transition);
        showTransition(transition);
        removeSurfaceView(mWindowContainer.findViewById(R.id.fl_surface_container));
        Size size = UCarFloatingWindowManager.calcSurfaceWidthAndHeight(dock, mExpectedDisplayWidth, mExpectedDisplayHeight,
                metrics, mHorizontalSystemUISize, mVerticalSystemUISize + mActionBarHeight);
        int x, y, width, height;
        Size windowSize = getWindowSize(size);
        width = windowSize.getWidth();
        height = windowSize.getHeight();
        if (dock) {
            x = Math.abs(mWindowLayoutParams.x - mWindowContainer.getPaddingLeft()) <= mTouchSlop * DOCK_TOUCH_SLOP_FACTOR
                    ? -mWindowContainer.getPaddingLeft() : metrics.widthPixels - mHorizontalSystemUISize - width + mWindowContainer.getPaddingRight();
            y = -mWindowContainer.getPaddingTop();
        } else {
            x = (int) (mWindowLayoutParams.x + (mWindowLayoutParams.width - width) / 2f);
            y = Math.max((int) (mWindowLayoutParams.y + (mWindowLayoutParams.height - height) / 2f), -mWindowContainer.getPaddingTop());
        }
        PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt(PROPERTY_X, mWindowLayoutParams.x, x);
        PropertyValuesHolder yHolder = PropertyValuesHolder.ofInt(PROPERTY_Y, mWindowLayoutParams.y, y);
        PropertyValuesHolder wHolder = PropertyValuesHolder.ofInt(PROPERTY_WIDTH, mWindowLayoutParams.width, width);
        PropertyValuesHolder hHolder = PropertyValuesHolder.ofInt(PROPERTY_HEIGHT, mWindowLayoutParams.height, height);
        mAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, yHolder, wHolder, hHolder);
        mAnimator.addUpdateListener(animation -> {
            int xValue = (int) mAnimator.getAnimatedValue(PROPERTY_X);
            int yValue = (int) mAnimator.getAnimatedValue(PROPERTY_Y);
            int wValue = (int) mAnimator.getAnimatedValue(PROPERTY_WIDTH);
            int hValue = (int) mAnimator.getAnimatedValue(PROPERTY_HEIGHT);
            mWindowLayoutParams.x = xValue;
            mWindowLayoutParams.y = yValue;
            mWindowLayoutParams.width = wValue;
            mWindowLayoutParams.height = hValue;
            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mCurrentState = dock ? WindowState.SMALL_WINDOW_DOCK : WindowState.SMALL_WINDOW;
                UCarFloatingWindowManager.addSurfaceView(mSurfaceView, mWindowContainer.findViewById(R.id.fl_surface_container));
                setSurfaceContainerSize(size);
                mSurfaceView.getView().setVisibility(View.VISIBLE);
                mShowSurfaceConsumer.accept(() -> hideTransition(transition));
            }
        });
        configAndStartAnimator();
    }

    void shrinkToCapsule(int expectedDisplayWidth, int expectedDisplayHeight) {
        Log.d(TAG, "shrinkToCapsule, expectedDisplayWidth: " + expectedDisplayWidth + ", expectedDisplayHeight: " + expectedDisplayHeight);
        cancelFlingAnimator();
        mExpectedDisplayWidth = expectedDisplayWidth;
        mExpectedDisplayHeight = expectedDisplayHeight;
        boolean isShrinkOnRightEdge;
        if (mCurrentState == WindowState.PENDING_FULL_SCREEN) {
            createViewIfNeeded();
            View transition = mWindowContainer.findViewById(R.id.v_transition);
            mBeForeMinimizeDrawable = showTransition(transition);
            makeFullScreenPlaceholder(false);
            View barContainer = mWindowContainer.findViewById(R.id.cstl_surface_bar_container);
            View windowBorderView = mWindowContainer.findViewById(R.id.view_window_border);
            setAlpha(0, barContainer, windowBorderView);
            isShrinkOnRightEdge = true;
        } else if (!isShowing()) {
            showSmallWindow(true);
            mShowCapsuleConsumer.accept(true);
            UCarFloatingWindowManager.getInstance().onAnimationEnd();
            return;
        } else {
            isShrinkOnRightEdge = mWindowLayoutParams.x >= (int) ((mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mWindowLayoutParams.width) / 2f);
            if (mWindowLayoutParams.x <= -mWindowLayoutParams.width || mWindowLayoutParams.x >= mDisplayMetrics.widthPixels - mHorizontalSystemUISize) {
                if (mCurrentState != WindowState.PENDING_FULL_SCREEN) {
                    mCurrentState = WindowState.SMALL_WINDOW_OUT_OF_SCREEN;
                }
                mShowCapsuleConsumer.accept(isShrinkOnRightEdge);
                UCarFloatingWindowManager.getInstance().onAnimationEnd();
                return;
            }
            View transition = mWindowContainer.findViewById(R.id.v_transition);
            mBeForeMinimizeDrawable = showTransition(transition);
            mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
        }
        if (mWindowLayoutParams.y < 0 || mWindowLayoutParams.y > mDisplayMetrics.heightPixels - mVerticalSystemUISize - mWindowLayoutParams.height / 2f) {
            PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt(PROPERTY_X, mWindowLayoutParams.x,
                    isShrinkOnRightEdge ? mDisplayMetrics.widthPixels : -mWindowLayoutParams.width - mHorizontalSystemUISize);
            PropertyValuesHolder yHolder = PropertyValuesHolder.ofInt(PROPERTY_Y, mWindowLayoutParams.y,
                    mWindowLayoutParams.y < 0 ? 0 : mDisplayMetrics.heightPixels - mVerticalSystemUISize - mWindowLayoutParams.height / 2);
            mAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, yHolder);
            mAnimator.addUpdateListener(animation -> {
                int xValue = (int) mAnimator.getAnimatedValue(PROPERTY_X);
                int yValue = (int) mAnimator.getAnimatedValue(PROPERTY_Y);
                mWindowLayoutParams.x = xValue;
                mWindowLayoutParams.y = yValue;
                mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
            });
        } else {
            mAnimator = ObjectAnimator.ofInt(mWindowLayoutParams.x, isShrinkOnRightEdge ? mDisplayMetrics.widthPixels : -mWindowLayoutParams.width - mHorizontalSystemUISize);
            mAnimator.addUpdateListener(animation -> {
                mWindowLayoutParams.x = (int) mAnimator.getAnimatedValue();
                mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
            });
        }
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (mCurrentState != WindowState.PENDING_FULL_SCREEN) {
                    mCurrentState = WindowState.SMALL_WINDOW_OUT_OF_SCREEN;
                }
                mShowCapsuleConsumer.accept(isShrinkOnRightEdge);
            }
        });
        configAndStartAnimator();
    }

    boolean isShowing() {
        return mWindowContainer != null && mWindowContainer.getParent() != null;
    }

    public void showLoading() {
        View transition = mWindowContainer.findViewById(R.id.v_transition);
        showTransition(transition);
        mWindowContainer.findViewById(R.id.ll_loading).setVisibility(View.VISIBLE);
    }

    public void hideLoading() {
        if (mWindowContainer != null) {
            View llLoading = mWindowContainer.findViewById(R.id.ll_loading);
            if (llLoading != null && llLoading.getVisibility() == View.VISIBLE) {
                llLoading.setVisibility(View.GONE);
                View transition = mWindowContainer.findViewById(R.id.v_transition);
                if (transition != null) {
                    hideTransition(transition);
                }
            }
        }
    }

    private Drawable showTransition(View transition) {
        if (transitionAnimate != null) {
            transitionAnimate.cancel();
        }
        Drawable drawable = makeTransitionDrawable();
        if (drawable != null) {
            transition.setBackground(drawable);
        }
        transition.setVisibility(View.VISIBLE);
        return drawable;
    }

    private void hideTransition(View transition) {
        // 我们需要强制触发视图重布局，用以刷新各个view内部属性状态，以避免CardView阴影出现闪烁问题
        transition.requestLayout();
        transition.postOnAnimationDelayed(() -> transitionAnimate = transition.animate()
                .alpha(0)
                .setDuration(TRANSITION_HIDE_ANIMATION_DURATION)
                .setInterpolator(sTransitionInterpolator)
                .setListener(new AnimatorListenerAdapter() {
                    private boolean isCancel = false;

                    @Override
                    public void onAnimationCancel(Animator animation) {
                        transition.setAlpha(1);
                        isCancel = true;
                    }

                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (isCancel) return;
                        transition.setVisibility(View.GONE);
                        transition.setAlpha(1);
                        UCarFloatingWindowManager.recycleDrawable(transition);
                    }
                }), 1000 / 60);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setSelectMode(int selectModeId) {
        mSelectModeId = selectModeId;
        if (mWindowContainer != null) {
            RecyclerView rvModeList = mWindowContainer.findViewById(R.id.rv_mode_list);
            if (rvModeList != null) {
                if (rvModeList.getAdapter() instanceof SelectAdapter) {
                    SelectAdapter selectAdapter = (SelectAdapter) rvModeList.getAdapter();
                    selectAdapter.setSelectId(selectModeId);
                    selectAdapter.notifyDataSetChanged();
                }
            }
            if (mModeList != null) {
                TextView tvMode = mWindowContainer.findViewById(R.id.tv_mode);
                for (SelectInfo selectInfo : mModeList) {
                    if (selectInfo.getId() == mSelectModeId) {
                        tvMode.setText(selectInfo.getName());
                        break;
                    }
                }
            }
        }
    }

    public void showModeSelect() {
        if (mModeList == null || mModeList.size() <= 1) {
            return;
        }
        if (mWindowContainer != null) {
            View rvModeList = mWindowContainer.findViewById(R.id.rv_mode_list);
            if (rvModeList != null) {
                rvModeList.setVisibility(View.VISIBLE);
                mWindowContainer.findViewById(R.id.cv_mode).setAlpha(0);
                mWindowContainer.findViewById(R.id.cv_mode).animate().setInterpolator(new AccelerateDecelerateInterpolator()).alpha(1);
            }
            ImageView ivDownArrow = mWindowContainer.findViewById(R.id.iv_down_arrow);
            if (ivDownArrow != null) {
                ivDownArrow.animate().setInterpolator(new AccelerateDecelerateInterpolator()).rotation(180);
            }
        }
    }

    public void hideModeSelect() {
        if (mWindowContainer != null) {
            View rvModeList = mWindowContainer.findViewById(R.id.rv_mode_list);
            if (rvModeList != null) {
                rvModeList.setVisibility(View.GONE);
            }
            ImageView ivDownArrow = mWindowContainer.findViewById(R.id.iv_down_arrow);
            if (ivDownArrow != null) {
                ivDownArrow.animate().setInterpolator(new AccelerateDecelerateInterpolator()).rotation(0);
            }
        }
    }

    public boolean isShowModeSelect() {
        if (mWindowContainer != null) {
            View rvModeList = mWindowContainer.findViewById(R.id.rv_mode_list);
            if (rvModeList != null) {
                return rvModeList.getVisibility() == View.VISIBLE;
            }
        }
        return false;
    }

}
