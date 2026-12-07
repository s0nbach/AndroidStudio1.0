package com.example.androidstudio10.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.MainActivity;
import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Book;
import com.example.androidstudio10.domain.service.BookService;
import com.example.androidstudio10.domain.service.BusinessException;
import com.example.androidstudio10.domain.service.PagedResult;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.example.androidstudio10.ui.adapter.BookAdapter;
import com.google.android.material.textfield.TextInputEditText;

/**
 * MH-02: Danh sách đầu sách, tìm kiếm tiếng Việt và phân trang 20 đầu sách/trang (FR-02, FR-03).
 */
public class BookListFragment extends Fragment {

    private BookService bookService;
    private BookAdapter adapter;
    private TextInputEditText etSearch;
    private TextView tvSummary;
    private TextView tvEmpty;
    private RecyclerView rvBooks;
    private View layoutPagination;
    private TextView tvPageInfo;
    private Button btnPrevPage;
    private Button btnNextPage;

    private String currentKeyword = "";
    private int currentPage = 1;
    private int totalPages = 1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_book_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bookService = LibraryAppContainer.getInstance(requireContext()).getBookService();

        etSearch = view.findViewById(R.id.et_book_search);
        tvSummary = view.findViewById(R.id.tv_books_summary);
        tvEmpty = view.findViewById(R.id.tv_books_empty);
        rvBooks = view.findViewById(R.id.rv_books);
        layoutPagination = view.findViewById(R.id.layout_pagination);
        tvPageInfo = view.findViewById(R.id.tv_page_info);
        btnPrevPage = view.findViewById(R.id.btn_prev_page);
        btnNextPage = view.findViewById(R.id.btn_next_page);

        adapter = new BookAdapter(new BookAdapter.OnBookActionListener() {
            @Override
            public void onEdit(Book book) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateToBookForm(book.getId());
                }
            }

            @Override
            public void onDelete(Book book) {
                confirmDelete(book);
            }
        });

        rvBooks.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvBooks.setAdapter(adapter);

        view.findViewById(R.id.btn_book_search).setOnClickListener(v -> {
            currentKeyword = etSearch.getText() == null ? "" : etSearch.getText().toString();
            currentPage = 1;
            loadBooks();
        });

        view.findViewById(R.id.btn_add_book).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToBookForm(null);
            }
        });

        btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                loadBooks();
            }
        });

        btnNextPage.setOnClickListener(v -> {
            if (currentPage < totalPages) {
                currentPage++;
                loadBooks();
            }
        });

        loadBooks();
    }

    private void loadBooks() {
        try {
            PagedResult<Book> result = bookService.searchBooks(currentKeyword, currentPage);
            currentPage = result.getPage();
            totalPages = result.getTotalPages();

            tvSummary.setText("Tổng số: " + result.getTotalItems() + " đầu sách (sắp xếp A→Z tiếng Việt)");

            if (result.getItems().isEmpty()) {
                tvEmpty.setVisibility(View.VISIBLE);
                rvBooks.setVisibility(View.GONE);
                layoutPagination.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                rvBooks.setVisibility(View.VISIBLE);
                layoutPagination.setVisibility(View.VISIBLE);
                adapter.submitList(result.getItems());

                tvPageInfo.setText("Trang " + currentPage + " / " + totalPages);
                btnPrevPage.setEnabled(currentPage > 1);
                btnNextPage.setEnabled(currentPage < totalPages);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("LoadBooks", ex);
            }
        }
    }

    private void confirmDelete(Book book) {
        // FR-03.3 & NFR-07: Yêu cầu xác nhận trước khi xoá
        new AlertDialog.Builder(requireContext())
                .setTitle("Xác nhận xoá đầu sách")
                .setMessage("Bạn có chắc muốn xoá sách \"" + book.getTen() + "\" (ISBN: " + book.getIsbn() + ")?")
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xoá", (d, w) -> performDelete(book))
                .show();
    }

    private void performDelete(Book book) {
        try {
            bookService.deleteBook(book.getId());
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner("Đã xoá đầu sách \"" + book.getTen() + "\"", false);
            }
            loadBooks();
        } catch (BusinessException ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showBanner(ex.getMessage(), true);
            }
        } catch (Exception ex) {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).handleUnexpectedError("DeleteBook", ex);
            }
        }
    }
}
