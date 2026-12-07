package com.example.androidstudio10.data.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.androidstudio10.data.db.LibraryDbContract.ThuThuTable;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;
import com.example.androidstudio10.data.model.Librarian;

/**
 * DAO thao tác bảng {@code thu_thu} (FR-08, NFR-08, NFR-12).
 */
public class LibrarianDao {

    private final LibrarySqliteHelper dbHelper;

    public LibrarianDao(LibrarySqliteHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public int countLibrarians() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + ThuThuTable.TABLE_NAME, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public Librarian findByUsername(String username) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + ThuThuTable.COL_ID + ", "
                + ThuThuTable.COL_TEN_DANG_NHAP + ", "
                + ThuThuTable.COL_MAT_KHAU_HASH + ", "
                + ThuThuTable.COL_SO_LAN_SAI + ", "
                + ThuThuTable.COL_KHOA_DEN_EPOCH_MS + ", "
                + ThuThuTable.COL_NGAY_TAO
                + " FROM " + ThuThuTable.TABLE_NAME
                + " WHERE " + ThuThuTable.COL_TEN_DANG_NHAP + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{username})) {
            if (cursor.moveToFirst()) {
                Librarian l = new Librarian();
                l.setId(cursor.getLong(0));
                l.setTenDangNhap(cursor.getString(1));
                l.setMatKhauHash(cursor.getString(2));
                l.setSoLanSai(cursor.getInt(3));
                l.setKhoaDenEpochMs(cursor.getLong(4));
                l.setNgayTao(cursor.getString(5));
                return l;
            }
        }
        return null;
    }

    public long createLibrarian(String username, String passwordHash, String createdIsoDate) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ThuThuTable.COL_TEN_DANG_NHAP, username);
        values.put(ThuThuTable.COL_MAT_KHAU_HASH, passwordHash);
        values.put(ThuThuTable.COL_SO_LAN_SAI, 0);
        values.put(ThuThuTable.COL_KHOA_DEN_EPOCH_MS, 0L);
        values.put(ThuThuTable.COL_NGAY_TAO, createdIsoDate);
        return db.insertOrThrow(ThuThuTable.TABLE_NAME, null, values);
    }

    public void updateFailureState(long id, int failedAttempts, long lockedUntilEpochMs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ThuThuTable.COL_SO_LAN_SAI, failedAttempts);
        values.put(ThuThuTable.COL_KHOA_DEN_EPOCH_MS, lockedUntilEpochMs);
        db.update(ThuThuTable.TABLE_NAME, values, ThuThuTable.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public void resetFailureState(long id) {
        updateFailureState(id, 0, 0L);
    }
}
