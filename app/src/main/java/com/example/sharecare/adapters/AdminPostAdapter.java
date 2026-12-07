package com.example.sharecare.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.sharecare.R;
import com.example.sharecare.models.SharenestProduct;

import java.util.ArrayList;
import java.util.List;

public class AdminPostAdapter extends RecyclerView.Adapter<AdminPostAdapter.PostViewHolder> {

    public interface OnPostActionListener {
        void onItemClick(SharenestProduct product);
        void onHideOrDeletePost(SharenestProduct product);
        void onShowPost(SharenestProduct product);
    }

    private final List<SharenestProduct> postList = new ArrayList<>();
    private final OnPostActionListener actionListener;

    public AdminPostAdapter(OnPostActionListener actionListener) {
        this.actionListener = actionListener;
    }

    public void submitList(List<SharenestProduct> newPosts) {
        postList.clear();
        if (newPosts != null) {
            postList.addAll(newPosts);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        SharenestProduct item = postList.get(position);
        holder.bind(item, actionListener);
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {

        private final ImageView imgThumbnail;
        private final TextView tvTitle;
        private final TextView tvAuthor;
        private final TextView tvStatus;
        private final TextView btnAction;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumbnail = itemView.findViewById(R.id.imgThumbnail);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAuthor = itemView.findViewById(R.id.tvAuthor);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            btnAction = itemView.findViewById(R.id.btnAction);
        }

        public void bind(SharenestProduct item, OnPostActionListener listener) {
            Context context = itemView.getContext();

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });

            tvTitle.setText(item.name != null && !item.name.trim().isEmpty() ? item.name : "Bài đăng không tên");
            tvAuthor.setText(item.address != null && !item.address.trim().isEmpty() ? item.address : "Người dùng");

            boolean isHidden = "HIDDEN".equalsIgnoreCase(item.status);

            if (isHidden) {
                tvStatus.setText("Đã ẩn");
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.chip_rejected_text));
            } else {
                tvStatus.setText("Còn khả dụng");
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.chip_accepted_text));
            }

            btnAction.setText("Xem chi tiết");
            btnAction.setTextColor(ContextCompat.getColor(context, R.color.chip_info_text));
            btnAction.setBackgroundResource(R.drawable.bg_btn_blue_soft);
            btnAction.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });

            if (item.coverImageUrl != null && !item.coverImageUrl.trim().isEmpty()) {
                Glide.with(context)
                        .load(item.coverImageUrl)
                        .placeholder(R.drawable.bg_image_placeholder)
                        .error(R.drawable.bg_image_placeholder)
                        .into(imgThumbnail);
            } else {
                imgThumbnail.setImageResource(R.drawable.bg_image_placeholder);
            }
        }
    }
}
