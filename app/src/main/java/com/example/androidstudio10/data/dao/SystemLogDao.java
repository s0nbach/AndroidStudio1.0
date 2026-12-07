package com.example.androidstudio10.data.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.androidstudio10.data.db.LibraryDbContract.NhatKyHeThongTable;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;
import com.example.androidstudio10.data.model.AuditLogEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO ghi và truy vấn nhật ký nghiệp vụ, đăng nhập, lỗi hệ thống và kiểm tra sức khoẻ CSDL (SF-03..SF-06).
 */
public class SystemLogDao {

    private final LibrarySqliteHelper dbHelper;

    public SystemLogDao(LibrarySqliteHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public void insertLog(AuditLogEntry entry) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(NhatKyHeThongTable.COL_THOI_DIEM, entry.getThoiDiem());
        values.put(NhatKyHeThongTable.COL_LOAI, entry.getLoai());
        if (entry.getMaSuCo() != null) {
            values.put(NhatKyHeThongTable.COL_MA_SU_CO, entry.getMaSuCo());
        } else {
            values.putNull(NhatKyHeThongTable.COL_MA_SU_CO);
        }
        if (entry.getThuThu() != null) {
            values.put(NhatKyHeThongTable.COL_THU_THU, entry.getThuThu());
        } else {
            values.putNull(NhatKyHeThongTable.COL_THU_THU);
        }
        if (entry.getDoiTuong() != null) {
            values.put(NhatKyHeThongTable.COL_DOI_TUONG, entry.getDoiTuong());
        } else {
            values.putNull(NhatKyHeThongTable.COL_DOI_TUONG);
        }
        values.put(NhatKyHeThongTable.COL_CHI_TIET, entry.getChiTiet());
        db.insert(NhatKyHeThongTable.TABLE_NAME, null, values);
    }

    /**
     * Xoá nhật ký lỗi cũ hơn 90 ngày theo SF-03.
     */
    public int purgeOldErrorLogs(String cutoffIsoTimestamp) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                NhatKyHeThongTable.TABLE_NAME,
                NhatKyHeThongTable.COL_LOAI + " = ? AND " + NhatKyHeThongTable.COL_THOI_DIEM + " < ?",
                new String[]{AuditLogEntry.TYPE_ERROR, cutoffIsoTimestamp}
        );
    }

    public List<AuditLogEntry> findRecentLogs(int limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + NhatKyHeThongTable.COL_ID + ", "
                + NhatKyHeThongTable.COL_THOI_DIEM + ", "
                + NhatKyHeThongTable.COL_LOAI + ", "
                + NhatKyHeThongTable.COL_MA_SU_CO + ", "
                + NhatKyHeThongTable.COL_THU_THU + ", "
                + NhatKyHeThongTable.COL_DOI_TUONG + ", "
                + NhatKyHeThongTable.COL_CHI_TIET
                + " FROM " + NhatKyHeThongTable.TABLE_NAME
                + " ORDER BY " + NhatKyHeThongTable.COL_ID + " DESC LIMIT ?";
        List<AuditLogEntry> logs = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                AuditLogEntry e = new AuditLogEntry();
                e.setId(c.getLong(0));
                e.setThoiDiem(c.getString(1));
                e.setLoai(c.getString(2));
                e.setMaSuCo(c.isNull(3) ? null : c.getString(3));
                e.setThuThu(c.isNull(4) ? null : c.getString(4));
                e.setDoiTuong(c.isNull(5) ? null : c.getString(5));
                e.setChiTiet(c.getString(6));
                logs.add(e);
            }
        }
        return logs;
    }

    /**
     * SF-06: Kiểm tra tình trạng hoạt động của CSDL.
     */
    public boolean checkDatabaseHealth() {
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            try (Cursor c = db.rawQuery("SELECT 1", null)) {
                return c.moveToFirst() && c.getInt(0) == 1;
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
