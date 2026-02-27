package com.bicv.carlink.widget;

import android.content.Context;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.R;
import com.bicv.carlink.util.CoordinateUtil;

/**
 * 导航流转通知
 */
public class UCarNaviNotificationWindow extends BaseUCarNotificationWindow<UCarCommon.POIAddress> {
    private static final int DELAY_TIME_MS = 15 * 1000;
    private static final int UNIT_TIME_MS = 1000;
    private static final int TIME_OFFSET_S = 1;

    private View mNotificationView;
    private TextView mTvClose;
    private UCarCommon.POIAddress mCurrentAddress;

    public final CountDownTimer mCountDownTimer = new CountDownTimer(DELAY_TIME_MS, UNIT_TIME_MS) {
        @Override
        public void onTick(long millisUntilFinished) {
            if (mTvClose != null) {
                mTvClose.setText(mContext.getString(R.string.close_time, millisUntilFinished / UNIT_TIME_MS + TIME_OFFSET_S));
            }
        }

        @Override
        public void onFinish() {
            remove();
        }
    };

    public UCarNaviNotificationWindow(Context context) {
        super(context);
    }

    @Override
    protected View refreshShowNotification(UCarCommon.POIAddress address) {
        mCurrentAddress = address;
        if (mNotificationView == null) {
            mNotificationView = LayoutInflater.from(mContext).inflate(R.layout.notification_navi_item, null);

            TextView tvView = mNotificationView.findViewById(R.id.tv_view);
            tvView.setOnClickListener(v -> {
                setCloseTimeout(false);
                remove();
                UCarCommon.POIDetailInfo detailInfo = mCurrentAddress.getDetailInfo();
                // 如果坐标系是百度坐标系，优先尝试使用拉起百度地图，否则默认先尝试拉起高德地图
                if (detailInfo != null && detailInfo.getType() == UCarCommon.CoordinateType.BD09) {
                    if (!CoordinateUtil.tryLaunchBaiduMap(mContext, mCurrentAddress)
                            && !CoordinateUtil.tryLaunchGaodeMap(mContext, mCurrentAddress)) {
                        Toast.makeText(mContext, R.string.launch_map_app_failed, Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                if (!CoordinateUtil.tryLaunchGaodeMap(mContext, mCurrentAddress)
                        && !CoordinateUtil.tryLaunchBaiduMap(mContext, mCurrentAddress)) {
                    Toast.makeText(mContext, R.string.launch_map_app_failed, Toast.LENGTH_SHORT).show();
                }
            });

            mTvClose = mNotificationView.findViewById(R.id.tv_close);
            mTvClose.setOnClickListener(v -> {
                setCloseTimeout(false);
                remove();
            });
        }
        setCloseTimeout(true);
        return mNotificationView;
    }

    public void add(UCarCommon.POIAddress address) {
        super.add(address.hashCode(), address);
    }

    private void setCloseTimeout(boolean enable) {
        mCountDownTimer.cancel();
        if (enable) {
            mCountDownTimer.start();
        }
    }
}
