package com.example.sharecare.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.sharecare.R;
import com.example.sharecare.models.UserActivityLog;

import java.util.ArrayList;
import java.util.List;

public class UserActivityAdapter extends RecyclerView.Adapter<UserActivityAdapter.LogViewHolder> {

    private final List<UserActivityLog> logList = new ArrayList<>();

    public void submitList(List<UserActivityLog> newLogs) {
        logList.clear();
        if (newLogs != null) {
            logList.addAll(newLogs);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user_activity, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        UserActivityLog item = logList.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return logList.size();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvScreenName;
        private final TextView tvUserName;
        private final TextView tvTimestamp;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            tvScreenName = itemView.findViewById(R.id.tvScreenName);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
        }

        public void bind(UserActivityLog log) {
            tvScreenName.setText(log.getScreenName() != null ? log.getScreenName() : "Màn hình chức năng");
            tvUserName.setText(log.getUserName() != null ? log.getUserName() : "Người dùng");
            tvTimestamp.setText(log.getFormattedTime());
        }
    }
}
