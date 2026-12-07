package com.example.androidstudio10.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Loan;
import com.example.androidstudio10.domain.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class OpenLoanAdapter extends RecyclerView.Adapter<OpenLoanAdapter.LoanViewHolder> {

    public interface OnReturnClickListener {
        void onReturn(Loan loan);
    }

    private final List<Loan> items = new ArrayList<>();
    private final OnReturnClickListener listener;

    public OpenLoanAdapter(OnReturnClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Loan> loans) {
        items.clear();
        if (loans != null) {
            items.addAll(loans);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LoanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_open_loan, parent, false);
        return new LoanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LoanViewHolder holder, int position) {
        Loan loan = items.get(position);
        holder.tvBook.setText("#" + loan.getId() + " • " + loan.getTenSach());
        holder.tvReader.setText("Độc giả: " + loan.getMaTheDocGia() + " – " + loan.getHoTenDocGia());
        holder.tvDates.setText("Mượn: " + FormatUtils.formatIsoDateToVn(loan.getNgayMuon())
                + " | Hạn trả: " + FormatUtils.formatIsoDateToVn(loan.getHanTra()));
        holder.btnReturn.setOnClickListener(v -> listener.onReturn(loan));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class LoanViewHolder extends RecyclerView.ViewHolder {
        final TextView tvBook;
        final TextView tvReader;
        final TextView tvDates;
        final Button btnReturn;

        LoanViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBook = itemView.findViewById(R.id.tv_loan_book);
            tvReader = itemView.findViewById(R.id.tv_loan_reader);
            tvDates = itemView.findViewById(R.id.tv_loan_dates);
            btnReturn = itemView.findViewById(R.id.btn_return_loan);
        }
    }
}
