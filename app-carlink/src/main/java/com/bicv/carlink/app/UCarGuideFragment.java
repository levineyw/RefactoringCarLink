package com.bicv.carlink.app;

import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ucar.sdk.BuildConfig;
import com.bicv.carlink.R;
import com.bicv.carlink.MainActivity;
import com.bicv.carlink.widget.UCarPinCodeView;

public class UCarGuideFragment extends Fragment {
    private static final String TAG = "UCarGuideFragment";
    private Handler mHandler;
    private UCarPinCodeView mPinCodeView;
    private TextView mTvDeviceName;
    private TextView mTvPrimaryHint;
    private View.OnClickListener mListener;

    public UCarGuideFragment() {
    }

    public void setParams(Handler handler) {
        mHandler = handler;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ucar_guide, container, false);
        view.findViewById(R.id.tv_exit).setOnClickListener(v -> {
            mHandler.sendEmptyMessage(MainActivity.MSG_EXIT_GUID_FRAGMENT);
        });
        mTvDeviceName = view.findViewById(R.id.tv_device_name);
        mTvPrimaryHint = view.findViewById(R.id.tv_primary_hint);
        mPinCodeView = view.findViewById(R.id.upc_pin_code);
        TextView textView = view.findViewById(R.id.tv_sdk_version);
        textView.setText(BuildConfig.SDK_VERSION);
        return view;
    }

    public void updateUI(String pinCode, String deviceName, String primaryHint) {
        if (pinCode != null) {
            mPinCodeView.setPinCode(pinCode);
        }
        if (deviceName != null) {
            mTvDeviceName.setText(deviceName);
        }
        mTvPrimaryHint.setText(primaryHint);
    }
}

