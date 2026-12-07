package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Loan;
import com.example.androidstudio10.domain.service.BusinessException;
import com.example.androidstudio10.domain.service.LoanService;
import com.example.androidstudio10.domain.util.FormatUtils;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.example.androidstudio10.ui.adapter.OpenLoanAdapter;

import java.util.List;

/**
 * MH-06: Màn hình Phiếu đang mở và Ghi nhận trả sách (FR-06, BR-05, NFR-04).
 */
public class OpenLoansFragment extends Fragment {

    private LoanService loanService;
    private OpenLoanAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rvOpenLoans;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_open_loans, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        loanService = LibraryAppContainer.getInstance(requireContext()).getLoanService();

        tvEmpty = view.findViewById(R.id.tv_open_loans_empty);
        rvOpenLoans = view.findViewById(R.id.rv_open_loans);

        adapter = new OpenLoanAdapter(this::confirmReturnLoan);
        rvOpenLoans.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvOpenLoans.setAdapter(adapter);

        loadOpenLoans();
    }

    private void loadOpenLoans() {
        try {
            List<Loan> list = loanService.getOpenLoans();
            if (list.isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE);
                rvOpenLoans.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                rvOpenLoans.setVisibility(View.VISIBLE);
                adapter.submitList(list);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("LoadOpenLoans", ex);
            }
        }
    }

    private void confirmReturnLoan(Loan loan) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Xác nhận trả sách")
                .setMessage("Ghi nhận trả sách \"" + loan.getTenSach() + "\" của độc giả "
                        + loan.getMaTheDocGia() + " – " + loan.getHoTenDocGia() + "?")
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Ghi nhận trả", (d, w) -> performReturn(loan))
                .show();
    }

    private void performReturn(Loan loan) {
        try {
            LoanService.ReturnResult result = loanService.returnBook(loan.getId());
            String msg = "Đã trả sách phiếu #" + result.getLoan().getId()
                    + " • Trễ " + result.getLateDays() + " ngày"
                    + " • Phí trễ hạn: " + FormatUtils.formatCurrencyVnd(result.getLateFee());
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner(msg, false);
            }
            loadOpenLoans();
        } catch (BusinessException ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner(ex.getMessage(), true);
            }
            loadOpenLoans();
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("ReturnLoan", ex);
            }
        }
    }
}
