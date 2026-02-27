package com.bicv.carlink.app.single;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.ucar.vehiclesdk.UCarSurfaceView;
import com.bicv.carlink.R;

public class UCarSurfaceFragment extends Fragment {
    private static final String TAG = "UCarSurfaceFragment";
    private static final int ANIMATION_DURATION = 150;
    private static final int UN_SET = -1;
    private String mDeviceId;
    private int mExpectedDisplayWidth;
    private int mExpectedDisplayHeight;
    private boolean mDestroyByRemote = false;
    private int mLastResumeAppId = UN_SET;
    private int mAppId;
    private boolean mIsWorkInNormalCast;
    private boolean mIsStartCast;
    private UCarSurfaceView mSurfaceView;
    private View mSplashView;
    private final SurfaceHolder.Callback mSurfaceHolderCallback = new SurfaceHolder.Callback() {
        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            Log.d(TAG, "surfaceCreated");
            holder.setSizeFromLayout();
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            Log.i(TAG, "surfaceChanged, width:" + width + ",height:" + height);
            if (!startCast(holder)) {
                Log.i(TAG, "SurfaceHolder or Surface is null or invalid");
                pauseCast();
            }
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            Log.d(TAG, "surfaceDestroyed");
            pauseCast();
        }
    };

    public UCarSurfaceFragment() {
    }

    public void setParams(String deviceId,
                          int appId,
                          int expectedDisplayWidth,
                          int expectedDisplayHeight,
                          boolean isWorkInNormalCast,
                          UCarCommon.AppState appState) {
        mDeviceId = deviceId;
        mAppId = appId;
        mIsWorkInNormalCast = isWorkInNormalCast;
        if (getView() == null) {
            mExpectedDisplayWidth = expectedDisplayWidth;
            mExpectedDisplayHeight = expectedDisplayHeight;
            return;
        }
        resetSurfaceContainerSize(getView().findViewById(R.id.surface_view));
        resumeApp(appState == UCarCommon.AppState.STARTED);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ucar_surface, container, false);
        mSplashView = view.findViewById(R.id.fl_splash_container);
        mSurfaceView = view.findViewById(R.id.surface_view);
        mSurfaceView.getHolder().addCallback(mSurfaceHolderCallback);
        resetSurfaceContainerSize(view.findViewById(R.id.surface_view));
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        startCast(mSurfaceView.getHolder());
    }

    @Override
    public void onPause() {
        super.onPause();
        if (!mDestroyByRemote) {
            mLastResumeAppId = UN_SET;
        }
    }

    private void resetSurfaceContainerSize(View surfaceContainer) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) surfaceContainer.getLayoutParams();
        lp.width = mExpectedDisplayWidth;
        lp.height = mExpectedDisplayHeight;
        lp.gravity = Gravity.CENTER;
        surfaceContainer.setLayoutParams(lp);
        if (mIsWorkInNormalCast) {
            mSplashView.setVisibility(View.GONE);
        }
    }

    private boolean startCast(SurfaceHolder holder) {
        if (holder != null
                && holder.getSurface() != null
                && holder.getSurface().isValid()) {
            if (!mIsStartCast) {
                UCarAdapter.getInstance().startCast(holder.getSurface(), mExpectedDisplayWidth, mExpectedDisplayHeight,
                        () -> {
                            if (!mIsWorkInNormalCast) {
                                mSurfaceView.post(() -> mSplashView.animate()
                                        .alpha(0).setDuration(ANIMATION_DURATION)
                                        .setInterpolator(new AccelerateDecelerateInterpolator())
                                        .setListener(new AnimatorListenerAdapter() {
                                            @Override
                                            public void onAnimationEnd(Animator animation) {
                                                mSplashView.setVisibility(View.GONE);
                                                mSplashView.setAlpha(1);
                                            }

                                            @Override
                                            public void onAnimationCancel(Animator animation) {
                                                mSplashView.setVisibility(View.GONE);
                                                mSplashView.setAlpha(1);
                                            }
                                        }).start());
                            }
                        });
                mIsStartCast = true;
            }
            resumeApp(false);
            return true;
        }
        return false;
    }

    private void pauseCast() {
        mIsStartCast = false;
        UCarAdapter.getInstance().pauseCast();
    }

    private void resumeApp(boolean forceWhenAppStarted) {
        if (mIsStartCast && (mLastResumeAppId != mAppId || forceWhenAppStarted)) {
            mLastResumeAppId = mAppId;
            UCarAdapter.getInstance().resumeApp(mDeviceId, mAppId);
        }
    }

    public void closeByRemote() {
        mDestroyByRemote = true;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mSurfaceView != null) {
            if (mSurfaceView.getHolder() != null) {
                mSurfaceView.getHolder().removeCallback(mSurfaceHolderCallback);
            }
        }
    }
}
