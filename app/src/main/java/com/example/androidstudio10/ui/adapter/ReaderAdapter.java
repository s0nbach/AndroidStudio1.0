package com.example.androidstudio10.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Reader;

import java.util.ArrayList;
import java.util.List;

public class ReaderAdapter extends RecyclerView.Adapter<ReaderAdapter.ReaderViewHolder> {

    private final List<Reader> items = new ArrayList<>();

    public void submitList(List<Reader> readers) {
        items.clear();
        if (readers != null) {
            items.addAll(readers);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReaderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reader, parent, false);
        return new ReaderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReaderViewHolder holder, int position) {
        Reader r = items.get(position);
        holder.tvCodeName.setText(r.getMaThe() + " – " + r.getHoTen());
        String phone = (r.getSdt() == null || r.getSdt().isEmpty()) ? "" : " • " + r.getSdt();
        holder.tvEmailPhone.setText(r.getEmail() + phone);
        holder.tvOpenCount.setText(r.getSoPhieuMo() + " phiếu mở");
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ReaderViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCodeName;
        final TextView tvEmailPhone;
        final TextView tvOpenCount;

        ReaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCodeName = itemView.findViewById(R.id.tv_reader_code_name);
            tvEmailPhone = itemView.findViewById(R.id.tv_reader_email_phone);
            tvOpenCount = itemView.findViewById(R.id.tv_reader_open_count);
        }
    }
}
