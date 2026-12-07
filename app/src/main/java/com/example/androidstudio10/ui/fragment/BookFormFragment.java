package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Book;
import com.example.androidstudio10.domain.service.BookService;
import com.example.androidstudio10.domain.service.BusinessException;
import com.example.androidstudio10.domain.service.ValidationException;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Map;

/**
 * MH-03: Màn hình Thêm / Sửa đầu sách (FR-01, FR-03, BR-01, BR-07, SF-01).
 */
public class BookFormFragment extends Fragment {

    private static final String ARG_BOOK_ID = "arg_book_id";

    public static BookFormFragment newInstance(@Nullable Long bookId) {
        BookFormFragment fragment = new BookFormFragment();
        if (bookId != null) {
            Bundle args = new Bundle();
            args.putLong(ARG_BOOK_ID, bookId);
            fragment.setArguments(args);
        }
        return fragment;
    }

    private BookService bookService;
    private Long editingBookId;

    private TextInputLayout tilIsbn;
    private TextInputLayout tilTitle;
    private TextInputLayout tilAuthor;
    private TextInputLayout tilYear;
    private TextInputLayout tilCopies;

    private TextInputEditText etIsbn;
    private TextInputEditText etTitle;
    private TextInputEditText etAuthor;
    private TextInputEditText etYear;
    private TextInputEditText etCopies;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_book_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bookService = LibraryAppContainer.getInstance(requireContext()).getBookService();

        TextView tvFormTitle = view.findViewById(R.id.tv_book_form_title);
        tilIsbn = view.findViewById(R.id.til_isbn);
        tilTitle = view.findViewById(R.id.til_book_title);
        tilAuthor = view.findViewById(R.id.til_book_author);
        tilYear = view.findViewById(R.id.til_book_year);
        tilCopies = view.findViewById(R.id.til_book_copies);

        etIsbn = view.findViewById(R.id.et_isbn);
        etTitle = view.findViewById(R.id.et_book_title);
        etAuthor = view.findViewById(R.id.et_book_author);
        etYear = view.findViewById(R.id.et_book_year);
        etCopies = view.findViewById(R.id.et_book_copies);

        Bundle args = getArguments();
        if (args != null && args.containsKey(ARG_BOOK_ID)) {
            editingBookId = args.getLong(ARG_BOOK_ID);
            tvFormTitle.setText(R.string.book_form_edit_title);
            Book book = bookService.getBookById(editingBookId);
            if (book != null) {
                etIsbn.setText(book.getIsbn());
                etTitle.setText(book.getTen());
                etAuthor.setText(book.getTacGia());
                if (book.getNamXb() != null) {
                    etYear.setText(String.valueOf(book.getNamXb()));
                }
                etCopies.setText(String.valueOf(book.getSoBan()));
            }
        } else {
            tvFormTitle.setText(R.string.book_form_add_title);
        }

        view.findViewById(R.id.btn_save_book).setOnClickListener(v -> saveBook());
        view.findViewById(R.id.btn_cancel_book).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateBackToBookList(null);
            }
        });
    }

    private void clearErrors() {
        tilIsbn.setError(null);
        tilTitle.setError(null);
        tilAuthor.setError(null);
        tilYear.setError(null);
        tilCopies.setError(null);
    }

    private void saveBook() {
        clearErrors();
        String isbn = etIsbn.getText() == null ? "" : etIsbn.getText().toString();
        String title = etTitle.getText() == null ? "" : etTitle.getText().toString();
        String author = etAuthor.getText() == null ? "" : etAuthor.getText().toString();
        String year = etYear.getText() == null ? "" : etYear.getText().toString();
        String copies = etCopies.getText() == null ? "" : etCopies.getText().toString();

        try {
            if (editingBookId == null) {
                Book created = bookService.addBook(isbn, title, author, year, copies);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateBackToBookList(
                            "Đã thêm đầu sách \"" + created.getTen() + "\"");
                }
            } else {
                Book updated = bookService.updateBook(editingBookId, isbn, title, author, year, copies);
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateBackToBookList(
                            "Đã cập nhật đầu sách \"" + updated.getTen() + "\"");
                }
            }
        } catch (ValidationException ex) {
            // SF-01: Hiển thị lỗi cạnh ô bị sai, giữ nguyên dữ liệu đã nhập
            Map<String, String> errors = ex.getFieldErrors();
            if (errors.containsKey(BookService.FIELD_ISBN)) {
                tilIsbn.setError(errors.get(BookService.FIELD_ISBN));
            }
            if (errors.containsKey(BookService.FIELD_TEN)) {
                tilTitle.setError(errors.get(BookService.FIELD_TEN));
            }
            if (errors.containsKey(BookService.FIELD_TAC_GIA)) {
                tilAuthor.setError(errors.get(BookService.FIELD_TAC_GIA));
            }
            if (errors.containsKey(BookService.FIELD_NAM_XB)) {
                tilYear.setError(errors.get(BookService.FIELD_NAM_XB));
            }
            if (errors.containsKey(BookService.FIELD_SO_BAN)) {
                tilCopies.setError(errors.get(BookService.FIELD_SO_BAN));
            }
        } catch (BusinessException ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner(ex.getMessage(), true);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("SaveBook", ex);
            }
        }
    }
}
