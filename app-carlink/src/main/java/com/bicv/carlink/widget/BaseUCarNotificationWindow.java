package com.bicv.carlink.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/**
 * 悬浮通知实现
 */
public abstract class BaseUCarNotificationWindow<T> {
    private static final int NOTIFICATION_ID_INVALID = -1;
    private static final long ANIMATION_DURATION = 450L;
    private static final int NOTIFICATION_TOP_MARGIN = 20;
    /**
     * 悬浮通知宽度占全屏的比例
     */
    private static final float NOTIFICATION_WIDTH_WEIGHT_IN_FULL_SCREEN = 0.7f;
    /**
     * 悬浮通知左右边距的偏移值，0完全靠左，1完全靠右，默认0.5居中
     */
    private static final float NOTIFICATION_HORIZONTAL_MARGIN_BIAS = 0.5f;
    /**
     * 悬浮通知出现时显示回弹动画的张力值
     */
    private static final float ANIMATION_ADD_TENSION = 0.7f;

    private final WindowManager mWindowManager;
    protected final Context mContext;

    private WindowManager.LayoutParams mWindowLayoutParams;
    private int mNotificationHeight = 0;
    private int mCurrentShowNotificationId = NOTIFICATION_ID_INVALID;
    private View mNotificationView;
    private ValueAnimator mAnimator;
    private final Object mLockObject = new Object();

    public BaseUCarNotificationWindow(Context context) {
        mContext = context.getApplicationContext();
        mWindowManager = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
    }

    /**
     * 添加一个通知并显示悬浮通知，如果该悬浮通知之前已经在显示则只改变通知内容
     *
     * @param notificationId   通知id
     * @param notificationInfo 通知信息
     */
    public void add(int notificationId, T notificationInfo) {
        synchronized (mLockObject) {
            if (mAnimator != null && mCurrentShowNotificationId != notificationId) {
                mAnimator.cancel();
            }

            if (mWindowLayoutParams == null) {
                DisplayMetrics metrics = new DisplayMetrics();
                mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
                mWindowLayoutParams = new WindowManager.LayoutParams();
                mWindowLayoutParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                mWindowLayoutParams.format = PixelFormat.RGBA_8888;
                mWindowLayoutParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
                mWindowLayoutParams.gravity = Gravity.START | Gravity.TOP;
                mWindowLayoutParams.width = (int) (metrics.widthPixels * NOTIFICATION_WIDTH_WEIGHT_IN_FULL_SCREEN);
                mWindowLayoutParams.x = (int) ((metrics.widthPixels - mWindowLayoutParams.width) * NOTIFICATION_HORIZONTAL_MARGIN_BIAS);
                mWindowLayoutParams.y = 0;
                mWindowLayoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
            mNotificationView = refreshShowNotification(notificationInfo);
            mNotificationView.measure(0, 0);
            mNotificationHeight = mNotificationView.getMeasuredHeight();

            if (mNotificationView.getParent() != null) {
                mWindowManager.updateViewLayout(mNotificationView, mWindowLayoutParams);
            } else {
                mWindowManager.addView(mNotificationView, mWindowLayoutParams);
            }

            //同ID通知已在显示则不再显示弹出动画
            if (mCurrentShowNotificationId == notificationId) {
                return;
            }
            mCurrentShowNotificationId = notificationId;

            mAnimator = ObjectAnimator.ofInt(-mNotificationHeight, NOTIFICATION_TOP_MARGIN);
            mAnimator.addUpdateListener(animation -> {
                mWindowLayoutParams.y = (int) animation.getAnimatedValue();
                mWindowManager.updateViewLayout(mNotificationView, mWindowLayoutParams);
            });
            mAnimator.setDuration(ANIMATION_DURATION);
            mAnimator.setInterpolator(new OvershootInterpolator(ANIMATION_ADD_TENSION));
            mAnimator.start();
        }
    }

    /**
     * 刷新通知信息
     *
     * @param notificationInfo 通知信息
     * @return 显示的通知view
     */
    protected abstract View refreshShowNotification(T notificationInfo);

    public int getCurrentShowNotificationId() {
        return mCurrentShowNotificationId;
    }

    /**
     * 删除正在显示的悬浮通知
     */
    public void remove() {
        synchronized (mLockObject) {
            if (mCurrentShowNotificationId == NOTIFICATION_ID_INVALID) {
                return;
            }
            if (mAnimator != null) {
                mAnimator.cancel();
            }
            mAnimator = ObjectAnimator.ofInt(mWindowLayoutParams.y, -mNotificationHeight);
            mAnimator.addUpdateListener(animation -> {
                mWindowLayoutParams.y = (int) animation.getAnimatedValue();
                mWindowManager.updateViewLayout(mNotificationView, mWindowLayoutParams);
            });
            mAnimator.setDuration(ANIMATION_DURATION);
            mAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
            mCurrentShowNotificationId = NOTIFICATION_ID_INVALID;
            mAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    mWindowManager.removeView(mNotificationView);
                }
            });
            mAnimator.start();
        }
    }
}
