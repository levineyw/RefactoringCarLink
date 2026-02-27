package com.bicv.carlink.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.bicv.carlink.R;
import com.bicv.carlink.UCarConstants;
import com.bicv.carlink.MainActivity;
import com.bicv.carlink.UCarPackageInfo;
import com.bicv.carlink.drawable.RoundedDrawable;
import com.bicv.carlink.util.AppCategoryUtil;

import java.util.ArrayList;
import java.util.List;

public class UCarAppListFragment extends Fragment {
    private static final String TAG = "UCarAppListFragment";
    private Handler mHandler;
    private int mSizeOfRow;
    private int mSizeOfColumn;
    private int mCellHeight;
    private String mProductName;
    private Bitmap mProductIcon;
    private TextView mTvProductName;
    private ImageView mIvProductIcon;
    private ViewPager2 mViewPager;
    private PagerAdapter mPagerAdapter;
    private List<List<UCarPackageInfo>> mPages = new ArrayList<>();

    public interface IPackageOnClickListener {
        void onClick(UCarPackageInfo info);
    }

    public UCarAppListFragment() {
    }

    public void setParams(Context context, Handler handler, int heightPixels, int widthPixels,
                          String productName, Bitmap productIcon, List<UCarPackageInfo> allPackages) {
        mHandler = handler;
        int pagerHeight = heightPixels - context.getResources().getDimensionPixelSize(R.dimen.tab_height);
        if (heightPixels > widthPixels) {
            mCellHeight = pagerHeight / UCarConstants.SIZE_OF_COLUMN;
            mSizeOfRow = UCarConstants.SIZE_OF_COLUMN;
            mSizeOfColumn = UCarConstants.SIZE_OF_ROW;
        } else {
            mCellHeight = pagerHeight / UCarConstants.SIZE_OF_ROW;
            mSizeOfRow = UCarConstants.SIZE_OF_ROW;
            mSizeOfColumn = UCarConstants.SIZE_OF_COLUMN;
        }
        List<List<UCarPackageInfo>> list = new ArrayList<>();
        int count = 0;
        int countPerPage = mSizeOfRow * mSizeOfColumn;
        for (int i = 0; i < allPackages.size(); i++) {
            if (count / countPerPage > list.size() - 1) {
                List<UCarPackageInfo> listPerPage = new ArrayList<>();
                listPerPage.add(allPackages.get(i));
                list.add(listPerPage);
            } else {
                list.get(list.size() - 1).add(allPackages.get(i));
            }
            count++;
        }
        mProductName = productName;
        mProductIcon = productIcon;
        mPages.clear();
        mPages.addAll(list);
        if (mTvProductName != null && mIvProductIcon != null && mViewPager != null) {
            mTvProductName.setText(productName);
            mIvProductIcon.setImageBitmap(productIcon);
            if (!list.isEmpty()) {
                mViewPager.setOffscreenPageLimit(list.size());
            } else {
                mViewPager.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
            }
            mPagerAdapter.updateData(list);
        }
    }


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ucar_app_list, container, false);
        mTvProductName = view.findViewById(R.id.tv_product_name);
        mTvProductName.setText(mProductName);
        mIvProductIcon = view.findViewById(R.id.iv_product_icon);
        mIvProductIcon.setImageBitmap(mProductIcon);
        mViewPager = view.findViewById(R.id.vp_app_list);
        if (!mPages.isEmpty()) {
            mViewPager.setOffscreenPageLimit(mPages.size());
        } else {
            mViewPager.setOffscreenPageLimit(ViewPager2.OFFSCREEN_PAGE_LIMIT_DEFAULT);
        }
        mPagerAdapter = new PagerAdapter(mCellHeight, mSizeOfColumn, getChildFragmentManager(), getLifecycle(), info -> {
            Message message = mHandler.obtainMessage();
            message.what = MainActivity.MSG_REMOTE_APP_CLICKED;
            message.arg1 = info.getId();
            mHandler.sendMessage(message);
        });
        mPagerAdapter.updateData(mPages);
        mViewPager.setAdapter(mPagerAdapter);
        return view;
    }

    private static class PagerAdapter extends FragmentStateAdapter {
        private final List<UCarAppListPageFragment> mFragments = new ArrayList<>();
        private final IPackageOnClickListener mListener;
        private final int mCellHeight;
        private final int mSizeOfColumn;

        public PagerAdapter(int cellHeight,
                            int sizeOfColumn,
                            @NonNull FragmentManager fragmentManager,
                            @NonNull Lifecycle lifecycle,
                            IPackageOnClickListener listener) {
            super(fragmentManager, lifecycle);
            mCellHeight = cellHeight;
            mSizeOfColumn = sizeOfColumn;
            mListener = listener;
        }

        public void updateData(List<List<UCarPackageInfo>> list) {
            final int lastSize = mFragments.size();
            final int pageSize = list.size();
            if (lastSize != pageSize) {
                if (lastSize > pageSize) {
                    mFragments.subList(pageSize, lastSize).clear();
                    notifyItemRangeRemoved(pageSize, lastSize - pageSize);
                } else {
                    for (int i = 0; i < pageSize - lastSize; i++) {
                        UCarAppListPageFragment fragment = new UCarAppListPageFragment();
                        fragment.setParams(mCellHeight, mSizeOfColumn, mListener);
                        mFragments.add(fragment);
                    }
                    notifyItemRangeInserted(lastSize, pageSize - lastSize);
                }
            }
            for (int i = 0; i < pageSize; i++) {
                mFragments.get(i).updateData(list.get(i));
            }
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return mFragments.get(position);
        }

        @Override
        public int getItemCount() {
            return mFragments.size();
        }

        @Override
        public long getItemId(int position) {
            return mFragments.get(position).hashCode();
        }

        @Override
        public boolean containsItem(long itemId) {
            for (Fragment fragment : mFragments) {
                if (fragment.hashCode() == itemId) {
                    return true;
                }
            }
            return false;
        }
    }

    public static class UCarAppListPageFragment extends Fragment {
        private static final String TAG = "UCarAppListPageFragment";
        private List<UCarPackageInfo> mList = new ArrayList<>();
        private IPackageOnClickListener mListener;
        private RecyclerView mRecyclerView;
        private AppListAdapter mAppListAdapter;
        private int mSizeOfColumn;
        private int mCellHeight;

        public UCarAppListPageFragment() {
        }

        public void setParams(int cellHeight,
                              int sizeOfColumn,
                              IPackageOnClickListener listener) {
            mSizeOfColumn = sizeOfColumn;
            mCellHeight = cellHeight;
            mListener = listener;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            View view = inflater.inflate(R.layout.fragment_ucar_app_list_page, container, false);
            mRecyclerView = view.findViewById(R.id.rv_app_list_page);
            mRecyclerView.setLayoutManager(new GridLayoutManager(view.getContext(), mSizeOfColumn));
            mAppListAdapter = new AppListAdapter(inflater, mCellHeight, mListener);
            mRecyclerView.setAdapter(mAppListAdapter);
            mAppListAdapter.updateData(mList);
            return view;
        }

        public void updateData(List<UCarPackageInfo> list) {
            if (mAppListAdapter == null) {
                mList = list;
            } else {
                mList = list;
                mAppListAdapter.updateData(list);
            }
        }

        private static final class AppListAdapter extends RecyclerView.Adapter<ViewHolder> {
            private final LayoutInflater mLayoutInflater;
            private final List<UCarPackageInfo> mList = new ArrayList<>();
            private final IPackageOnClickListener mListener;
            private final int mCellHeight;

            public AppListAdapter(LayoutInflater inflater, int cellHeight, IPackageOnClickListener listener) {
                mLayoutInflater = inflater;
                mCellHeight = cellHeight;
                mListener = listener;
            }

            public void updateData(List<UCarPackageInfo> list) {
                DiffUtil.DiffResult result = DiffUtil.calculateDiff(new DiffCallback(mList, list), true);
                mList.clear();
                mList.addAll(list);
                result.dispatchUpdatesTo(this);
            }

            @NonNull
            @Override
            public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View view = mLayoutInflater.inflate(R.layout.layout_item_app_list, parent, false);
                ViewGroup.LayoutParams layoutParams = new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, mCellHeight);
                view.setLayoutParams(layoutParams);
                return new ViewHolder(view, mCellHeight);
            }

            @Override
            public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
                final UCarPackageInfo info = mList.get(position);
                holder.itemView.setOnClickListener(v -> mListener.onClick(info));
                holder.updateData(info);
            }

            @Override
            public int getItemCount() {
                return mList.size();
            }

            @Override
            public long getItemId(int position) {
                return position;
            }
        }

        private static final class ViewHolder extends RecyclerView.ViewHolder {
            private static final float CORNER_RADIUS_FACTOR = 4f;
            private final ImageView mAppLogo;
            private final TextView mAppName;
            private final int mCellHeight;

            public ViewHolder(@NonNull View itemView, int cellHeight) {
                super(itemView);
                mCellHeight = cellHeight;
                mAppLogo = itemView.findViewById(R.id.iv_app_logo);
                mAppName = itemView.findViewById(R.id.tv_app_name);
            }

            private void updateData(UCarPackageInfo info) {
                mAppName.setText(info.getName());
                if (info.getIcon() != null) {
                    float radius = mCellHeight / CORNER_RADIUS_FACTOR * (info.getIcon().getHeight() * 1f / mCellHeight);
                    RoundedDrawable drawable = new RoundedDrawable(mAppLogo.getResources(), info.getIcon(),
                            radius, radius * .8f);
                    drawable.setShowParking(!AppCategoryUtil.isAppCanStartUnParking(info.getCategory()));
                    mAppLogo.setImageDrawable(drawable);
                } else {
                    mAppLogo.setImageDrawable(null);
                }
            }
        }

        private static final class DiffCallback extends DiffUtil.Callback {
            private final List<UCarPackageInfo> mOldList = new ArrayList<>();
            private final List<UCarPackageInfo> mNewList = new ArrayList<>();

            public DiffCallback(List<UCarPackageInfo> oldList, List<UCarPackageInfo> newList) {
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
                return mOldList.get(oldItemPosition).isSame(mNewList.get(newItemPosition));
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldList.get(oldItemPosition).isSameIcon(mNewList.get(newItemPosition));
            }
        }
    }
}
