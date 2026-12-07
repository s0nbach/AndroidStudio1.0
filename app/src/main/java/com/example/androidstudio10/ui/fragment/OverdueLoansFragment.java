package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Loan;
import com.example.androidstudio10.domain.service.LoanService;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.example.androidstudio10.ui.adapter.OverdueLoanAdapter;

import java.util.List;

/**
 * MH-07: Màn hình Danh sách phiếu quá hạn xếp theo số ngày trễ giảm dần (FR-07, BR-03, BR-05).
 */
public class OverdueLoansFragment extends Fragment {

    private LoanService loanService;
    private OverdueLoanAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rvOverdue;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_overdue_loans, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loanService = LibraryAppContainer.getInstance(requireContext()).getLoanService();

        tvEmpty = view.findViewById(R.id.tv_overdue_empty);
        rvOverdue = view.findViewById(R.id.rv_overdue_loans);

        adapter = new OverdueLoanAdapter();
        rvOverdue.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOverdue.setAdapter(adapter);

        loadOverdueLoans();
    }

    private void loadOverdueLoans() {
        try {
            List<Loan> list = loanService.getOverdueLoans();
            if (list.isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE);
                rvOverdue.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                rvOverdue.setVisibility(View.VISIBLE);
                adapter.submitList(list);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("LoadOverdueLoans", ex);
            }
        }
    }
}
