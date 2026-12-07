package com.example.androidstudio10.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Loan;
import com.example.androidstudio10.domain.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class OverdueLoanAdapter extends RecyclerView.Adapter<OverdueLoanAdapter.OverdueViewHolder> {

    private final List<Loan> items = new ArrayList<>();

    public void submitList(List<Loan> loans) {
        items.clear();
        if (loans != null) {
            items.addAll(loans);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OverdueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_overdue_loan, parent, false);
        return new OverdueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OverdueViewHolder holder, int position) {
        Loan loan = items.get(position);
        holder.tvReader.setText(loan.getMaTheDocGia() + " – " + loan.getHoTenDocGia());
        holder.tvFee.setText(FormatUtils.formatCurrencyVnd(loan.getPhiTamTinh()));
        holder.tvBook.setText("Sách: " + loan.getTenSach());
        holder.tvDetail.setText("Hạn trả: " + FormatUtils.formatIsoDateToVn(loan.getHanTra())
                + " • Trễ " + loan.getSoNgayTreTamTinh() + " ngày");
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class OverdueViewHolder extends RecyclerView.ViewHolder {
        final TextView tvReader;
        final TextView tvFee;
        final TextView tvBook;
        final TextView tvDetail;

        OverdueViewHolder(@NonNull View itemView) {
            super(itemView);
            tvReader = itemView.findViewById(R.id.tv_overdue_reader);
            tvFee = itemView.findViewById(R.id.tv_overdue_fee);
            tvBook = itemView.findViewById(R.id.tv_overdue_book);
            tvDetail = itemView.findViewById(R.id.tv_overdue_detail);
        }
    }
}
