package com.example.androidstudio10.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.androidstudio10.R;
import com.example.androidstudio10.data.model.Book;

import java.util.ArrayList;
import java.util.List;

public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    public interface OnBookActionListener {
        void onEdit(Book book);
        void onDelete(Book book);
    }

    private final List<Book> items = new ArrayList<>();
    private final OnBookActionListener listener;

    public BookAdapter(OnBookActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Book> books) {
        items.clear();
        if (books != null) {
            items.addAll(books);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_book, parent, false);
        return new BookViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        Book book = items.get(position);
        holder.tvTitle.setText(book.getTen());
        String yearSuffix = book.getNamXb() != null ? " • " + book.getNamXb() : "";
        holder.tvAuthor.setText("Tác giả: " + book.getTacGia() + yearSuffix);
        holder.tvIsbn.setText("ISBN: " + book.getIsbn());
        holder.tvCopies.setText("Còn: " + book.getSoBanCon() + "/" + book.getSoBan());

        if (book.getSoBanCon() > 0) {
            holder.tvCopies.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.success_bg));
            holder.tvCopies.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.success_text));
        } else {
            holder.tvCopies.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.error_bg));
            holder.tvCopies.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.error_text));
        }

        holder.btnEdit.setOnClickListener(v -> listener.onEdit(book));
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(book));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class BookViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvAuthor;
        final TextView tvIsbn;
        final TextView tvCopies;
        final Button btnEdit;
        final Button btnDelete;

        BookViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_book_title);
            tvAuthor = itemView.findViewById(R.id.tv_book_author);
            tvIsbn = itemView.findViewById(R.id.tv_book_isbn);
            tvCopies = itemView.findViewById(R.id.tv_book_copies);
            btnEdit = itemView.findViewById(R.id.btn_edit_book);
            btnDelete = itemView.findViewById(R.id.btn_delete_book);
        }
    }
}
