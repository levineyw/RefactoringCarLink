package com.bicv.carlink.app.floating.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bicv.carlink.R;
import com.bicv.carlink.app.floating.bean.SelectInfo;

import java.util.List;

public class SelectAdapter extends RecyclerView.Adapter<SelectAdapter.ViewHolder> {

    private List<SelectInfo> mDataList;
    private int mSelectId = 0;
    private Context mContext;
    private OnItemSelectedListener mOnItemSelectedListener;
    private int mItemHeight;

    public SelectAdapter(Context context, List<SelectInfo> dataList, int itemHeight) {
        this.mContext = context;
        this.mDataList = dataList;
        mItemHeight = itemHeight;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.select_item, parent, false);
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        lp.height = mItemHeight;
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SelectInfo selectInfo = mDataList.get(position);
        holder.tvName.setText(selectInfo.getName());
        if (selectInfo.getId() == mSelectId) {
            holder.tvName.setTextColor(ContextCompat.getColor(mContext, R.color.highlight_color));
            holder.ivSelected.setVisibility(View.VISIBLE);
        } else {
            holder.tvName.setTextColor(ContextCompat.getColor(mContext, R.color.black));
            holder.ivSelected.setVisibility(View.GONE);
        }

        if (position != getItemCount() - 1) {
            holder.viewDivider.setVisibility(View.VISIBLE);
        } else {
            holder.viewDivider.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (mSelectId == selectInfo.getId()) {
                return;
            }
            mSelectId = selectInfo.getId();
            notifyDataSetChanged();
            if (mOnItemSelectedListener != null) {
                mOnItemSelectedListener.onItemSelected(selectInfo);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mDataList.size();
    }

    public void setSelectId(int selectId) {
        this.mSelectId = selectId;
    }

    public void setOnItemSelectedListener(OnItemSelectedListener onItemSelectedListener) {
        this.mOnItemSelectedListener = onItemSelectedListener;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvName;
        ImageView ivSelected;
        View viewDivider;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            ivSelected = itemView.findViewById(R.id.iv_selected);
            viewDivider = itemView.findViewById(R.id.view_divider);
        }
    }

    public interface OnItemSelectedListener {
        void onItemSelected(SelectInfo selectInfo);
    }
}
