package com.example.androidstudio10.data.dao;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.androidstudio10.data.db.LibraryDbContract.DocGiaTable;
import com.example.androidstudio10.data.db.LibraryDbContract.PhieuMuonTable;
import com.example.androidstudio10.data.db.LibraryDbContract.SachTable;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;
import com.example.androidstudio10.data.model.Loan;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO thao tác bảng {@code phieu_muon} với giao dịch nguyên tử chống tranh chấp đồng thời (NFR-03, NFR-04, DB-03).
 */
public class LoanDao {

    public interface FeeCalculator {
        long calculateFee(String hanTraIso, String ngayTraIso);
    }

    public static class LoanAtomicException extends RuntimeException {
        private final String code;

        public LoanAtomicException(String code, String message) {
            super(message);
            this.code = code;
        }

        public String getCode() {
            return code;
        }
    }

    private final LibrarySqliteHelper dbHelper;

    public LoanDao(LibrarySqliteHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Kiểm tra điều kiện mượn và tạo phiếu trong một giao dịch độc quyền (RPN=108).
     */
    public Loan createLoanAtomic(long readerId, long bookId, String todayIso, String dueDateIso, int maxOpenLoans) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            // 1. Kiểm tra độc giả tồn tại
            String maThe = null;
            String hoTen = null;
            try (Cursor c = db.rawQuery(
                    "SELECT " + DocGiaTable.COL_MA_THE + ", " + DocGiaTable.COL_HO_TEN
                            + " FROM " + DocGiaTable.TABLE_NAME + " WHERE " + DocGiaTable.COL_ID + " = ?",
                    new String[]{String.valueOf(readerId)})) {
                if (!c.moveToFirst()) {
                    throw new LoanAtomicException("READER_NOT_FOUND", "Không tìm thấy độc giả");
                }
                maThe = c.getString(0);
                hoTen = c.getString(1);
            }

            // 2. Kiểm tra đầu sách tồn tại và số bản còn >= 1 (BR-07, FR-05.2)
            String tenSach;
            String isbn;
            int soBan;
            try (Cursor c = db.rawQuery(
                    "SELECT " + SachTable.COL_TEN + ", " + SachTable.COL_ISBN + ", " + SachTable.COL_SO_BAN
                            + " FROM " + SachTable.TABLE_NAME + " WHERE " + SachTable.COL_ID + " = ?",
                    new String[]{String.valueOf(bookId)})) {
                if (!c.moveToFirst()) {
                    throw new LoanAtomicException("BOOK_NOT_FOUND", "Không tìm thấy đầu sách");
                }
                tenSach = c.getString(0);
                isbn = c.getString(1);
                soBan = c.getInt(2);
            }

            int openForBook = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT COUNT(*) FROM " + PhieuMuonTable.TABLE_NAME
                            + " WHERE " + PhieuMuonTable.COL_SACH_ID + " = ? AND " + PhieuMuonTable.COL_NGAY_TRA + " IS NULL",
                    new String[]{String.valueOf(bookId)})) {
                if (c.moveToFirst()) {
                    openForBook = c.getInt(0);
                }
            }
            if (soBan - openForBook <= 0) {
                throw new LoanAtomicException("BOOK_OUT_OF_STOCK", "Sách đã hết bản");
            }

            // 3. Kiểm tra độc giả có phiếu quá hạn chưa trả (BR-04, FR-05.4)
            int overdueCount = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT COUNT(*) FROM " + PhieuMuonTable.TABLE_NAME
                            + " WHERE " + PhieuMuonTable.COL_DOC_GIA_ID + " = ?"
                            + " AND " + PhieuMuonTable.COL_NGAY_TRA + " IS NULL"
                            + " AND " + PhieuMuonTable.COL_HAN_TRA + " < ?",
                    new String[]{String.valueOf(readerId), todayIso})) {
                if (c.moveToFirst()) {
                    overdueCount = c.getInt(0);
                }
            }
            if (overdueCount > 0) {
                throw new LoanAtomicException("READER_HAS_OVERDUE", "Độc giả có sách quá hạn chưa trả");
            }

            // 4. Kiểm tra giới hạn tối đa 3 phiếu mở (BR-02, FR-05.3)
            int openForReader = 0;
            try (Cursor c = db.rawQuery(
                    "SELECT COUNT(*) FROM " + PhieuMuonTable.TABLE_NAME
                            + " WHERE " + PhieuMuonTable.COL_DOC_GIA_ID + " = ? AND " + PhieuMuonTable.COL_NGAY_TRA + " IS NULL",
                    new String[]{String.valueOf(readerId)})) {
                if (c.moveToFirst()) {
                    openForReader = c.getInt(0);
                }
            }
            if (openForReader >= maxOpenLoans) {
                throw new LoanAtomicException("MAX_LOANS_REACHED", "Độc giả đã mượn tối đa 3 cuốn");
            }

            // 5. Tạo phiếu mượn
            ContentValues values = new ContentValues();
            values.put(PhieuMuonTable.COL_SACH_ID, bookId);
            values.put(PhieuMuonTable.COL_DOC_GIA_ID, readerId);
            values.put(PhieuMuonTable.COL_NGAY_MUON, todayIso);
            values.put(PhieuMuonTable.COL_HAN_TRA, dueDateIso);
            values.putNull(PhieuMuonTable.COL_NGAY_TRA);
            values.put(PhieuMuonTable.COL_TIEN_PHAT, 0L);

            long loanId = db.insertOrThrow(PhieuMuonTable.TABLE_NAME, null, values);
            db.setTransactionSuccessful();

            Loan loan = new Loan();
            loan.setId(loanId);
            loan.setSachId(bookId);
            loan.setDocGiaId(readerId);
            loan.setNgayMuon(todayIso);
            loan.setHanTra(dueDateIso);
            loan.setTienPhat(0L);
            loan.setMaTheDocGia(maThe);
            loan.setHoTenDocGia(hoTen);
            loan.setTenSach(tenSach);
            loan.setIsbnSach(isbn);
            return loan;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Ghi nhận trả sách và lưu tiền phạt trong 1 giao dịch (FR-06, NFR-04).
     */
    public Loan returnLoanAtomic(long loanId, String returnDateIso, FeeCalculator feeCalculator) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Loan loan = findByIdInternal(db, loanId);
            if (loan == null) {
                throw new LoanAtomicException("LOAN_NOT_FOUND", "Không tìm thấy phiếu mượn");
            }
            if (!loan.isOpen()) {
                throw new LoanAtomicException("ALREADY_RETURNED", "Phiếu đã được trả");
            }

            long fee = feeCalculator.calculateFee(loan.getHanTra(), returnDateIso);
            ContentValues values = new ContentValues();
            values.put(PhieuMuonTable.COL_NGAY_TRA, returnDateIso);
            values.put(PhieuMuonTable.COL_TIEN_PHAT, fee);

            db.update(PhieuMuonTable.TABLE_NAME, values, PhieuMuonTable.COL_ID + " = ?",
                    new String[]{String.valueOf(loanId)});
            db.setTransactionSuccessful();

            loan.setNgayTra(returnDateIso);
            loan.setTienPhat(fee);
            return loan;
        } finally {
            db.endTransaction();
        }
    }

    public List<Loan> findOpenLoans() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseJoinQuery()
                + "WHERE p." + PhieuMuonTable.COL_NGAY_TRA + " IS NULL "
                + "ORDER BY p." + PhieuMuonTable.COL_HAN_TRA + " ASC, p." + PhieuMuonTable.COL_ID + " ASC";
        List<Loan> list = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                list.add(mapLoan(cursor));
            }
        }
        return list;
    }

    public List<Loan> findOverdueLoans(String todayIso) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = baseJoinQuery()
                + "WHERE p." + PhieuMuonTable.COL_NGAY_TRA + " IS NULL "
                + "AND p." + PhieuMuonTable.COL_HAN_TRA + " < ? "
                + "ORDER BY p." + PhieuMuonTable.COL_HAN_TRA + " ASC, p." + PhieuMuonTable.COL_ID + " ASC";
        List<Loan> list = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, new String[]{todayIso})) {
            while (cursor.moveToNext()) {
                list.add(mapLoan(cursor));
            }
        }
        return list;
    }

    private Loan findByIdInternal(SQLiteDatabase db, long loanId) {
        String sql = baseJoinQuery() + "WHERE p." + PhieuMuonTable.COL_ID + " = ?";
        try (Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(loanId)})) {
            if (cursor.moveToFirst()) {
                return mapLoan(cursor);
            }
        }
        return null;
    }

    private String baseJoinQuery() {
        return "SELECT p." + PhieuMuonTable.COL_ID + ", "
                + "p." + PhieuMuonTable.COL_SACH_ID + ", "
                + "p." + PhieuMuonTable.COL_DOC_GIA_ID + ", "
                + "p." + PhieuMuonTable.COL_NGAY_MUON + ", "
                + "p." + PhieuMuonTable.COL_HAN_TRA + ", "
                + "p." + PhieuMuonTable.COL_NGAY_TRA + ", "
                + "p." + PhieuMuonTable.COL_TIEN_PHAT + ", "
                + "d." + DocGiaTable.COL_MA_THE + ", "
                + "d." + DocGiaTable.COL_HO_TEN + ", "
                + "s." + SachTable.COL_TEN + ", "
                + "s." + SachTable.COL_ISBN + " "
                + "FROM " + PhieuMuonTable.TABLE_NAME + " p "
                + "INNER JOIN " + DocGiaTable.TABLE_NAME + " d ON d." + DocGiaTable.COL_ID + " = p." + PhieuMuonTable.COL_DOC_GIA_ID + " "
                + "INNER JOIN " + SachTable.TABLE_NAME + " s ON s." + SachTable.COL_ID + " = p." + PhieuMuonTable.COL_SACH_ID + " ";
    }

    private Loan mapLoan(Cursor cursor) {
        Loan loan = new Loan();
        loan.setId(cursor.getLong(0));
        loan.setSachId(cursor.getLong(1));
        loan.setDocGiaId(cursor.getLong(2));
        loan.setNgayMuon(cursor.getString(3));
        loan.setHanTra(cursor.getString(4));
        loan.setNgayTra(cursor.isNull(5) ? null : cursor.getString(5));
        loan.setTienPhat(cursor.getLong(6));
        loan.setMaTheDocGia(cursor.getString(7));
        loan.setHoTenDocGia(cursor.getString(8));
        loan.setTenSach(cursor.getString(9));
        loan.setIsbnSach(cursor.getString(10));
        return loan;
    }
}
