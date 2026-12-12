package com.example.tether;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SecurityLogAdapter extends RecyclerView.Adapter<SecurityLogAdapter.LogViewHolder> {

    private final Context context;
    private List<SecurityLog> logList;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());

    public SecurityLogAdapter(Context context, List<SecurityLog> logList) {
        this.context = context;
        this.logList = logList;
    }

    public void updateData(List<SecurityLog> newLogs) {
        this.logList = newLogs;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_security_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        SecurityLog log = logList.get(position);
        holder.tvEventType.setText(log.getEventType());
        holder.tvTimestamp.setText(dateFormat.format(new Date(log.getTimestamp())));
        holder.tvDetails.setText(log.getDetails());

        // Severity badge
        String severity = log.getSeverity();
        holder.tvSeverity.setText(severity);
        if ("CRITICAL".equalsIgnoreCase(severity)) {
            holder.tvSeverity.setTextColor(Color.WHITE);
            holder.tvSeverity.setBackgroundColor(Color.parseColor("#D32F2F"));
        } else if ("WARNING".equalsIgnoreCase(severity)) {
            holder.tvSeverity.setTextColor(Color.WHITE);
            holder.tvSeverity.setBackgroundColor(Color.parseColor("#F57C00"));
        } else {
            holder.tvSeverity.setTextColor(Color.WHITE);
            holder.tvSeverity.setBackgroundColor(Color.parseColor("#388E3C"));
        }

        // Location link
        String loc = log.getLocationLink();
        if (loc != null && !loc.isEmpty()) {
            holder.btnOpenLocation.setVisibility(View.VISIBLE);
            holder.btnOpenLocation.setOnClickListener(v -> {
                try {
                    String url = loc;
                    int idx = loc.indexOf("http");
                    if (idx != -1) {
                        int space = loc.indexOf(" ", idx);
                        url = space != -1 ? loc.substring(idx, space) : loc.substring(idx);
                    }
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    context.startActivity(intent);
                } catch (Throwable ignored) { }
            });
        } else {
            holder.btnOpenLocation.setVisibility(View.GONE);
        }

        // Photo thumbnail
        String photoPath = log.getPhotoPath();
        if (photoPath != null && !photoPath.isEmpty() && new File(photoPath).exists()) {
            try {
                Bitmap bitmap = BitmapFactory.decodeFile(photoPath);
                if (bitmap != null) {
                    holder.ivPhotoThumbnail.setImageBitmap(bitmap);
                    holder.ivPhotoThumbnail.setVisibility(View.VISIBLE);
                } else {
                    holder.ivPhotoThumbnail.setVisibility(View.GONE);
                }
            } catch (Throwable t) {
                holder.ivPhotoThumbnail.setVisibility(View.GONE);
            }
        } else {
            holder.ivPhotoThumbnail.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return logList != null ? logList.size() : 0;
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        TextView tvEventType, tvSeverity, tvTimestamp, tvDetails;
        Button btnOpenLocation;
        ImageView ivPhotoThumbnail;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEventType = itemView.findViewById(R.id.tvEventType);
            tvSeverity = itemView.findViewById(R.id.tvSeverity);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            btnOpenLocation = itemView.findViewById(R.id.btnOpenLocation);
            ivPhotoThumbnail = itemView.findViewById(R.id.ivPhotoThumbnail);
        }
    }
}
