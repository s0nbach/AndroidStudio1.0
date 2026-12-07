package com.example.androidstudio10.data.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.androidstudio10.data.db.LibraryDbContract.DocGiaTable;
import com.example.androidstudio10.data.db.LibraryDbContract.PhieuMuonTable;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;
import com.example.androidstudio10.data.model.Reader;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DAO thao tác bảng {@code doc_gia} (FR-04, BR-08, NFR-09).
 */
public class ReaderDao {

    private final LibrarySqliteHelper dbHelper;

    public ReaderDao(LibrarySqliteHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public boolean existsByEmailLower(String emailLower) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT 1 FROM " + DocGiaTable.TABLE_NAME
                + " WHERE LOWER(" + DocGiaTable.COL_EMAIL + ") = ? LIMIT 1";
        try (Cursor cursor = db.rawQuery(sql, new String[]{emailLower})) {
            return cursor.moveToFirst();
        }
    }

    /**
     * Tạo độc giả và sinh mã thẻ kế tiếp (DG0001, DG0002...) trong một giao dịch nguyên tử.
     */
    public Reader insertWithGeneratedCardCode(String hoTen, String emailLower, String sdt,
                                              boolean dongYDuLieu, String ngayTaoIso) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            int nextSeq = 1;
            String maxSql = "SELECT " + DocGiaTable.COL_MA_THE + " FROM " + DocGiaTable.TABLE_NAME
                    + " ORDER BY " + DocGiaTable.COL_ID + " DESC LIMIT 1";
            try (Cursor cursor = db.rawQuery(maxSql, null)) {
                if (cursor.moveToFirst()) {
                    String lastCode = cursor.getString(0);
                    if (lastCode != null && lastCode.startsWith("DG") && lastCode.length() > 2) {
                        try {
                            nextSeq = Integer.parseInt(lastCode.substring(2)) + 1;
                        } catch (NumberFormatException ignored) {
                            nextSeq = 1;
                        }
                    }
                }
            }

            String maThe = String.format(Locale.US, "DG%04d", nextSeq);
            ContentValues values = new ContentValues();
            values.put(DocGiaTable.COL_MA_THE, maThe);
            values.put(DocGiaTable.COL_HO_TEN, hoTen);
            values.put(DocGiaTable.COL_EMAIL, emailLower);
            if (sdt != null && !sdt.isEmpty()) {
                values.put(DocGiaTable.COL_SDT, sdt);
            } else {
                values.putNull(DocGiaTable.COL_SDT);
            }
            values.put(DocGiaTable.COL_DONG_Y_DU_LIEU, dongYDuLieu ? 1 : 0);
            values.put(DocGiaTable.COL_NGAY_TAO, ngayTaoIso);

            long id = db.insertOrThrow(DocGiaTable.TABLE_NAME, null, values);
            db.setTransactionSuccessful();

            return new Reader(id, maThe, hoTen, emailLower, sdt, dongYDuLieu, ngayTaoIso, 0);
        } finally {
            db.endTransaction();
        }
    }

    public List<Reader> findAllWithOpenLoanCount() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT d." + DocGiaTable.COL_ID + ", "
                + "d." + DocGiaTable.COL_MA_THE + ", "
                + "d." + DocGiaTable.COL_HO_TEN + ", "
                + "d." + DocGiaTable.COL_EMAIL + ", "
                + "d." + DocGiaTable.COL_SDT + ", "
                + "d." + DocGiaTable.COL_DONG_Y_DU_LIEU + ", "
                + "d." + DocGiaTable.COL_NGAY_TAO + ", "
                + "COUNT(CASE WHEN p." + PhieuMuonTable.COL_NGAY_TRA + " IS NULL AND p." + PhieuMuonTable.COL_ID + " IS NOT NULL THEN 1 END) AS so_phieu_mo "
                + "FROM " + DocGiaTable.TABLE_NAME + " d "
                + "LEFT JOIN " + PhieuMuonTable.TABLE_NAME + " p ON p." + PhieuMuonTable.COL_DOC_GIA_ID + " = d." + DocGiaTable.COL_ID + " "
                + "GROUP BY d." + DocGiaTable.COL_ID + " "
                + "ORDER BY d." + DocGiaTable.COL_MA_THE + " ASC";

        List<Reader> list = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                list.add(mapReader(cursor));
            }
        }
        return list;
    }

    public Reader findByCardCode(String maThe) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT d." + DocGiaTable.COL_ID + ", "
                + "d." + DocGiaTable.COL_MA_THE + ", "
                + "d." + DocGiaTable.COL_HO_TEN + ", "
                + "d." + DocGiaTable.COL_EMAIL + ", "
                + "d." + DocGiaTable.COL_SDT + ", "
                + "d." + DocGiaTable.COL_DONG_Y_DU_LIEU + ", "
                + "d." + DocGiaTable.COL_NGAY_TAO + ", "
                + "COUNT(CASE WHEN p." + PhieuMuonTable.COL_NGAY_TRA + " IS NULL AND p." + PhieuMuonTable.COL_ID + " IS NOT NULL THEN 1 END) AS so_phieu_mo "
                + "FROM " + DocGiaTable.TABLE_NAME + " d "
                + "LEFT JOIN " + PhieuMuonTable.TABLE_NAME + " p ON p." + PhieuMuonTable.COL_DOC_GIA_ID + " = d." + DocGiaTable.COL_ID + " "
                + "WHERE UPPER(d." + DocGiaTable.COL_MA_THE + ") = UPPER(?) "
                + "GROUP BY d." + DocGiaTable.COL_ID;
        try (Cursor cursor = db.rawQuery(sql, new String[]{maThe})) {
            if (cursor.moveToFirst()) {
                return mapReader(cursor);
            }
        }
        return null;
    }

    private Reader mapReader(Cursor cursor) {
        return new Reader(
                cursor.getLong(0),
                cursor.getString(1),
                cursor.getString(2),
                cursor.getString(3),
                cursor.isNull(4) ? "" : cursor.getString(4),
                cursor.getInt(5) == 1,
                cursor.getString(6),
                cursor.getInt(7)
        );
    }
}
