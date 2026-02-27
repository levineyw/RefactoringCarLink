package com.bicv.carlink.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.RadioGroup;

import androidx.annotation.Nullable;

import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.R;
import com.bicv.carlink.app.floating.UCarFloatingWindowManager;
import com.bicv.carlink.sensor.CarSensorManager;
import com.bicv.carlink.util.WindowUtil;

/**
 * debug设置悬浮窗
 */
public class UCarDebugPanelWindow {
    private static final String TAG = UCarDebugPanelWindow.class.getSimpleName();
    private static final long ANIMATION_DURATION = 250L;
    private static final float DEFAULT_SPEED = 100f;
    /**
     * 贴边隐藏时保留显示的宽度比例
     */
    private static final float SIDE_WIDTH_WEIGHT = 0.25f;
    /**
     * 面板拖动到两边隐藏要求被遮住的面板宽度占比
     */
    private static final float PANEL_HIDE_WIDTH_WEIGHT = 0.5f;
    /**
     * 调试面板透明度
     */
    private static final float PANEL_ALPHA = 0.92f;
    /**
     * 贴边透明度
     */
    private static final float SIDE_ALPHA = 0.6f;
    private static volatile UCarDebugPanelWindow INSTANCE = null;

    private final WindowManager mWindowManager;
    private final Context mContext;

    private WindowManager.LayoutParams mWindowLayoutParams;
    private UCarDragFrameLayout mWindowContainer;
    private ValueAnimator mAnimator;
    private CarSensorManager.CarSensorListener mCarSensorListener;
    private RadioGroup mRgGear;
    private View mPanelView;
    private View mSideBar;
    private int mHorizontalSystemUISize;
    private int mVerticalSystemUISize;
    private boolean mIsPortrait = false;

    private UCarDebugPanelWindow(Context context) {
        mContext = context.getApplicationContext();
        mWindowManager = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
    }

    public static void init(Context context) {
        if (INSTANCE == null) {
            synchronized (UCarFloatingWindowManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new UCarDebugPanelWindow(context);
                }
            }
        }
    }

    public static UCarDebugPanelWindow getInstance() {
        if (INSTANCE == null) {
            throw new IllegalStateException("instance is null.");
        }
        return INSTANCE;
    }

    private boolean isShow() {
        return mWindowContainer != null && mWindowContainer.getParent() != null;
    }

    public void show() {
        if (isShow()) {
            return;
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
            updateWindowLayoutSize();
        }
        initView();

        if (mWindowContainer.getParent() != null) {
            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        } else {
            mWindowManager.addView(mWindowContainer, mWindowLayoutParams);
        }

        mCarSensorListener = new CarSensorManager.CarSensorListener() {
            @Override
            public void onGearState(UCarCommon.GearState gearState, @Nullable UCarCommon.GearState lastGearState) {
                updateGearView(gearState.getValue());
            }
        };
        CarSensorManager.getInstance().registerCarSensorObserver(mCarSensorListener);
    }

    private void updateWindowLayoutSize() {
        if (mWindowLayoutParams == null) {
            return;
        }

        if (mWindowContainer != null) {
            if (mSideBar.getVisibility() == View.VISIBLE) {
                mSideBar.setVisibility(View.GONE);
                mPanelView.setVisibility(View.VISIBLE);
                mWindowContainer.setAlpha(PANEL_ALPHA);
            }
            updateWindowLayoutSizeForView();
        } else {
            mWindowLayoutParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            mWindowLayoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            mWindowLayoutParams.x = 0;
        }

        mWindowLayoutParams.y = 0;
    }

    private void updateWindowLayoutSizeForView() {
        DisplayMetrics metrics = getDisplayMetrics();
        mWindowContainer.measure(0, 0);
        mWindowLayoutParams.width = mWindowContainer.getMeasuredWidth();
        mWindowLayoutParams.height = mWindowContainer.getMeasuredHeight();
        int screenWidth = mIsPortrait ? Math.min(metrics.widthPixels, metrics.heightPixels)
                : Math.max(metrics.widthPixels, metrics.heightPixels);
        mWindowLayoutParams.x = screenWidth - mWindowLayoutParams.width - mHorizontalSystemUISize;
    }

    public void hide() {
        if (!isShow()) {
            return;
        }
        mWindowManager.removeView(mWindowContainer);
        CarSensorManager.getInstance().unregisterCarSensorObserver(mCarSensorListener);
    }

    public void setParams(boolean isPortrait, int horizontalSystemUISize, int verticalSystemUISize) {
        mIsPortrait = isPortrait;
        mHorizontalSystemUISize = horizontalSystemUISize;
        mVerticalSystemUISize = verticalSystemUISize;
        updateWindowLayoutSize();
    }

    private void initView() {
        if (mWindowContainer != null) {
            return;
        }
        mWindowContainer = new UCarDragFrameLayout(mContext);
        View view = LayoutInflater.from(mContext).inflate(R.layout.debug_panel_floating_layout, null);
        UCarDragFrameLayout.LayoutParams layoutParams = new UCarDragFrameLayout
                .LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mWindowContainer.setDragInnerTargetTag("DragBar");
        mWindowContainer.setOnDragLayoutListener(new UCarDragFrameLayout.OnDragLayoutListener() {
            @Override
            public void onDragging(int offsetX, int offsetY) {
                if (mWindowLayoutParams != null && mWindowContainer != null) {
                    mWindowLayoutParams.x = mWindowLayoutParams.x + offsetX;
                    mWindowLayoutParams.y = mWindowLayoutParams.y + offsetY;

                    mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
                }
            }

            @Override
            public void onReleased(float xVelocity, float yVelocity) {
                if (mWindowLayoutParams != null && mWindowContainer != null) {
                    if (mSideBar.getVisibility() == View.VISIBLE) {
                        return;
                    }
                    relayoutWhenYOutBounds(getDisplayMetrics());
                }
            }
        });

        mRgGear = view.findViewById(R.id.rg_car_gear);
        updateGearView(CarSensorManager.getInstance().getGearState().getValue());
        mRgGear.setOnCheckedChangeListener((group, checkedId) -> {
            if (!group.findViewById(checkedId).isPressed()) {
                return;
            }
            UCarCommon.GearState gearState;
            if (checkedId == R.id.rb_car_gear_park) {
                gearState = UCarCommon.GearState.GEAR_PARK;
            } else if (checkedId == R.id.rb_car_gear_drive) {
                gearState = UCarCommon.GearState.GEAR_DRIVE;
            } else if (checkedId == R.id.rb_car_gear_reverse) {
                gearState = UCarCommon.GearState.GEAR_REVERSE;
            } else {
                gearState = UCarCommon.GearState.GEAR_NEUTRAL;
            }
            CarSensorManager.getInstance().setGearState(gearState, gearState == UCarCommon.GearState.GEAR_PARK ? 0 : DEFAULT_SPEED);
        });
        mPanelView = view.findViewById(R.id.cl_panel);
        mSideBar = view.findViewById(R.id.iv_side_bar);
        mWindowContainer.addView(view, layoutParams);
        mSideBar.setOnClickListener(v -> {
            DisplayMetrics metrics = getDisplayMetrics();
            switchSideBarToPanel(metrics);
        });

        if (mWindowLayoutParams.height <= 0 || mWindowLayoutParams.width <= 0) {
            updateWindowLayoutSizeForView();
        }

        mWindowContainer.setAlpha(PANEL_ALPHA);
    }

    private DisplayMetrics getDisplayMetrics() {
        DisplayMetrics metrics = new DisplayMetrics();
        mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
        return metrics;
    }

    private void updateGearView(int state) {
        if (state == UCarCommon.GearState.GEAR_PARK.getValue()) {
            mRgGear.check(R.id.rb_car_gear_park);
        } else if (state == UCarCommon.GearState.GEAR_DRIVE.getValue()) {
            mRgGear.check(R.id.rb_car_gear_drive);
        } else if (state == UCarCommon.GearState.GEAR_REVERSE.getValue()) {
            mRgGear.check(R.id.rb_car_gear_reverse);
        } else {
            mRgGear.check(R.id.rb_car_gear_neutral);
        }
    }

    private void relayoutWhenYOutBounds(DisplayMetrics metrics) {
        int windowX;
        final boolean isHidePanel;

        if (mWindowLayoutParams.x < -mWindowLayoutParams.width * PANEL_HIDE_WIDTH_WEIGHT) {
            windowX = -mWindowLayoutParams.width;
            isHidePanel = true;
        } else if (mWindowLayoutParams.x > metrics.widthPixels - mHorizontalSystemUISize - mWindowLayoutParams.width * PANEL_HIDE_WIDTH_WEIGHT) {
            windowX = metrics.widthPixels - mHorizontalSystemUISize;
            isHidePanel = true;
        } else {
            windowX = Math.max(mWindowLayoutParams.x, 0);
            windowX = Math.min(windowX, metrics.widthPixels - mWindowLayoutParams.width - mHorizontalSystemUISize);
            isHidePanel = false;
        }

        int windowY = Math.max(mWindowLayoutParams.y, 0);
        windowY = Math.min(windowY, metrics.heightPixels - mWindowLayoutParams.height / 2 - mVerticalSystemUISize);

        if (windowX == mWindowLayoutParams.x && windowY == mWindowLayoutParams.y) {
            return;
        }

        if (mAnimator != null) {
            mAnimator.cancel();
        }
        PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt("x", mWindowLayoutParams.x, windowX);
        PropertyValuesHolder yHolder = PropertyValuesHolder.ofInt("y", mWindowLayoutParams.y, windowY);

        mAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, yHolder);
        mAnimator.addUpdateListener(animation -> {
            mWindowLayoutParams.x = (int) mAnimator.getAnimatedValue("x");
            mWindowLayoutParams.y = (int) mAnimator.getAnimatedValue("y");

            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                if (isHidePanel) {
                    showSideBar(metrics);
                }
            }
        });
        mAnimator.setDuration(ANIMATION_DURATION);
        mAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        mAnimator.start();
    }

    private void showSideBar(DisplayMetrics metrics) {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        int startX = mWindowLayoutParams.x;

        mPanelView.setVisibility(View.GONE);
        mSideBar.setVisibility(View.VISIBLE);
        updateWindowLayoutSizeForView();
        int endX;
        if (startX < metrics.widthPixels / 2) {
            endX = (int) (-mWindowLayoutParams.width * (1 - SIDE_WIDTH_WEIGHT));
            mSideBar.setRotation(90);
        } else {
            endX = (int) (metrics.widthPixels - mHorizontalSystemUISize - mWindowLayoutParams.width * SIDE_WIDTH_WEIGHT);
            mSideBar.setRotation(-90);
        }
        mAnimator = ObjectAnimator.ofInt(startX, endX);
        mAnimator.addUpdateListener(animation -> {
            mWindowLayoutParams.x = (int) mAnimator.getAnimatedValue();
            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                mWindowContainer.setAlpha(SIDE_ALPHA);
            }
        });
        mAnimator.setDuration(ANIMATION_DURATION);
        mAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        mAnimator.start();
    }

    private void switchSideBarToPanel(DisplayMetrics metrics) {
        if (mAnimator != null) {
            mAnimator.cancel();
        }

        int startX = mWindowLayoutParams.x;

        mPanelView.setVisibility(View.VISIBLE);
        mSideBar.setVisibility(View.GONE);
        updateWindowLayoutSizeForView();
        int endX = startX < metrics.widthPixels / 2 ? 0 : mWindowLayoutParams.x;

        PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt("x", startX, endX);
        PropertyValuesHolder alphaHolder = PropertyValuesHolder.ofFloat("alpha", SIDE_ALPHA, PANEL_ALPHA);

        mAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, alphaHolder);
        mAnimator.addUpdateListener(animation -> {
            mWindowLayoutParams.x = (int) mAnimator.getAnimatedValue("x");
            mWindowContainer.setAlpha((float) mAnimator.getAnimatedValue("alpha"));

            mWindowManager.updateViewLayout(mWindowContainer, mWindowLayoutParams);
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                mWindowContainer.setAlpha(PANEL_ALPHA);
            }
        });
        mAnimator.setDuration(ANIMATION_DURATION);
        mAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        mAnimator.start();
    }
}
