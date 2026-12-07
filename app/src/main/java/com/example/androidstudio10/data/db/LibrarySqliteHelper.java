package com.example.androidstudio10.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.androidstudio10.data.db.LibraryDbContract.DocGiaTable;
import com.example.androidstudio10.data.db.LibraryDbContract.NhatKyHeThongTable;
import com.example.androidstudio10.data.db.LibraryDbContract.PhieuMuonTable;
import com.example.androidstudio10.data.db.LibraryDbContract.SachTable;
import com.example.androidstudio10.data.db.LibraryDbContract.ThuThuTable;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * SQLiteOpenHelper quản lý vòng đời, ràng buộc toàn vẹn, migration có phiên bản (DB-02, DB-05)
 * và khởi tạo dữ liệu mẫu tiếng Việt (Sách, Độc giả, Phiếu mượn đang mở/sắp hết hạn/quá hạn/đã trả).
 */
public class LibrarySqliteHelper extends SQLiteOpenHelper {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_TS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private static volatile LibrarySqliteHelper instance;

    public static LibrarySqliteHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (LibrarySqliteHelper.class) {
                if (instance == null) {
                    instance = new LibrarySqliteHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    /**
     * Đóng và reset singleton để phục vụ khôi phục CSDL từ bản sao lưu (NFR-06).
     */
    public static synchronized void resetInstance() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    public LibrarySqliteHelper(Context context) {
        super(context, LibraryDbContract.DATABASE_NAME, null, LibraryDbContract.DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // DB-02: Bắt buộc bật ràng buộc khoá ngoại ở mức CSDL
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            // Schema v1 cốt lõi
            db.execSQL(SachTable.SQL_CREATE);
            db.execSQL(SachTable.SQL_INDEX_TEN);
            db.execSQL(SachTable.SQL_INDEX_TAC_GIA);

            db.execSQL(DocGiaTable.SQL_CREATE);

            db.execSQL(PhieuMuonTable.SQL_CREATE);
            db.execSQL(PhieuMuonTable.SQL_INDEX_SACH_OPEN);
            db.execSQL(PhieuMuonTable.SQL_INDEX_DOC_GIA_OPEN);
            db.execSQL(PhieuMuonTable.SQL_INDEX_HAN_TRA);

            db.execSQL(ThuThuTable.SQL_CREATE);

            // Bổ sung v2: Bảng nhật ký nghiệp vụ, đăng nhập và lỗi (SF-03..SF-05)
            db.execSQL(NhatKyHeThongTable.SQL_CREATE);
            db.execSQL(NhatKyHeThongTable.SQL_INDEX_LOAI_THOI_DIEM);

            // Bổ sung v3: Khởi tạo dữ liệu mẫu khi bảng còn trống
            seedSampleDataIfEmpty(db);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // DB-05: Migration có phiên bản tăng dần
        db.beginTransaction();
        try {
            if (oldVersion < 2) {
                db.execSQL(NhatKyHeThongTable.SQL_CREATE);
                db.execSQL(NhatKyHeThongTable.SQL_INDEX_LOAI_THOI_DIEM);
            }
            if (oldVersion < 3) {
                seedSampleDataIfEmpty(db);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Chèn dữ liệu mẫu (Sách, Độc giả, Phiếu mượn đang mở, sắp hết hạn, quá hạn và đã trả).
     * Chỉ thêm khi bảng chưa có dữ liệu và bỏ qua nếu đã tồn tại để chạy lại không bị trùng.
     */
    public void seedSampleDataIfEmpty(SQLiteDatabase db) {
        LocalDate today = LocalDate.now(VN_ZONE);

        Map<String, Long> bookIdsByIsbn = seedBooksIfEmpty(db);
        Map<String, Long> readerIdsByCard = seedReadersIfEmpty(db, today);

        if (isTableEmpty(db, PhieuMuonTable.TABLE_NAME)
                && !bookIdsByIsbn.isEmpty()
                && !readerIdsByCard.isEmpty()) {
            seedLoans(db, today, bookIdsByIsbn, readerIdsByCard);
        }

        if (isTableEmpty(db, NhatKyHeThongTable.TABLE_NAME)) {
            ContentValues log = new ContentValues();
            log.put(NhatKyHeThongTable.COL_THOI_DIEM, ZonedDateTime.now(VN_ZONE).format(ISO_TS));
            log.put(NhatKyHeThongTable.COL_LOAI, "BUSINESS");
            log.put(NhatKyHeThongTable.COL_THU_THU, "he_thong");
            log.put(NhatKyHeThongTable.COL_DOI_TUONG, "seed_data");
            log.put(NhatKyHeThongTable.COL_CHI_TIET, "Khởi tạo dữ liệu mẫu Hệ thống Thư viện mini");
            db.insert(NhatKyHeThongTable.TABLE_NAME, null, log);
        }
    }

    private Map<String, Long> seedBooksIfEmpty(SQLiteDatabase db) {
        if (isTableEmpty(db, SachTable.TABLE_NAME)) {
            insertBookIgnore(db, "9786041000011", "Lập trình Python cơ bản", "Nguyễn Văn An", 2024, 4);
            insertBookIgnore(db, "9786041000028", "Cấu trúc dữ liệu và Giải thuật", "Trần Minh Quân", 2023, 3);
            insertBookIgnore(db, "9786041000035", "Cơ sở dữ liệu SQLite thực hành", "Lê Hoàng Phúc", 2025, 2);
            insertBookIgnore(db, "9786041000042", "Dữ liệu lớn và Học máy", "Phạm Thị Hương", 2024, 3);
            insertBookIgnore(db, "9786041000059", "Đắc nhân tâm", "Dale Carnegie (Nguyễn Hiến Lê dịch)", 2022, 2);
            insertBookIgnore(db, "9786041000066", "Điện toán đám mây căn bản", "Vũ Đức Thịnh", 2025, 1);
            insertBookIgnore(db, "9786041000073", "Thiết kế giao diện Android hiện đại", "Hoàng Bảo Long", 2026, 3);
            insertBookIgnore(db, "9786041000080", "An toàn thông tin mạng nội bộ", "Đặng Quang Vinh", 2024, 2);
        }
        return loadIdMap(db, SachTable.TABLE_NAME, SachTable.COL_ISBN, SachTable.COL_ID);
    }

    private Map<String, Long> seedReadersIfEmpty(SQLiteDatabase db, LocalDate today) {
        if (isTableEmpty(db, DocGiaTable.TABLE_NAME)) {
            String created = today.minusDays(30).format(ISO_DATE);
            insertReaderIgnore(db, "DG0001", "Nguyễn Minh Anh", "anh.nguyen@khoacntt.edu.vn", "0912345001", created);
            insertReaderIgnore(db, "DG0002", "Trần Quốc Bảo", "bao.tran@khoacntt.edu.vn", "0912345002", created);
            insertReaderIgnore(db, "DG0003", "Lê Thị Thu Hà", "ha.le@khoacntt.edu.vn", "0912345003", created);
            insertReaderIgnore(db, "DG0004", "Phạm Hoàng Nam", "nam.pham@khoacntt.edu.vn", "0912345004", created);
            insertReaderIgnore(db, "DG0005", "Đỗ Ngọc Lan", "lan.do@khoacntt.edu.vn", "0912345005", created);
        }
        return loadIdMap(db, DocGiaTable.TABLE_NAME, DocGiaTable.COL_MA_THE, DocGiaTable.COL_ID);
    }

    private void seedLoans(SQLiteDatabase db, LocalDate today,
                           Map<String, Long> bookIds, Map<String, Long> readerIds) {
        // 1. Quá hạn 6 ngày (DG0001) -> Phí tạm tính 30.000 đ
        insertLoan(db, bookIds.get("9786041000011"), readerIds.get("DG0001"),
                today.minusDays(6).minusDays(14), today.minusDays(6), null, 0L);

        // 2. Sắp hết hạn - còn 1 ngày (DG0001)
        insertLoan(db, bookIds.get("9786041000028"), readerIds.get("DG0001"),
                today.plusDays(1).minusDays(14), today.plusDays(1), null, 0L);

        // 3. Quá hạn 2 ngày (DG0003) -> Phí tạm tính 10.000 đ
        insertLoan(db, bookIds.get("9786041000035"), readerIds.get("DG0003"),
                today.minusDays(2).minusDays(14), today.minusDays(2), null, 0L);

        // 4. Sắp hết hạn - đúng hạn hôm nay (DG0002, theo BR-03 chưa quá hạn)
        insertLoan(db, bookIds.get("9786041000042"), readerIds.get("DG0002"),
                today.minusDays(14), today, null, 0L);

        // 5. Đang mở bình thường (DG0002) - mượn cuốn duy nhất của 9786041000066 (còn 0/1)
        insertLoan(db, bookIds.get("9786041000066"), readerIds.get("DG0002"),
                today.minusDays(2), today.plusDays(12), null, 0L);

        // 6, 7, 8. DG0005 đang có 3 phiếu mở (gồm 1 phiếu sắp hết hạn còn 2 ngày) để test BR-02
        insertLoan(db, bookIds.get("9786041000059"), readerIds.get("DG0005"),
                today.minusDays(3), today.plusDays(11), null, 0L);
        insertLoan(db, bookIds.get("9786041000073"), readerIds.get("DG0005"),
                today.minusDays(1), today.plusDays(13), null, 0L);
        insertLoan(db, bookIds.get("9786041000011"), readerIds.get("DG0005"),
                today.plusDays(2).minusDays(14), today.plusDays(2), null, 0L);

        // 9. Đã trả đúng hạn (DG0004, hiện có 0 phiếu mở để test mượn mới)
        insertLoan(db, bookIds.get("9786041000035"), readerIds.get("DG0004"),
                today.minusDays(18), today.minusDays(4), today.minusDays(5), 0L);

        // 10. Đã trả trễ 3 ngày (DG0002, phí 15.000 đ)
        insertLoan(db, bookIds.get("9786041000059"), readerIds.get("DG0002"),
                today.minusDays(22), today.minusDays(8), today.minusDays(5), 15_000L);
    }

    private void insertBookIgnore(SQLiteDatabase db, String isbn, String ten, String tacGia, int namXb, int soBan) {
        ContentValues values = new ContentValues();
        values.put(SachTable.COL_ISBN, isbn);
        values.put(SachTable.COL_TEN, ten);
        values.put(SachTable.COL_TAC_GIA, tacGia);
        values.put(SachTable.COL_NAM_XB, namXb);
        values.put(SachTable.COL_SO_BAN, soBan);
        db.insertWithOnConflict(SachTable.TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void insertReaderIgnore(SQLiteDatabase db, String maThe, String hoTen, String email, String sdt, String ngayTao) {
        ContentValues values = new ContentValues();
        values.put(DocGiaTable.COL_MA_THE, maThe);
        values.put(DocGiaTable.COL_HO_TEN, hoTen);
        values.put(DocGiaTable.COL_EMAIL, email);
        values.put(DocGiaTable.COL_SDT, sdt);
        values.put(DocGiaTable.COL_DONG_Y_DU_LIEU, 1);
        values.put(DocGiaTable.COL_NGAY_TAO, ngayTao);
        db.insertWithOnConflict(DocGiaTable.TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void insertLoan(SQLiteDatabase db, Long sachId, Long docGiaId,
                            LocalDate ngayMuon, LocalDate hanTra, LocalDate ngayTra, long tienPhat) {
        if (sachId == null || docGiaId == null) {
            return;
        }
        ContentValues values = new ContentValues();
        values.put(PhieuMuonTable.COL_SACH_ID, sachId);
        values.put(PhieuMuonTable.COL_DOC_GIA_ID, docGiaId);
        values.put(PhieuMuonTable.COL_NGAY_MUON, ngayMuon.format(ISO_DATE));
        values.put(PhieuMuonTable.COL_HAN_TRA, hanTra.format(ISO_DATE));
        if (ngayTra != null) {
            values.put(PhieuMuonTable.COL_NGAY_TRA, ngayTra.format(ISO_DATE));
        } else {
            values.putNull(PhieuMuonTable.COL_NGAY_TRA);
        }
        values.put(PhieuMuonTable.COL_TIEN_PHAT, tienPhat);
        db.insert(PhieuMuonTable.TABLE_NAME, null, values);
    }

    private boolean isTableEmpty(SQLiteDatabase db, String tableName) {
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + tableName, null)) {
            return !c.moveToFirst() || c.getInt(0) == 0;
        }
    }

    private Map<String, Long> loadIdMap(SQLiteDatabase db, String tableName, String keyCol, String idCol) {
        Map<String, Long> map = new HashMap<>();
        try (Cursor c = db.rawQuery("SELECT " + keyCol + ", " + idCol + " FROM " + tableName, null)) {
            while (c.moveToNext()) {
                map.put(c.getString(0), c.getLong(1));
            }
        }
        return map;
    }
}
