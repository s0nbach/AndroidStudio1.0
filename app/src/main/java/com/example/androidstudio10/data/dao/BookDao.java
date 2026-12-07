package com.example.androidstudio10.data.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.androidstudio10.data.db.LibraryDbContract.PhieuMuonTable;
import com.example.androidstudio10.data.db.LibraryDbContract.SachTable;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;
import com.example.androidstudio10.data.model.Book;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO thao tác bảng {@code sach}. Mọi truy vấn đều tham số hoá (NFR-09) và tính động {@code so_ban_con} (DB-01).
 */
public class BookDao {

    private final LibrarySqliteHelper dbHelper;

    public BookDao(LibrarySqliteHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    private static final String SELECT_WITH_AVAILABLE =
            "SELECT s." + SachTable.COL_ID + ", "
                    + "s." + SachTable.COL_ISBN + ", "
                    + "s." + SachTable.COL_TEN + ", "
                    + "s." + SachTable.COL_TAC_GIA + ", "
                    + "s." + SachTable.COL_NAM_XB + ", "
                    + "s." + SachTable.COL_SO_BAN + ", "
                    + "(s." + SachTable.COL_SO_BAN + " - COUNT(CASE WHEN p." + PhieuMuonTable.COL_NGAY_TRA + " IS NULL AND p." + PhieuMuonTable.COL_ID + " IS NOT NULL THEN 1 END)) AS so_ban_con "
                    + "FROM " + SachTable.TABLE_NAME + " s "
                    + "LEFT JOIN " + PhieuMuonTable.TABLE_NAME + " p ON p." + PhieuMuonTable.COL_SACH_ID + " = s." + SachTable.COL_ID + " ";

    private static final String GROUP_BY_BOOK =
            "GROUP BY s." + SachTable.COL_ID + ", s." + SachTable.COL_ISBN + ", s." + SachTable.COL_TEN
                    + ", s." + SachTable.COL_TAC_GIA + ", s." + SachTable.COL_NAM_XB + ", s." + SachTable.COL_SO_BAN;

    public List<Book> findAllWithAvailable() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = SELECT_WITH_AVAILABLE + GROUP_BY_BOOK;
        List<Book> result = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.add(mapBook(cursor));
            }
        }
        return result;
    }

    public Book findById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = SELECT_WITH_AVAILABLE + "WHERE s." + SachTable.COL_ID + " = ? " + GROUP_BY_BOOK;
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(id)})) {
            if (cursor.moveToFirst()) {
                return mapBook(cursor);
            }
        }
        return null;
    }

    public Book findByIsbn(String normalizedIsbn) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = SELECT_WITH_AVAILABLE + "WHERE s." + SachTable.COL_ISBN + " = ? " + GROUP_BY_BOOK;
        try (Cursor cursor = db.rawQuery(sql, new String[]{normalizedIsbn})) {
            if (cursor.moveToFirst()) {
                return mapBook(cursor);
            }
        }
        return null;
    }

    public long insert(Book book) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(SachTable.COL_ISBN, book.getIsbn());
        values.put(SachTable.COL_TEN, book.getTen());
        values.put(SachTable.COL_TAC_GIA, book.getTacGia());
        if (book.getNamXb() != null) {
            values.put(SachTable.COL_NAM_XB, book.getNamXb());
        } else {
            values.putNull(SachTable.COL_NAM_XB);
        }
        values.put(SachTable.COL_SO_BAN, book.getSoBan());
        return db.insertOrThrow(SachTable.TABLE_NAME, null, values);
    }

    public int update(Book book) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(SachTable.COL_ISBN, book.getIsbn());
        values.put(SachTable.COL_TEN, book.getTen());
        values.put(SachTable.COL_TAC_GIA, book.getTacGia());
        if (book.getNamXb() != null) {
            values.put(SachTable.COL_NAM_XB, book.getNamXb());
        } else {
            values.putNull(SachTable.COL_NAM_XB);
        }
        values.put(SachTable.COL_SO_BAN, book.getSoBan());
        return db.update(SachTable.TABLE_NAME, values, SachTable.COL_ID + " = ?",
                new String[]{String.valueOf(book.getId())});
    }

    public int countTotalLoansForBook(long bookId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + PhieuMuonTable.TABLE_NAME
                + " WHERE " + PhieuMuonTable.COL_SACH_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public int countOpenLoansForBook(long bookId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + PhieuMuonTable.TABLE_NAME
                + " WHERE " + PhieuMuonTable.COL_SACH_ID + " = ? AND " + PhieuMuonTable.COL_NGAY_TRA + " IS NULL";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(bookId)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public boolean deleteIfNoLoans(long bookId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            int totalLoans = 0;
            String countSql = "SELECT COUNT(*) FROM " + PhieuMuonTable.TABLE_NAME
                    + " WHERE " + PhieuMuonTable.COL_SACH_ID + " = ?";
            try (Cursor cursor = db.rawQuery(countSql, new String[]{String.valueOf(bookId)})) {
                if (cursor.moveToFirst()) {
                    totalLoans = cursor.getInt(0);
                }
            }
            if (totalLoans > 0) {
                return false;
            }
            int rows = db.delete(SachTable.TABLE_NAME, SachTable.COL_ID + " = ?",
                    new String[]{String.valueOf(bookId)});
            if (rows > 0) {
                db.setTransactionSuccessful();
                return true;
            }
            return false;
        } finally {
            db.endTransaction();
        }
    }

    private Book mapBook(Cursor cursor) {
        Book book = new Book();
        book.setId(cursor.getLong(0));
        book.setIsbn(cursor.getString(1));
        book.setTen(cursor.getString(2));
        book.setTacGia(cursor.getString(3));
        if (!cursor.isNull(4)) {
            book.setNamXb(cursor.getInt(4));
        }
        book.setSoBan(cursor.getInt(5));
        book.setSoBanCon(Math.max(0, cursor.getInt(6)));
        return book;
    }
}
