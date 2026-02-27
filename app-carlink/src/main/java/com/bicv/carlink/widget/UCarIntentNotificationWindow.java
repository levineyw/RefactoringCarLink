package com.bicv.carlink.widget;

import android.app.PendingIntent;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.content.res.AppCompatResources;

import com.ucar.vehiclesdk.common.UCarNotification;
import com.bicv.carlink.R;

import java.util.List;

/**
 * 手机流转到车机的意图通知
 */
public class UCarIntentNotificationWindow extends BaseUCarNotificationWindow<UCarNotification> {
    private static final String TAG = "UCarIntentNotificationWindow";

    private View mNotificationView;

    public UCarIntentNotificationWindow(Context context) {
        super(context);
    }

    @Override
    protected View refreshShowNotification(UCarNotification notificationInfo) {
        if (mNotificationView == null) {
            mNotificationView = LayoutInflater.from(mContext).inflate(R.layout.notification_switch_item, null);
        }
        initNotificationView(notificationInfo,
                AppCompatResources.getDrawable(mContext, R.drawable.ucar),
                mNotificationView.findViewById(R.id.iv_icon),
                mNotificationView.findViewById(R.id.tv_title),
                mNotificationView.findViewById(R.id.tv_message),
                mNotificationView.findViewById(R.id.iv_content_icon),
                mNotificationView.findViewById(R.id.tv_first_action),
                mNotificationView.findViewById(R.id.tv_second_action));
        return mNotificationView;
    }

    /**
     * 添加一个通知并显示悬浮通知，如果该悬浮通知之前已经在显示则只改变通知内容
     *
     * @param notificationInfo 通知信息
     */
    public void add(UCarNotification notificationInfo) {
        super.add(notificationInfo.getId(), notificationInfo);
    }

    /**
     * 如果正在显示的悬浮通知ID包含在列表中，则删除正在显示的悬浮通知
     *
     * @param notificationIds 要删除的通知ID列表
     */
    public void remove(List<Integer> notificationIds) {
        if (notificationIds.contains(getCurrentShowNotificationId())) {
            remove();
        }
    }

    private static void initNotificationView(UCarNotification notification,
                                             Drawable defaultIcon,
                                             ImageView ivIcon,
                                             TextView tvTitle,
                                             TextView tvMessage,
                                             ImageView ivContentIcon,
                                             TextView tvFirstAction,
                                             TextView tvSecondAction) {
        if (tvTitle != null) {
            tvTitle.setText(notification.getContentTitle());
        }

        if (tvMessage != null) {
            String contentText = notification.getContentText();
            if (TextUtils.isEmpty(contentText)) {
                tvMessage.setVisibility(View.GONE);
            } else {
                tvMessage.setVisibility(View.VISIBLE);
                tvMessage.setText(contentText);
            }
        }

        if (ivIcon != null) {
            Bitmap icon = notification.getIcon();
            if (icon == null) {
                ivIcon.setImageDrawable(defaultIcon);
            } else {
                ivIcon.setImageBitmap(icon);
            }
        }

        if (ivContentIcon != null) {
            Bitmap contentIcon = notification.getContentBigIcon();
            if (contentIcon == null) {
                ivContentIcon.setVisibility(View.GONE);
            } else {
                ivContentIcon.setVisibility(View.VISIBLE);
                ivContentIcon.setImageBitmap(contentIcon);
            }
        }

        if (tvFirstAction != null) {
            initAction(tvFirstAction, notification.getActionFirstTitle()
                    , notification.getActionFirstPendingIntent());
        }

        if (tvSecondAction != null) {
            initAction(tvSecondAction, notification.getActionSecondTitle()
                    , notification.getActionSecondPendingIntent());
        }
    }

    private static void initAction(TextView actionView, String actionText, PendingIntent actionIntent) {
        if (actionIntent == null) {
            actionView.setVisibility(View.GONE);
        } else {
            actionView.setVisibility(View.VISIBLE);
            actionView.setText(actionText);
            actionView.setOnClickListener(view -> {
                try {
                    actionIntent.send();
                } catch (PendingIntent.CanceledException e) {
                    Log.e(TAG, "send Intent exception: " + e);
                }
            });
        }
    }
}
