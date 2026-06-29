package com.discuz.foxapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * RecyclerView adapter for server address list.
 * Displays server URLs with a delete button.
 */
public class ServerListAdapter extends RecyclerView.Adapter<ServerListAdapter.ViewHolder> {

    private final List<String> servers;
    private final OnServerClickListener listener;
    private final OnServerDeleteListener deleteListener;

    public interface OnServerClickListener {
        void onServerClick(String serverUrl);
    }

    public interface OnServerDeleteListener {
        void onServerDelete(String serverUrl, int position);
    }

    public ServerListAdapter(List<String> servers, OnServerClickListener listener, OnServerDeleteListener deleteListener) {
        this.servers = servers;
        this.listener = listener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_server, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String server = servers.get(position);
        holder.tvServer.setText(server);

        // Show/hide delete button on long press or always show
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onServerDelete(server, holder.getAdapterPosition());
            }
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onServerClick(server);
            }
        });
    }

    @Override
    public int getItemCount() {
        return servers.size();
    }

    public void removeItem(int position) {
        if (position >= 0 && position < servers.size()) {
            servers.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, servers.size());
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvServer;
        ImageButton btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            tvServer = itemView.findViewById(R.id.tvServerUrl);
            btnDelete = itemView.findViewById(R.id.btnDeleteServer);
        }
    }
}
