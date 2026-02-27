package com.bicv.carlink.widget;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;

import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.R;
import com.bicv.carlink.MainActivity;

public class UCarCallWindow implements View.OnClickListener {
    private static final int MINUTE_IN_SECONDS = 60;
    private static final int HOUR_IN_SECONDS = MINUTE_IN_SECONDS * MINUTE_IN_SECONDS;
    private static final int SECOND_IN_MILLISECONDS = 1000;
    private static final int ACTION_ICON_WIDTH_PERCENT_BY_WIDTH = 20;
    private Context mContext;
    private Handler mHandler;
    private WindowManager.LayoutParams mWindowParams;
    private WindowManager mWindowManager;
    private View mView;
    private ViewGroup mContainer;
    private TextView mCallNumber;
    private TextView mCallState;
    private ImageButton mAcceptCall;
    private ImageButton mEndCall;
    private int mInCallAppId;
    private long mStartTime;
    private int mBaseConnectedTime;
    private final Runnable mUpdateTime = new Runnable() {
        @Override
        public void run() {
            long s = mBaseConnectedTime + (SystemClock.uptimeMillis() - mStartTime) / SECOND_IN_MILLISECONDS;
            updateDuration(s);
            mHandler.postDelayed(this, SECOND_IN_MILLISECONDS);
        }
    };

    public UCarCallWindow(Context context, Handler handler) {
        mContext = context;
        mHandler = handler;
        mView = LayoutInflater.from(context).inflate(R.layout.layout_ucar_in_call, null);
        mContainer = mView.findViewById(R.id.cstl_call_container);
        mCallNumber = mView.findViewById(R.id.tv_call_user_info);
        mCallState = mView.findViewById(R.id.tv_call_state_desc);
        mAcceptCall = mView.findViewById(R.id.ib_call_accept);
        mEndCall = mView.findViewById(R.id.ib_call_end);
        mView.setOnClickListener(this);
        mAcceptCall.setOnClickListener(this);
        mEndCall.setOnClickListener(this);
        mWindowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    @Override
    public void onClick(View v) {
        Message message = mHandler.obtainMessage();
        switch (v.getId()) {
            case R.id.cv_call_container:
                message.what = MainActivity.MSG_IN_CALL_CLICKED;
                message.arg1 = mInCallAppId;
                mHandler.sendMessage(message);
                break;
            case R.id.ib_call_accept:
                message.what = MainActivity.MSG_ACCEPT_CALL_CLICKED;
                mHandler.sendMessage(message);
                break;
            case R.id.ib_call_end:
                message.what = MainActivity.MSG_END_CALL_CLICKED;
                mHandler.sendMessage(message);
                break;
        }
    }

    public void update(UCarCommon.CallInfo info) {
        mInCallAppId = info.getInCallAppId();
        switch (info.getCallState()) {
            case UNKNOWN_STATE:
                return;
            case IDLE:
                hide();
                return;
            case INCOMING:
                updateNameAndPhone(info);
                mHandler.removeCallbacks(mUpdateTime);
                mCallState.setText(R.string.call_incoming);
                mAcceptCall.setVisibility(View.VISIBLE);
                break;
            case DIALING:
                updateNameAndPhone(info);
                mCallState.setText(R.string.call_outgoing);
                mAcceptCall.setVisibility(View.GONE);
                break;
            case ALERTING:
                updateNameAndPhone(info);
                mCallState.setText(R.string.call_alerting);
                mAcceptCall.setVisibility(View.GONE);
                break;
            case ACTIVE:
                updateNameAndPhone(info);
                mStartTime = SystemClock.uptimeMillis();
                mBaseConnectedTime = info.getConnectedTime();
                updateDuration(mBaseConnectedTime);
                mAcceptCall.setVisibility(View.GONE);
                mHandler.removeCallbacks(mUpdateTime);
                mHandler.postDelayed(mUpdateTime, SECOND_IN_MILLISECONDS);
                break;
            case HOLDING:
                updateNameAndPhone(info);
                mCallState.setText(R.string.call_holding);
                mHandler.removeCallbacks(mUpdateTime);
                mAcceptCall.setVisibility(View.GONE);
                break;
        }
        DisplayMetrics metrics = new DisplayMetrics();
        mWindowManager.getDefaultDisplay().getRealMetrics(metrics);
        final int size = metrics.widthPixels / ACTION_ICON_WIDTH_PERCENT_BY_WIDTH;
        final int margin = size / 2;
        final int padding = margin / 2;
        ViewGroup.MarginLayoutParams acceptLp = (ViewGroup.MarginLayoutParams) mAcceptCall.getLayoutParams();
        acceptLp.width = size;
        acceptLp.height = size;
        ViewGroup.MarginLayoutParams endLp = (ViewGroup.MarginLayoutParams) mEndCall.getLayoutParams();
        endLp.width = size;
        endLp.height = size;
        if (mAcceptCall.getVisibility() == View.VISIBLE) {
            acceptLp.leftMargin = margin;
            acceptLp.rightMargin = margin / 2;
            endLp.leftMargin = margin / 2;
        } else {
            endLp.leftMargin = margin;
        }
        mContainer.setPadding(padding, padding, padding, padding);
        mAcceptCall.setPadding(padding, padding, padding, padding);
        mEndCall.setPadding(padding, padding, padding, padding);
        mView.measure(View.MeasureSpec.makeMeasureSpec(
                        metrics.widthPixels, View.MeasureSpec.AT_MOST
                ),
                View.MeasureSpec.makeMeasureSpec(
                        metrics.heightPixels, View.MeasureSpec.AT_MOST
                ));
        if (mWindowParams == null) {
            mWindowParams = new WindowManager.LayoutParams();
            mWindowParams.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            mWindowParams.format = PixelFormat.RGBA_8888;
            mWindowParams.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            mWindowParams.gravity = Gravity.START | Gravity.TOP;
            mWindowParams.width = WindowManager.LayoutParams.WRAP_CONTENT;
            mWindowParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
        }
        mWindowParams.x = metrics.widthPixels / 2 - mView.getMeasuredWidth() / 2;
        mWindowParams.y = mContext.getResources().getDimensionPixelSize(R.dimen.tab_item_padding);
        if (mView.getParent() == null) {
            mWindowManager.addView(mView, mWindowParams);
        } else {
            mWindowManager.updateViewLayout(mView, mWindowParams);
        }
    }

    private void updateNameAndPhone(UCarCommon.CallInfo info) {
        if (TextUtils.isEmpty(info.getNumber())) {
            mCallNumber.setText(info.getName());
        } else if (TextUtils.isEmpty(info.getName())) {
            mCallNumber.setText(info.getNumber());
        } else if (TextUtils.isEmpty(info.getName()) && TextUtils.isEmpty(info.getNumber())) {
            mCallNumber.setText(R.string.unknown);
        } else if (TextUtils.equals(info.getName(), info.getNumber())) {
            mCallNumber.setText(info.getNumber());
        } else {
            mCallNumber.setText(String.format(mContext.getString(R.string.call_name_and_phone_number), info.getName(), info.getNumber()));
        }
    }

    private void updateDuration(long s) {
        if (s >= HOUR_IN_SECONDS) {
            mCallState.setText(String.format(mContext.getString(R.string.call_active_format_hour_minute_second), s / HOUR_IN_SECONDS, (s % HOUR_IN_SECONDS) / MINUTE_IN_SECONDS, (s % MINUTE_IN_SECONDS)));
        } else {
            mCallState.setText(String.format(mContext.getString(R.string.call_active_format_minute_second), (s % HOUR_IN_SECONDS) / MINUTE_IN_SECONDS, (s % MINUTE_IN_SECONDS)));
        }
    }

    public void hide() {
        mHandler.removeCallbacks(mUpdateTime);
        if (mView.getParent() != null)
            mWindowManager.removeView(mView);
    }
}