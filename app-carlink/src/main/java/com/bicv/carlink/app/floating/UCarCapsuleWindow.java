package com.bicv.carlink.app.floating;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import android.widget.OverScroller;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.R;
import com.bicv.carlink.drawable.RoundedDrawable;
import com.bicv.carlink.util.WindowUtil;
import com.bicv.carlink.widget.UCarDragFrameLayout;

import java.util.function.Consumer;

public class UCarCapsuleWindow {
    private static final String TAG = "UCarCapsuleWindow";
    private static final float CAPSULE_WIDTH_FACTOR = 4f;
    private static final int ANIMATION_DURATION = 300;
    private static final float CORNER_RADIUS_FACTOR = 4f;
    private static final String PROPERTY_X = "x";
    private static final String PROPERTY_Y = "y";
    private static final Interpolator sInterpolator = new DecelerateInterpolator(2.8f);
    private final DisplayMetrics mDisplayMetrics = new DisplayMetrics();
    private final Context mContext;
    private final WindowManager mWindowManager;
    private final LayoutInflater mLayoutInflater;
    private final View.OnClickListener mOnClickListener;
    private final Consumer<Boolean> mCloseCapsuleConsumer;
    private final int mCapsulePadding;
    private UCarDragFrameLayout mCapsuleContainer;
    private WindowManager.LayoutParams mCapsuleLayoutParams;
    private UCarFloatingWindowManager.ShowModeSwitchInterceptor mShowModeSwitchInterceptor;
    private int mHorizontalSystemUISize;
    private int mVerticalSystemUISize;
    private int mAppId;
    private String mAppName;
    private ValueAnimator mAnimator;
    private final OverScroller mOverScroller;
    /**
     * 是否准备显示最小态
     */
    private boolean mIsPreShowMinimize = false;
    /**
     * 是否显示为空应用的状态，即没有已打开的应用
     */
    private boolean mIsEmptyAppState = false;
    private final UCarDragFrameLayout.OnDragLayoutListener nOnDragLayoutListener = new UCarDragFrameLayout.OnDragLayoutListener() {
        @Override
        public void onDragging(int offsetX, int offsetY) {
            cancelAnimator();
            if (mCapsuleLayoutParams != null && mCapsuleContainer != null) {
                mCapsuleLayoutParams.x = mCapsuleLayoutParams.x + offsetX;
                if (mCapsuleLayoutParams.x < mCapsulePadding) {
                    mCapsuleLayoutParams.x = mCapsulePadding;
                } else if (mCapsuleLayoutParams.x >= mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mCapsuleLayoutParams.width - mCapsulePadding) {
                    mCapsuleLayoutParams.x = mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mCapsuleLayoutParams.width - mCapsulePadding;
                }
                mCapsuleLayoutParams.y = mCapsuleLayoutParams.y + offsetY;
                if (mCapsuleLayoutParams.y < mCapsulePadding) {
                    mCapsuleLayoutParams.y = mCapsulePadding;
                } else if (mCapsuleLayoutParams.y > mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsuleLayoutParams.height - mCapsulePadding) {
                    mCapsuleLayoutParams.y = mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsuleLayoutParams.height - mCapsulePadding;
                }
                mWindowManager.updateViewLayout(mCapsuleContainer, mCapsuleLayoutParams);
            }
        }

        @Override
        public void onReleased(float xVelocity, float yVelocity) {
            Log.d(TAG, "onReleased. xVelocity: " + xVelocity + ", yVelocity: " + yVelocity);
            mOverScroller.abortAnimation();
            mOverScroller.fling(mCapsuleLayoutParams.x, mCapsuleLayoutParams.y
                    , (int) xVelocity, (int) yVelocity,
                    mCapsulePadding, mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mCapsuleLayoutParams.width - mCapsulePadding,
                    mCapsulePadding, mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsuleLayoutParams.height - mCapsulePadding);
            int finalX = mOverScroller.getFinalX();
            int finalY = mOverScroller.getFinalY();
            mOverScroller.abortAnimation();
            startFlingAnimation(finalX, finalY);
        }
    };

    public UCarCapsuleWindow(Context context,
                             WindowManager windowManager,
                             LayoutInflater layoutInflater,
                             View.OnClickListener clickListener,
                             Consumer<Boolean> closeCapsuleConsumer) {
        mContext = context;
        mWindowManager = windowManager;
        mLayoutInflater = layoutInflater;
        mOnClickListener = clickListener;
        mCloseCapsuleConsumer = closeCapsuleConsumer;
        mCapsulePadding = context.getResources().getDimensionPixelSize(R.dimen.capsule_padding);
        mOverScroller = new OverScroller(context);
    }

    public void setParams(int horizontalSystemUISize, int verticalSystemUISize) {
        mHorizontalSystemUISize = horizontalSystemUISize;
        mVerticalSystemUISize = verticalSystemUISize;
    }

    public boolean isPreShowMinimize() {
        return mIsPreShowMinimize;
    }

    /**
     * 设置当前状态为准备显示最小态，调用该方法后，直到该值为false之前都视为最小态显示的过程，
     * 这之中可能存在如小窗关闭动画、最小态显示动画等耗时操作
     */
    public void preShowMinimize() {
        mIsPreShowMinimize = true;
    }

    /**
     * 显示胶囊，如果胶囊未显示则固定显示在屏幕右侧，已显示则仅更新布局和内容
     *
     * @param appId          应用id
     * @param appName        应用名
     * @param appIcon        应用icon
     * @param musicInfo      音乐信息
     * @param navigationInfo 导航信息
     */
    void showCapsule(int appId,
                     String appName,
                     byte[] appIcon,
                     UCarCommon.MusicInfo musicInfo,
                     UCarCommon.NavigationInfo navigationInfo) {
        showCapsule(true, appId, appName, appIcon, musicInfo, navigationInfo);
    }

    void showCapsule(boolean isShrinkOnRightEdge, int appId,
                     String appName,
                     byte[] appIcon,
                     UCarCommon.MusicInfo musicInfo,
                     UCarCommon.NavigationInfo navigationInfo) {
        Log.d(TAG, "showCapsule. isShrinkOnRightEdge: " + isShrinkOnRightEdge + ", appId: " + appId + ", appName: " + appName
                + ", musicInfo: " + musicInfo + ", navigationInfo: " + navigationInfo + ", mIsEmptyAppState: " + mIsEmptyAppState);
        if (!mIsPreShowMinimize) {
            preShowMinimize();
        }
        cancelAnimator();
        createViewIfNeeded();
        updateCapsuleViews(appId, appName, appIcon, musicInfo, navigationInfo);
        if (!isShowing()) {
            mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
            final int capsuleWidth = (int) (mDisplayMetrics.widthPixels / CAPSULE_WIDTH_FACTOR);
            mCapsuleContainer.measure(View.MeasureSpec.makeMeasureSpec(capsuleWidth, mIsEmptyAppState ? View.MeasureSpec.AT_MOST : View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(mDisplayMetrics.heightPixels, View.MeasureSpec.AT_MOST));
            mCapsuleLayoutParams.width = mCapsuleContainer.getMeasuredWidth();
            mCapsuleLayoutParams.height = mCapsuleContainer.getMeasuredHeight();
            mCapsuleLayoutParams.y = (int) ((mDisplayMetrics.heightPixels) / 2f - mCapsuleContainer.getMeasuredHeight() / 2f);
            if (mCapsuleLayoutParams.y < mCapsulePadding) {
                mCapsuleLayoutParams.y = mCapsulePadding;
            } else if (mCapsuleLayoutParams.y > mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsulePadding) {
                mCapsuleLayoutParams.y = mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsulePadding;
            }
            mCapsuleLayoutParams.x = isShrinkOnRightEdge ?
                    mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mCapsuleLayoutParams.width - mCapsulePadding
                    : mCapsulePadding;
            mWindowManager.addView(mCapsuleContainer, mCapsuleLayoutParams);
        } else if (mIsEmptyAppState) {
            mCapsuleLayoutParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            mCapsuleLayoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            mWindowManager.updateViewLayout(mCapsuleContainer, mCapsuleLayoutParams);
        }
        mIsPreShowMinimize = false;
        UCarFloatingWindowManager.getInstance().onAnimationEnd();
    }

    private void createViewIfNeeded() {
        if (!isShowing()) {
            if (mCapsuleContainer == null) {
                mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
                final int capsuleWidth = (int) (mDisplayMetrics.widthPixels / CAPSULE_WIDTH_FACTOR);
                View view = mLayoutInflater.inflate(R.layout.layout_ucar_floating_capsule, null, false);
                view.setOnClickListener(v -> {
                    //最小态切换为其他形态拦截
                    if (mShowModeSwitchInterceptor != null && !mShowModeSwitchInterceptor.onMinimizeSwitch(mAppId)) {
                        Log.d(TAG, "no switch from minimize :" + mAppName + "(" + mAppId + ")");
                        return;
                    }
                    closeCapsule();
                });
                View closeView = view.findViewById(R.id.iv_capsule_close);
                ViewGroup.MarginLayoutParams closeViewLp = (ViewGroup.MarginLayoutParams) closeView.getLayoutParams();
                if (closeViewLp != null) {
                    closeViewLp.topMargin = closeViewLp.bottomMargin = (int) (capsuleWidth / 16f);
                }
                closeView.setOnClickListener(mOnClickListener);

                ImageView iconView = view.findViewById(R.id.iv_capsule_app_icon);
                UCarFloatingWindowManager.recycleDrawable(iconView);
                ImageView smallIconView = view.findViewById(R.id.iv_capsule_app_small_icon);
                ViewGroup.MarginLayoutParams smallIconViewLp = (ViewGroup.MarginLayoutParams) smallIconView.getLayoutParams();
                if (smallIconViewLp != null) {
                    smallIconViewLp.width = smallIconViewLp.height = (int) (capsuleWidth / 20f);
                }
                UCarFloatingWindowManager.recycleDrawable(smallIconView);
                View musicControlContainer = view.findViewById(R.id.cstl_capsule_music_control_container);
                musicControlContainer.setPadding(0, 0, 0, (int) (capsuleWidth / 16f));
                mCapsuleContainer = new UCarDragFrameLayout(mContext);
                UCarDragFrameLayout.LayoutParams layoutParams = new UCarDragFrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                mCapsuleContainer.setDragInnerTargetTag(mCapsuleContainer.getResources().getString(R.string.tag_drag_capsule));
                mCapsuleContainer.setOnDragLayoutListener(nOnDragLayoutListener);
                mCapsuleContainer.addView(view, layoutParams);
            }
            if (mCapsuleLayoutParams == null) {
                mCapsuleLayoutParams = new WindowManager.LayoutParams();
                mCapsuleLayoutParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                mCapsuleLayoutParams.format = PixelFormat.RGBA_8888;
                mCapsuleLayoutParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
                mCapsuleLayoutParams.gravity = Gravity.START | Gravity.TOP;
                WindowUtil.reflectRemoveMoveAnimation(mCapsuleLayoutParams);
            }
        }
    }

    private void startFlingAnimation(int finalX, int finalY) {
        cancelAnimator();
        PropertyValuesHolder xHolder = PropertyValuesHolder.ofInt(PROPERTY_X, mCapsuleLayoutParams.x, finalX);
        PropertyValuesHolder yHolder = PropertyValuesHolder.ofInt(PROPERTY_Y, mCapsuleLayoutParams.y, finalY);
        mAnimator = ObjectAnimator.ofPropertyValuesHolder(xHolder, yHolder);
        mAnimator.addUpdateListener(animation -> {
            if (isShowing()) {
                int xValue = (int) mAnimator.getAnimatedValue(PROPERTY_X);
                int yValue = (int) mAnimator.getAnimatedValue(PROPERTY_Y);
                mCapsuleLayoutParams.x = xValue;
                mCapsuleLayoutParams.y = yValue;
                mWindowManager.updateViewLayout(mCapsuleContainer, mCapsuleLayoutParams);
            }
        });
        mAnimator.setInterpolator(sInterpolator);
        mAnimator.setDuration(ANIMATION_DURATION);
        mAnimator.start();
    }

    private void cancelAnimator() {
        if (mAnimator != null) {
            mAnimator.removeAllListeners();
            mAnimator.cancel();
            mAnimator = null;
        }
    }

    boolean isShowing() {
        return mCapsuleContainer != null && mCapsuleContainer.getParent() != null;
    }

    void updateCapsuleViews(int appId,
                            String appName,
                            byte[] appIcon,
                            UCarCommon.MusicInfo musicInfo,
                            UCarCommon.NavigationInfo navigationInfo) {
        mAppId = appId;
        mAppName = appName;
        if (mCapsuleContainer != null) {
            if (mIsEmptyAppState) {
                mCapsuleContainer.findViewById(R.id.cv_capsule).setVisibility(View.GONE);
                mCapsuleContainer.findViewById(R.id.cv_phone).setVisibility(View.VISIBLE);
                return;
            } else {
                mCapsuleContainer.findViewById(R.id.cv_capsule).setVisibility(View.VISIBLE);
                mCapsuleContainer.findViewById(R.id.cv_phone).setVisibility(View.GONE);
            }

            TextView title1View = mCapsuleContainer.findViewById(R.id.tv_capsule_app_info_title1);
            TextView title2View = mCapsuleContainer.findViewById(R.id.tv_capsule_app_info_title2);
            ImageView iconView = mCapsuleContainer.findViewById(R.id.iv_capsule_app_icon);
            ImageView smallIconView = mCapsuleContainer.findViewById(R.id.iv_capsule_app_small_icon);
            View musicControlContainer = mCapsuleContainer.findViewById(R.id.cstl_capsule_music_control_container);
            int musicControlVisible = musicControlContainer.getVisibility();
            Drawable iconDrawable;
            if (musicInfo != null
                    && musicInfo.getAppId() == appId
                    && !TextUtils.isEmpty(musicInfo.getTitle())
                    && musicInfo.getCover() != null
                    && musicInfo.getCover().length > 0) {
                title1View.setText(musicInfo.getTitle());
                title2View.setText(musicInfo.getArtistName());
                title2View.setVisibility(View.VISIBLE);
                byte[] cover = musicInfo.getCover();
                RoundedBitmapDrawable drawable = RoundedBitmapDrawableFactory.create(iconView.getResources(),
                        BitmapFactory.decodeByteArray(cover, 0, cover.length));
                drawable.setCircular(true);
                iconDrawable = drawable;
                musicControlContainer.setVisibility(View.VISIBLE);
                ImageView playPreviousView = musicControlContainer.findViewById(R.id.iv_music_play_previous);
                playPreviousView.setOnClickListener(mOnClickListener);
                ImageView playNextView = musicControlContainer.findViewById(R.id.iv_music_play_next);
                playNextView.setOnClickListener(mOnClickListener);
                ImageView playView = musicControlContainer.findViewById(R.id.iv_music_play);
                playView.setOnClickListener(mOnClickListener);
                if (musicInfo.isPlaying()) {
                    playView.setImageResource(R.drawable.selector_ic_pause);
                } else {
                    playView.setImageResource(R.drawable.selector_ic_play);
                }
                smallIconView.setImageBitmap(BitmapFactory.decodeByteArray(appIcon, 0, appIcon.length));
                smallIconView.setVisibility(View.VISIBLE);
            } else if (navigationInfo != null && navigationInfo.isNavigating() && navigationInfo.getAppId() == appId) {
                final byte[] icon = navigationInfo.getDirectionIcon();
                if (icon != null && icon.length > 0) {
                    ColorMatrixColorFilter colorFilter = new ColorMatrixColorFilter(
                            new float[]{
                                    -1f, 0f, 0f, 0f, 255,
                                    0f, -1f, 0f, 0f, 255,
                                    0f, 0f, -1f, 0f, 255,
                                    0f, 0f, 0f, 1f, 0f
                            }
                    );
                    BitmapDrawable drawable = new BitmapDrawable(iconView.getResources(), BitmapFactory.decodeByteArray(icon, 0, icon.length));
                    drawable.setColorFilter(colorFilter);
                    iconDrawable = drawable;
                } else {
                    iconDrawable = iconView.getResources().getDrawable(R.drawable.ic_baseline_navigation_24_black);
                }
                if (TextUtils.isEmpty(navigationInfo.getTitle1())) {
                    if (TextUtils.isEmpty(navigationInfo.getDistance()) && TextUtils.isEmpty(navigationInfo.getDistanceUnit())) {
                        title1View.setText("");
                    } else {
                        SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder();
                        if (!TextUtils.isEmpty(navigationInfo.getDistance()) && !TextUtils.isEmpty(navigationInfo.getDistanceUnit())) {
                            spannableStringBuilder.append(navigationInfo.getDistance());
                            spannableStringBuilder.setSpan(new RelativeSizeSpan(1.2f), 0, spannableStringBuilder.length(),
                                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            spannableStringBuilder.append(" ").append(navigationInfo.getDistanceUnit());
                        } else if (!TextUtils.isEmpty(navigationInfo.getDistance())) {
                            spannableStringBuilder.append(navigationInfo.getDistance());
                        } else {
                            spannableStringBuilder.append(navigationInfo.getDistanceUnit());
                        }
                        title1View.setText(spannableStringBuilder);
                    }
                } else {
                    title1View.setText(navigationInfo.getTitle1());
                }
                if (TextUtils.isEmpty(navigationInfo.getTitle2())) {
                    if (TextUtils.isEmpty(navigationInfo.getOperation()) && TextUtils.isEmpty(navigationInfo.getWhere())) {
                        title2View.setText("");
                    } else {
                        SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder();
                        if (!TextUtils.isEmpty(navigationInfo.getOperation())) {
                            spannableStringBuilder.append(navigationInfo.getOperation());
                            spannableStringBuilder.setSpan(new ForegroundColorSpan(
                                            ContextCompat.getColor(title2View.getContext(), R.color.text_color_666666)),
                                    0, spannableStringBuilder.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        }
                        if (!TextUtils.isEmpty(navigationInfo.getWhere())) {
                            spannableStringBuilder.append(" ").append(navigationInfo.getWhere());
                        }
                        title2View.setText(spannableStringBuilder);
                    }
                } else {
                    title2View.setText(navigationInfo.getTitle2());
                }
                title2View.setVisibility(View.VISIBLE);
                smallIconView.setImageBitmap(BitmapFactory.decodeByteArray(appIcon, 0, appIcon.length));
                smallIconView.setVisibility(View.VISIBLE);
                musicControlContainer.setVisibility(View.GONE);
            } else {
                title1View.setText(appName);
                Bitmap bitmap = BitmapFactory.decodeByteArray(appIcon, 0, appIcon.length);
                iconView.measure(0, 0);
                int iconHeight = iconView.getMeasuredHeight();
                float radius = iconHeight / CORNER_RADIUS_FACTOR * (bitmap.getHeight() * 1f / iconHeight);
                iconDrawable = new RoundedDrawable(iconView.getResources(), bitmap, radius, radius * .8f);
                smallIconView.setVisibility(View.GONE);
                title2View.setVisibility(View.GONE);
                musicControlContainer.setVisibility(View.GONE);
            }
            iconView.setImageDrawable(iconDrawable);
            if (isShowing() && musicControlVisible != musicControlContainer.getVisibility()) {
                mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
                final int capsuleWidth = (int) (mDisplayMetrics.widthPixels / CAPSULE_WIDTH_FACTOR);
                mCapsuleContainer.measure(View.MeasureSpec.makeMeasureSpec(capsuleWidth, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(mDisplayMetrics.heightPixels, View.MeasureSpec.AT_MOST));
                mCapsuleLayoutParams.width = mCapsuleContainer.getMeasuredWidth();
                mCapsuleLayoutParams.height = mCapsuleContainer.getMeasuredHeight();
                mWindowManager.updateViewLayout(mCapsuleContainer, mCapsuleLayoutParams);
            }
        }
    }

    /**
     * 设置是否显示为空应用的状态，没有应用时仅显示一个手机图标
     *
     * @param isEmptyAppState 是否显示为空应用的状态，true：仅显示手机图标，没有打开的应用时显示。false：显示为应用胶囊，即应用最小化时显示
     */
    public void setEmptyAppState(boolean isEmptyAppState) {
        mIsEmptyAppState = isEmptyAppState;
    }

    /**
     * 当前是否为空应用的状态
     * @return 当前是否没有打开的应用
     */
    public boolean isEmptyAppState() {
        return mIsEmptyAppState;
    }

    void handleRotationChanged() {
        if (isShowing()) {
            mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
            mCapsuleLayoutParams.x = (int) (((mDisplayMetrics.widthPixels - mHorizontalSystemUISize)
                    * ((mCapsuleLayoutParams.x + mCapsuleLayoutParams.width / 2f) / (mDisplayMetrics.heightPixels - mHorizontalSystemUISize)))
                    - mCapsuleLayoutParams.width / 2f);
            if (mCapsuleLayoutParams.x < mCapsulePadding) {
                mCapsuleLayoutParams.x = mCapsulePadding;
            } else if (mCapsuleLayoutParams.x >= mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mCapsuleLayoutParams.width - mCapsulePadding) {
                mCapsuleLayoutParams.x = mDisplayMetrics.widthPixels - mHorizontalSystemUISize - mCapsuleLayoutParams.width - mCapsulePadding;
            }
            mCapsuleLayoutParams.y = (int) (((mDisplayMetrics.heightPixels - mVerticalSystemUISize)
                    * ((mCapsuleLayoutParams.y + mCapsuleLayoutParams.height / 2f) / (mDisplayMetrics.widthPixels - mVerticalSystemUISize)))
                    - mCapsuleLayoutParams.height / 2f);
            if (mCapsuleLayoutParams.y < mCapsulePadding) {
                mCapsuleLayoutParams.y = mCapsulePadding;
            } else if (mCapsuleLayoutParams.y > mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsulePadding) {
                mCapsuleLayoutParams.y = mDisplayMetrics.heightPixels - mVerticalSystemUISize - mCapsulePadding;
            }
            mWindowManager.updateViewLayout(mCapsuleContainer, mCapsuleLayoutParams);
        }
    }

    public void setShowModeSwitchIntercept(UCarFloatingWindowManager.ShowModeSwitchInterceptor switchInterceptor) {
        mShowModeSwitchInterceptor = switchInterceptor;
    }

    void closeCapsule() {
        closeCapsule(true);
    }

    void closeCapsule(boolean isNotifyClose) {
        mIsPreShowMinimize = false;
        if (isShowing()) {
            mWindowManager.getDefaultDisplay().getRealMetrics(mDisplayMetrics);
            boolean right = mCapsuleLayoutParams.x > ((mDisplayMetrics.widthPixels - mHorizontalSystemUISize) / 2f - mCapsuleLayoutParams.width / 2f);
            if (isNotifyClose) {
                mCloseCapsuleConsumer.accept(right);
            }
            mWindowManager.removeView(mCapsuleContainer);
            mCapsuleContainer = null;
        }
    }
}
