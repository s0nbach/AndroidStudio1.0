package com.example.androidstudio10.data.db;

/**
 * Hợp đồng lược đồ CSDL SQLite cho Hệ thống Thư viện mini (DB-01 đến DB-05).
 */
public final class LibraryDbContract {

    public static final String DATABASE_NAME = "thu_vien_mini.db";
    public static final int DATABASE_VERSION = 3;

    private LibraryDbContract() {
    }

    public static final class SachTable {
        public static final String TABLE_NAME = "sach";
        public static final String COL_ID = "id";
        public static final String COL_ISBN = "isbn";
        public static final String COL_TEN = "ten";
        public static final String COL_TAC_GIA = "tac_gia";
        public static final String COL_NAM_XB = "nam_xb";
        public static final String COL_SO_BAN = "so_ban";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_ISBN + " TEXT NOT NULL UNIQUE, "
                        + COL_TEN + " TEXT NOT NULL, "
                        + COL_TAC_GIA + " TEXT NOT NULL, "
                        + COL_NAM_XB + " INTEGER, "
                        + COL_SO_BAN + " INTEGER NOT NULL CHECK (" + COL_SO_BAN + " >= 1)"
                        + ")";

        public static final String SQL_INDEX_TEN =
                "CREATE INDEX IF NOT EXISTS idx_sach_ten ON " + TABLE_NAME + "(" + COL_TEN + ")";
        public static final String SQL_INDEX_TAC_GIA =
                "CREATE INDEX IF NOT EXISTS idx_sach_tac_gia ON " + TABLE_NAME + "(" + COL_TAC_GIA + ")";
    }

    public static final class DocGiaTable {
        public static final String TABLE_NAME = "doc_gia";
        public static final String COL_ID = "id";
        public static final String COL_MA_THE = "ma_the";
        public static final String COL_HO_TEN = "ho_ten";
        public static final String COL_EMAIL = "email";
        public static final String COL_SDT = "sdt";
        public static final String COL_DONG_Y_DU_LIEU = "dong_y_du_lieu";
        public static final String COL_NGAY_TAO = "ngay_tao";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_MA_THE + " TEXT NOT NULL UNIQUE, "
                        + COL_HO_TEN + " TEXT NOT NULL, "
                        + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                        + COL_SDT + " TEXT, "
                        + COL_DONG_Y_DU_LIEU + " INTEGER NOT NULL DEFAULT 1 CHECK (" + COL_DONG_Y_DU_LIEU + " IN (0, 1)), "
                        + COL_NGAY_TAO + " TEXT NOT NULL"
                        + ")";
    }

    public static final class PhieuMuonTable {
        public static final String TABLE_NAME = "phieu_muon";
        public static final String COL_ID = "id";
        public static final String COL_SACH_ID = "sach_id";
        public static final String COL_DOC_GIA_ID = "doc_gia_id";
        public static final String COL_NGAY_MUON = "ngay_muon";
        public static final String COL_HAN_TRA = "han_tra";
        public static final String COL_NGAY_TRA = "ngay_tra";
        public static final String COL_TIEN_PHAT = "tien_phat";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_SACH_ID + " INTEGER NOT NULL REFERENCES " + SachTable.TABLE_NAME + "(" + SachTable.COL_ID + ") ON DELETE RESTRICT, "
                        + COL_DOC_GIA_ID + " INTEGER NOT NULL REFERENCES " + DocGiaTable.TABLE_NAME + "(" + DocGiaTable.COL_ID + ") ON DELETE RESTRICT, "
                        + COL_NGAY_MUON + " TEXT NOT NULL, "
                        + COL_HAN_TRA + " TEXT NOT NULL, "
                        + COL_NGAY_TRA + " TEXT, "
                        + COL_TIEN_PHAT + " INTEGER NOT NULL DEFAULT 0 CHECK (" + COL_TIEN_PHAT + " >= 0)"
                        + ")";

        public static final String SQL_INDEX_SACH_OPEN =
                "CREATE INDEX IF NOT EXISTS idx_phieu_sach_ngay_tra ON " + TABLE_NAME + "(" + COL_SACH_ID + ", " + COL_NGAY_TRA + ")";
        public static final String SQL_INDEX_DOC_GIA_OPEN =
                "CREATE INDEX IF NOT EXISTS idx_phieu_doc_gia_ngay_tra ON " + TABLE_NAME + "(" + COL_DOC_GIA_ID + ", " + COL_NGAY_TRA + ")";
        public static final String SQL_INDEX_HAN_TRA =
                "CREATE INDEX IF NOT EXISTS idx_phieu_han_tra ON " + TABLE_NAME + "(" + COL_NGAY_TRA + ", " + COL_HAN_TRA + ")";
    }

    public static final class ThuThuTable {
        public static final String TABLE_NAME = "thu_thu";
        public static final String COL_ID = "id";
        public static final String COL_TEN_DANG_NHAP = "ten_dang_nhap";
        public static final String COL_MAT_KHAU_HASH = "mat_khau_hash";
        public static final String COL_SO_LAN_SAI = "so_lan_sai";
        public static final String COL_KHOA_DEN_EPOCH_MS = "khoa_den_epoch_ms";
        public static final String COL_NGAY_TAO = "ngay_tao";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_TEN_DANG_NHAP + " TEXT NOT NULL UNIQUE, "
                        + COL_MAT_KHAU_HASH + " TEXT NOT NULL, "
                        + COL_SO_LAN_SAI + " INTEGER NOT NULL DEFAULT 0, "
                        + COL_KHOA_DEN_EPOCH_MS + " INTEGER NOT NULL DEFAULT 0, "
                        + COL_NGAY_TAO + " TEXT NOT NULL"
                        + ")";
    }

    public static final class NhatKyHeThongTable {
        public static final String TABLE_NAME = "nhat_ky_he_thong";
        public static final String COL_ID = "id";
        public static final String COL_THOI_DIEM = "thoi_diem";
        public static final String COL_LOAI = "loai";
        public static final String COL_MA_SU_CO = "ma_su_co";
        public static final String COL_THU_THU = "thu_thu";
        public static final String COL_DOI_TUONG = "doi_tuong";
        public static final String COL_CHI_TIET = "chi_tiet";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_THOI_DIEM + " TEXT NOT NULL, "
                        + COL_LOAI + " TEXT NOT NULL, "
                        + COL_MA_SU_CO + " TEXT, "
                        + COL_THU_THU + " TEXT, "
                        + COL_DOI_TUONG + " TEXT, "
                        + COL_CHI_TIET + " TEXT NOT NULL"
                        + ")";

        public static final String SQL_INDEX_LOAI_THOI_DIEM =
                "CREATE INDEX IF NOT EXISTS idx_nhat_ky_loai_thoi_diem ON " + TABLE_NAME + "(" + COL_LOAI + ", " + COL_THOI_DIEM + ")";
    }
}
