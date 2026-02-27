package com.bicv.carlink.app;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.VpnService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ucar.vehiclesdk.IShareNetworkCallback;
import com.ucar.vehiclesdk.UCarAdapter;
import com.ucar.vehiclesdk.UCarCommon;
import com.bicv.carlink.CarBt.CarBtInfo;
import com.bicv.carlink.R;
import com.bicv.carlink.MainActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class UCarDrawerFragment extends Fragment {
    private static final String TAG = "UCarDrawerFragment";
    private static final String CHANNEL_ID = "share-network-service-channel";
    private static final int NOT_PLAYING_APP_ID = -1;
    private static final int UNKNOWN_PLAYING_APP_ID = 0;

    private Handler mHandler;
    private boolean mIsLandscape;
    private final List<CarBtInfo> mDevices = new ArrayList<>();
    private ViewGroup mVgMusicContainer;
    private TextView mTvMusicTitle;
    private TextView mTvMusicArtist;
    private TextView mTvNavigationTitle1;
    private TextView mTvNavigationTitle2;
    private ImageView mIvMusicCover;
    private ImageView mIvMusicCoverBadge;
    private ImageView mIvMusicPlayPrevious;
    private ImageView mIvMusicPlay;
    private ImageView mIvMusicPlayNext;
    private ImageView mIvMusicFavorite;
    private ImageView mIvNavigationIcon;
    private String mMusicTitle;
    private String mMusicArtist;
    private RecyclerView mRecyclerView;
    private Switch mShareNetworkSwitch;
    private TextView mShareNetworkTitle;
    private TextView mShareNetworkContent;
    private BluetoothDevicesAdapter mAdapter;
    private boolean mIsPlaying = false;
    private boolean mIsFavorite = false;
    private boolean mIsCreateVpnChannel = false;
    private int mMusicCoverSize;
    private int mMusicAppId = NOT_PLAYING_APP_ID;
    private boolean mIsConnected = false;
    private boolean mIsWorkInNormalCast = false;
    private AtomicBoolean mIsRequestStartVpn = new AtomicBoolean(false);

    public interface IBtDeviceOnClickListener {
        void onClick(CarBtInfo device);
    }

    public UCarDrawerFragment() {
    }

    public void setParams(Handler handler, boolean isLandscape) {
        mHandler = handler;
        mIsLandscape = isLandscape;
    }

    public void updateConnectionState(boolean connectionIsConnected, boolean isNormalCast, List<CarBtInfo> devices) {
        mIsConnected = connectionIsConnected;
        mIsWorkInNormalCast = isNormalCast;
        mDevices.clear();
        for (CarBtInfo info : devices) {
            mDevices.add(info.copy());
        }
        if (mRecyclerView != null && mAdapter != null) {
            if (!connectionIsConnected) {
                recycleDrawable(mIvMusicCover.getDrawable());
                recycleDrawable(mIvMusicCoverBadge.getDrawable());
                mMusicTitle = null;
                mMusicArtist = null;
                mMusicCoverSize = 0;
                mIsPlaying = false;
                mIsFavorite = false;
                mTvMusicTitle.setText("");
                mTvMusicArtist.setText("");
                mIvMusicCover.setImageBitmap(BitmapFactory.decodeResource(getResources(), R.drawable.ucar));
                mIvMusicCoverBadge.setImageDrawable(null);
                mIvMusicCoverBadge.setVisibility(View.GONE);
                mIvMusicPlay.setImageResource(R.drawable.ic_play);
                mIvMusicFavorite.setImageResource(R.drawable.ic_baseline_favorite_border_24);
                mIvNavigationIcon.setImageResource(R.drawable.ic_baseline_navigation_24_white);
                mTvNavigationTitle1.setText("");
                mTvNavigationTitle2.setText("");
            }
            mAdapter.updateData(mDevices);
        }
    }

    public void updateMusicInfo(UCarCommon.MusicInfo info, ArrayList<UCarCommon.AppDetailInfo> detailList) {
        if (!TextUtils.equals(mMusicTitle, info.getTitle())
                || !TextUtils.equals(mMusicArtist, info.getAuthorName())
                || (info.getCover() != null && mMusicCoverSize != info.getCover().length)
                || mIsPlaying != info.isPlaying() || mIsFavorite != info.isFavorite()) {
            mMusicAppId = info.getAppId();
            mMusicTitle = info.getTitle();
            mMusicArtist = info.getArtistName();
            mTvMusicTitle.setText(mMusicTitle);
            mTvMusicArtist.setText(mMusicArtist);
            recycleDrawable(mIvMusicCover.getDrawable());
            recycleDrawable(mIvMusicCoverBadge.getDrawable());
            if (info.getCover() != null && info.getCover().length > 0) {
                mMusicCoverSize = info.getCover().length;
                mIvMusicCover.setImageBitmap(BitmapFactory.decodeByteArray(info.getCover(), 0, info.getCover().length));
                UCarCommon.AppDetailInfo found = null;
                for (UCarCommon.AppDetailInfo detailInfo : detailList) {
                    if (detailInfo.getGeneraIInfo().getAppId() == mMusicAppId) {
                        found = detailInfo;
                        break;
                    }
                }
                if (found != null) {
                    mIvMusicCoverBadge.setImageBitmap(BitmapFactory.decodeByteArray(found.getIcon(), 0, found.getIcon().length));
                    mIvMusicCoverBadge.setVisibility(View.VISIBLE);
                } else {
                    mIvMusicCoverBadge.setImageDrawable(null);
                    mIvMusicCoverBadge.setVisibility(View.GONE);
                }
            } else if (mMusicAppId != NOT_PLAYING_APP_ID && mMusicAppId != UNKNOWN_PLAYING_APP_ID) {
                UCarCommon.AppDetailInfo found = null;
                for (UCarCommon.AppDetailInfo detailInfo : detailList) {
                    if (detailInfo.getGeneraIInfo().getAppId() == mMusicAppId) {
                        found = detailInfo;
                        break;
                    }
                }
                if (found != null) {
                    mIvMusicCover.setImageBitmap(BitmapFactory.decodeByteArray(found.getIcon(), 0, found.getIcon().length));
                } else {
                    mIvMusicCover.setImageBitmap(BitmapFactory.decodeResource(getResources(), R.drawable.ucar));
                }
                mIvMusicCoverBadge.setImageDrawable(null);
                mIvMusicCoverBadge.setVisibility(View.GONE);
            } else {
                mIvMusicCover.setImageBitmap(BitmapFactory.decodeResource(getResources(), R.drawable.ucar));
                mIvMusicCoverBadge.setImageDrawable(null);
                mIvMusicCoverBadge.setVisibility(View.GONE);
            }
            if (info.isPlaying()) {
                mIvMusicPlay.setImageResource(R.drawable.ic_play_pause);
            } else {
                mIvMusicPlay.setImageResource(R.drawable.ic_play);
            }
            mIsPlaying = info.isPlaying();
            if (info.isFavorite()) {
                mIvMusicFavorite.setImageResource(R.drawable.ic_baseline_favorite_24);
            } else {
                mIvMusicFavorite.setImageResource(R.drawable.ic_baseline_favorite_border_24);
            }
            mIsFavorite = info.isFavorite();
        }
    }

    public void updateNavigationInfo(UCarCommon.NavigationInfo info) {
        recycleDrawable(mIvNavigationIcon.getDrawable());
        if (info.isNavigating()) {
            final byte[] icon = info.getDirectionIcon();
            if (icon != null) {
                mIvNavigationIcon.setImageBitmap(BitmapFactory.decodeByteArray(icon, 0, icon.length));
            } else {
                mIvNavigationIcon.setImageResource(R.drawable.ic_baseline_navigation_24_white);
            }
            if (TextUtils.isEmpty(info.getTitle1())) {
                if (TextUtils.isEmpty(info.getDistance()) && TextUtils.isEmpty(info.getDistanceUnit())) {
                    mTvNavigationTitle1.setText("");
                } else {
                    SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder();
                    if (!TextUtils.isEmpty(info.getDistance()) && !TextUtils.isEmpty(info.getDistanceUnit())) {
                        spannableStringBuilder.append(info.getDistance());
                        spannableStringBuilder.setSpan(new RelativeSizeSpan(2f), 0, spannableStringBuilder.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        spannableStringBuilder.append(" ").append(info.getDistanceUnit());
                    } else if (!TextUtils.isEmpty(info.getDistance())) {
                        spannableStringBuilder.append(info.getDistance());
                    } else {
                        spannableStringBuilder.append(info.getDistanceUnit());
                    }
                    mTvNavigationTitle1.setText(spannableStringBuilder);
                }
            } else {
                mTvNavigationTitle1.setText(info.getTitle1());
            }
            if (TextUtils.isEmpty(info.getTitle2())) {
                if (TextUtils.isEmpty(info.getOperation()) && TextUtils.isEmpty(info.getWhere())) {
                    mTvNavigationTitle2.setText("");
                } else {
                    SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder();
                    if (!TextUtils.isEmpty(info.getOperation())) {
                        spannableStringBuilder.append(info.getOperation());
                        spannableStringBuilder.setSpan(new ForegroundColorSpan(
                                        ContextCompat.getColor(mTvNavigationTitle2.getContext(), R.color.darker_white)),
                                0, spannableStringBuilder.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    if (!TextUtils.isEmpty(info.getWhere())) {
                        spannableStringBuilder.append(" ").append(info.getWhere());
                    }
                    mTvNavigationTitle2.setText(spannableStringBuilder);
                }
            } else {
                mTvNavigationTitle2.setText(info.getTitle2());
            }
        } else {
            mIvNavigationIcon.setImageResource(R.drawable.ic_baseline_navigation_24_white);
            mTvNavigationTitle1.setText("");
            mTvNavigationTitle2.setText("");
        }
    }

    public void changeShareNetworkState(boolean isStart, boolean isUpdateSwitch) {
        if (isStart) {
            if (mIsRequestStartVpn.compareAndSet(false, true)) {
                UCarAdapter.getInstance().registerShareNetworkCb(mShareStatChangeCallback);
                if (VpnService.prepare(getContext()) != null) {
                    startUserAuthorizationActivity();
                } else {
                    UCarAdapter.getInstance().startShareNetwork();
                }
            }
        } else {
            if (mIsRequestStartVpn.compareAndSet(true, false)) {
                UCarAdapter.getInstance().unregisterShareNetworkCb(mShareStatChangeCallback);
                UCarAdapter.getInstance().stopShareNetwork();
            }
        }
        if (isUpdateSwitch) {
            changeShareNetworkSwitchState(isStart);
        }
    }

    private void changeShareNetworkSwitchState(boolean isChecked) {
        if (isChecked != mShareNetworkSwitch.isChecked()) {
            mShareNetworkSwitch.setChecked(isChecked);
        }
    }

    public void updateShareNetworkView(UCarCommon.WorkMode workMode) {
        int visibility = workMode.isSupportShareNetwork() ? View.VISIBLE : View.INVISIBLE;
        Log.d(TAG, "updateShareNetworkView: " + visibility);
        mShareNetworkSwitch.setVisibility(visibility);
        mShareNetworkTitle.setVisibility(visibility);
        mShareNetworkContent.setVisibility(visibility);
    }

    private void recycleDrawable(Drawable drawable) {
        if (drawable instanceof BitmapDrawable) {
            final BitmapDrawable bitmapDrawable = (BitmapDrawable) drawable;
            final Bitmap bitmap = bitmapDrawable.getBitmap();
            if (bitmap != null && !bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(mIsLandscape ? R.layout.fragment_ucar_drawer_landscape
                : R.layout.fragment_ucar_drawer_portrait, container, false);
        mVgMusicContainer = view.findViewById(R.id.cstl_music_info_container);
        mVgMusicContainer.setOnClickListener(v -> {
            if (mIsWorkInNormalCast) return;
            if (mMusicAppId != NOT_PLAYING_APP_ID && mMusicAppId != UNKNOWN_PLAYING_APP_ID) {
                Message message = mHandler.obtainMessage();
                message.what = MainActivity.MSG_REMOTE_APP_CLICKED;
                message.arg1 = mMusicAppId;
                mHandler.sendMessage(message);
            }
        });
        mTvMusicTitle = view.findViewById(R.id.tv_music_title);
        mTvMusicArtist = view.findViewById(R.id.tv_music_artist);
        mIvMusicCover = view.findViewById(R.id.iv_music_cover);
        mIvMusicCoverBadge = view.findViewById(R.id.iv_music_cover_badge);
        mIvMusicPlayPrevious = view.findViewById(R.id.iv_music_play_previous);
        mIvMusicPlayPrevious.setOnClickListener(v -> {
            if (mIsConnected) {
                UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PREVIOUS, 0);
                mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PREVIOUS, 0));
            }
        });
        mIvMusicPlay = view.findViewById(R.id.iv_music_play);
        mIvMusicPlay.setOnClickListener(v -> {
            if (mIsConnected) {
                UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, mIsPlaying
                        ? UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PAUSE : UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PLAY, 0);
                mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, mIsPlaying
                        ? UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PAUSE : UCarCommon.KeyCodeType.KEY_CODE_MEDIA_PLAY, 0));
            }
        });
        mIvMusicPlayNext = view.findViewById(R.id.iv_music_play_next);
        mIvMusicPlayNext.setOnClickListener(v -> {
            if (mIsConnected) {
                UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_NEXT, 0);
                mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP, UCarCommon.KeyCodeType.KEY_CODE_MEDIA_NEXT, 0));
            }
        });
        mIvMusicFavorite = view.findViewById(R.id.iv_music_favorite);
        mIvMusicFavorite.setOnClickListener(v -> {
            if (mIsConnected) {
                UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_DOWN,
                        UCarCommon.KeyCodeType.KEY_CODE_MEDIA_FAVOR, 0);
                mHandler.post(() -> UCarAdapter.getInstance().sendKeyEvent(UCarCommon.KeyEventActionType.KEY_EVENT_ACTION_UP,
                        UCarCommon.KeyCodeType.KEY_CODE_MEDIA_FAVOR, 0));
            }
        });
        mRecyclerView = view.findViewById(R.id.rv_bluetooth_device_list);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mAdapter = new BluetoothDevicesAdapter(inflater, mIsLandscape, device -> {
            Message message = mHandler.obtainMessage();
            message.what = MainActivity.MSG_CONNECT_BLUETOOTH_DEVICE;
            message.obj = device.getDeviceMac();
            mHandler.sendMessage(message);
        });
        mAdapter.updateData(mDevices);
        mRecyclerView.setAdapter(mAdapter);
        mIvNavigationIcon = view.findViewById(R.id.iv_navigation_icon);
        mTvNavigationTitle1 = view.findViewById(R.id.tv_navigation_title1);
        mTvNavigationTitle2 = view.findViewById(R.id.tv_navigation_title2);

        mShareNetworkSwitch = view.findViewById(R.id.share_switch);
        mShareNetworkTitle = view.findViewById(R.id.share_network_title);
        mShareNetworkContent = view.findViewById(R.id.share_network_content);
        mShareNetworkSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> changeShareNetworkState(isChecked, false));
        Log.d(TAG, "onCreateView");
        return view;
    }

    private static final class BluetoothDevicesAdapter extends RecyclerView.Adapter<ViewHolder> {
        private final LayoutInflater mLayoutInflater;
        private final boolean mIsLandscape;
        private final List<CarBtInfo> mList = new ArrayList<>();
        private final IBtDeviceOnClickListener mListener;

        public BluetoothDevicesAdapter(LayoutInflater inflater, boolean isLandscape, IBtDeviceOnClickListener listener) {
            mLayoutInflater = inflater;
            mIsLandscape = isLandscape;
            mListener = listener;
        }

        public void updateData(List<CarBtInfo> list) {
            DiffUtil.DiffResult result = DiffUtil.calculateDiff(new DiffCallback(mList, list), true);
            mList.clear();
            mList.addAll(list);
            result.dispatchUpdatesTo(this);
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = mLayoutInflater.inflate(mIsLandscape ? R.layout.layout_item_bluetooth_device_landscape
                    : R.layout.layout_item_bluetooth_device_portrait, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            final CarBtInfo info = mList.get(position);
            holder.itemView.setOnClickListener(v -> mListener.onClick(info));
            holder.updateData(info);
        }

        @Override
        public int getItemCount() {
            return mList.size();
        }
    }

    private static final class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView mTvName;
        private final TextView mTvAddress;
        private final TextView mTvCarlinkState;
        private final TextView mTvBtState;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            mTvName = itemView.findViewById(R.id.tv_bluetooth_device_name);
            mTvAddress = itemView.findViewById(R.id.tv_bluetooth_device_mac);
            mTvCarlinkState = itemView.findViewById(R.id.tv_bluetooth_device_carlink_connect_state);
            mTvBtState = itemView.findViewById(R.id.tv_bluetooth_device_connect_state);
        }

        private void updateData(CarBtInfo device) {
            mTvName.setText(device.getDeviceName());
            mTvAddress.setText(device.getDeviceMac());
            switch (device.getCarlinkConnectState()) {
                case CarBtInfo.CARLINK_CONNECT_STATE_START_ADV:
                    mTvCarlinkState.setText(R.string.sending_expect_phone_advertise);
                    mTvCarlinkState.setTextColor(ContextCompat.getColor(mTvCarlinkState.getContext(), R.color.colorAccent));
                    break;
                case CarBtInfo.CARLINK_CONNECT_STATE_CONNECTING:
                    mTvCarlinkState.setText(R.string.connecting);
                    mTvCarlinkState.setTextColor(ContextCompat.getColor(mTvCarlinkState.getContext(), R.color.colorAccent));
                    break;
                case CarBtInfo.CARLINK_CONNECT_STATE_CONNECTED:
                    mTvCarlinkState.setText(R.string.connected);
                    mTvCarlinkState.setTextColor(ContextCompat.getColor(mTvCarlinkState.getContext(), R.color.darker_green));
                    break;
                case CarBtInfo.CARLINK_CONNECT_STATE_DISCONNECT:
                    mTvCarlinkState.setText(R.string.not_connect);
                    mTvCarlinkState.setTextColor(ContextCompat.getColor(mTvCarlinkState.getContext(), R.color.colorAccent));
                    break;
            }
            switch (device.getBluetoothConnectState()) {
                case CarBtInfo.BLUETOOTH_CONNECT_STATE_FINDING:
                case CarBtInfo.BLUETOOTH_CONNECT_STATE_CONNECTING:
                    mTvBtState.setText(R.string.connecting);
                    mTvBtState.setTextColor(ContextCompat.getColor(mTvBtState.getContext(), R.color.colorAccent));
                    break;
                case CarBtInfo.BLUETOOTH_CONNECT_STATE_CONNECTED:
                    mTvBtState.setText(R.string.connected);
                    mTvBtState.setTextColor(ContextCompat.getColor(mTvBtState.getContext(), R.color.darker_green));
                    break;
                case CarBtInfo.BLUETOOTH_CONNECT_STATE_DISCONNECT:
                    mTvBtState.setText(R.string.not_connect);
                    mTvBtState.setTextColor(ContextCompat.getColor(mTvBtState.getContext(), R.color.colorAccent));
                    break;
            }
        }
    }

    private static final class DiffCallback extends DiffUtil.Callback {
        private final List<CarBtInfo> mOldList = new ArrayList<>();
        private final List<CarBtInfo> mNewList = new ArrayList<>();

        public DiffCallback(List<CarBtInfo> oldList, List<CarBtInfo> newList) {
            mOldList.addAll(oldList);
            mNewList.addAll(newList);
        }

        @Override
        public int getOldListSize() {
            return mOldList.size();
        }

        @Override
        public int getNewListSize() {
            return mNewList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
            return true;
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            return mOldList.get(oldItemPosition).isSame(mNewList.get(newItemPosition));
        }
    }

    private IShareNetworkCallback mShareStatChangeCallback = new IShareNetworkCallback() {
        @Override
        public void onShareStatChange(long monthDataUsage, long dayDataUsage, long curDataUsage) {
            Log.i(TAG, "shareStatChange: monthDataUsage = " + monthDataUsage +
                    ", dayDataUsage = " + dayDataUsage + ", curDataUsage = " + curDataUsage);
        }

        @Override
        public void onShareNetworkFailed() {
            Log.i(TAG, "shareNetworkFailed");
        }

        @Override
        public void onShareNetworkSuccess() {
            Log.i(TAG, "shareNetworkSuccess");
        }

        @Override
        public Notification getVpnNotification() {
            Log.d(TAG, "createNotificationChannel");
            if (!mIsCreateVpnChannel) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID, TAG,
                        NotificationManager.IMPORTANCE_LOW);
                NotificationManager notificationManager = (NotificationManager)getContext().getSystemService(Context.NOTIFICATION_SERVICE);
                if (notificationManager != null) {
                    notificationManager.createNotificationChannel(channel);
                }
                mIsCreateVpnChannel = true;
            }

            NotificationCompat.Builder builder = new NotificationCompat.Builder(getContext(), CHANNEL_ID)
                    .setContentTitle(getString(R.string.share_network_notification_title))
                    .setContentText(getString(R.string.share_network_notification_text))
                    .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setPriority(NotificationCompat.PRIORITY_LOW);
            return builder.build();
        }
    };

    private final ActivityResultLauncher<Intent> requestVpnActivityLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Log.d(TAG, "user authorization result: " + result);
                if (result.getResultCode() == Activity.RESULT_OK) {
                    UCarAdapter.getInstance().startShareNetwork();
                } else {
                    changeShareNetworkState(false, true);
                }
            });

    private void startUserAuthorizationActivity() {
        Log.d(TAG, "startUserAuthorizationActivity");
        Intent intent = VpnService.prepare(getContext());
        requestVpnActivityLauncher.launch(intent);
    }
}
