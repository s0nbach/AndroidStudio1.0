package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Book;
import com.example.androidstudio10.data.model.Loan;
import com.example.androidstudio10.data.model.Reader;
import com.example.androidstudio10.domain.service.BookService;
import com.example.androidstudio10.domain.service.BusinessException;
import com.example.androidstudio10.domain.service.LoanService;
import com.example.androidstudio10.domain.service.ReaderService;
import com.example.androidstudio10.domain.util.ClockProvider;
import com.example.androidstudio10.domain.util.FormatUtils;
import com.example.androidstudio10.ui.LibraryAppContainer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * MH-05: Màn hình Lập phiếu mượn (FR-05, BR-02..04, BR-07, RPN=125 xác nhận trước khi lưu).
 */
public class BorrowBookFragment extends Fragment {

    private ReaderService readerService;
    private BookService bookService;
    private LoanService loanService;
    private ClockProvider clock;

    private Spinner spinnerReader;
    private Spinner spinnerBook;
    private TextView tvError;
    private TextView tvNoBooks;
    private TextView tvConfirmReader;
    private TextView tvConfirmBook;
    private TextView tvConfirmDates;
    private Button btnSaveBorrow;

    private List<Reader> readers = new ArrayList<>();
    private List<Book> availableBooks = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_borrow_book, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LibraryAppContainer containerApp = LibraryAppContainer.getInstance(requireContext());
        readerService = containerApp.getReaderService();
        bookService = containerApp.getBookService();
        loanService = containerApp.getLoanService();
        clock = containerApp.getClock();

        spinnerReader = view.findViewById(R.id.spinner_borrow_reader);
        spinnerBook = view.findViewById(R.id.spinner_borrow_book);
        tvError = view.findViewById(R.id.tv_borrow_error);
        tvNoBooks = view.findViewById(R.id.tv_borrow_no_books);
        tvConfirmReader = view.findViewById(R.id.tv_confirm_reader);
        tvConfirmBook = view.findViewById(R.id.tv_confirm_book);
        tvConfirmDates = view.findViewById(R.id.tv_confirm_dates);
        btnSaveBorrow = view.findViewById(R.id.btn_save_borrow);

        AdapterView.OnItemSelectedListener selectionListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                updateConfirmationCard();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                updateConfirmationCard();
            }
        };
        spinnerReader.setOnItemSelectedListener(selectionListener);
        spinnerBook.setOnItemSelectedListener(selectionListener);

        btnSaveBorrow.setOnClickListener(v -> submitBorrow());
        loadFormData();
    }

    private void loadFormData() {
        try {
            readers = readerService.getAllReaders();
            availableBooks = bookService.getAvailableBooksForBorrow();

            List<String> readerLabels = new ArrayList<>();
            for (Reader r : readers) {
                readerLabels.add(r.getMaThe() + " – " + r.getHoTen() + " (" + r.getSoPhieuMo() + "/3 phiếu mở)");
            }
            ArrayAdapter<String> readerAdapter = new ArrayAdapter<>(
                    requireContext(), android.R.layout.simple_spinner_item, readerLabels);
            readerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerReader.setAdapter(readerAdapter);

            List<String> bookLabels = new ArrayList<>();
            for (Book b : availableBooks) {
                bookLabels.add(b.getTen() + " – " + b.getTacGia() + " (Còn " + b.getSoBanCon() + "/" + b.getSoBan() + ")");
            }
            ArrayAdapter<String> bookAdapter = new ArrayAdapter<>(
                    requireContext(), android.R.layout.simple_spinner_item, bookLabels);
            bookAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinnerBook.setAdapter(bookAdapter);

            boolean hasReaders = !readers.isEmpty();
            boolean hasBooks = !availableBooks.isEmpty();
            tvNoBooks.setVisibility(hasBooks ? View.GONE : View.VISIBLE);
            btnSaveBorrow.setEnabled(hasReaders && hasBooks);

            updateConfirmationCard();
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("LoadBorrowForm", ex);
            }
        }
    }

    private void updateConfirmationCard() {
        int rPos = spinnerReader.getSelectedItemPosition();
        if (rPos >= 0 && rPos < readers.size()) {
            Reader r = readers.get(rPos);
            tvConfirmReader.setText("Độc giả: " + r.getMaThe() + " – " + r.getHoTen());
        } else {
            tvConfirmReader.setText("Độc giả: (chưa có độc giả)");
        }

        int bPos = spinnerBook.getSelectedItemPosition();
        if (bPos >= 0 && bPos < availableBooks.size()) {
            Book b = availableBooks.get(bPos);
            tvConfirmBook.setText("Sách: " + b.getTen() + " (ISBN: " + b.getIsbn() + ")");
        } else {
            tvConfirmBook.setText("Sách: (không có sách còn bản)");
        }

        LocalDate today = clock.today();
        LocalDate dueDate = loanService.getExpectedDueDate();
        tvConfirmDates.setText("Ngày mượn: " + FormatUtils.formatDateVn(today)
                + "  •  Hạn trả dự kiến: " + FormatUtils.formatDateVn(dueDate));
    }

    private void submitBorrow() {
        tvError.setVisibility(View.GONE);
        int rPos = spinnerReader.getSelectedItemPosition();
        int bPos = spinnerBook.getSelectedItemPosition();
        if (rPos < 0 || rPos >= readers.size() || bPos < 0 || bPos >= availableBooks.size()) {
            tvError.setText("Vui lòng chọn độc giả và đầu sách còn bản.");
            tvError.setVisibility(View.VISIBLE);
            return;
        }

        Reader reader = readers.get(rPos);
        Book book = availableBooks.get(bPos);

        try {
            Loan created = loanService.borrowBook(reader.getId(), book.getId());
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner(
                        "Tạo phiếu #" + created.getId() + " thành công: " + created.getMaTheDocGia()
                                + " mượn \"" + created.getTenSach() + "\" (Hạn trả: "
                                + FormatUtils.formatIsoDateToVn(created.getHanTra()) + ")",
                        false
                );
            }
            loadFormData();
        } catch (BusinessException ex) {
            tvError.setText(ex.getMessage());
            tvError.setVisibility(View.VISIBLE);
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("BorrowBook", ex);
            }
        }
    }
}
