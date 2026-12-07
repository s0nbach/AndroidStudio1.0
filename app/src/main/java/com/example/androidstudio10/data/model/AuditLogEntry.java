package com.example.androidstudio10.data.model;

/**
 * Bản ghi nhật ký nghiệp vụ, đăng nhập và lỗi hệ thống (SF-03, SF-04, SF-05).
 */
public class AuditLogEntry {
    public static final String TYPE_BUSINESS = "BUSINESS";
    public static final String TYPE_AUTH = "AUTH";
    public static final String TYPE_ERROR = "ERROR";

    private long id;
    private String thoiDiem;
    private String loai;
    private String maSuCo;
    private String thuThu;
    private String doiTuong;
    private String chiTiet;

    public AuditLogEntry() {
    }

    public AuditLogEntry(String thoiDiem, String loai, String maSuCo, String thuThu, String doiTuong, String chiTiet) {
        this.thoiDiem = thoiDiem;
        this.loai = loai;
        this.maSuCo = maSuCo;
        this.thuThu = thuThu;
        this.doiTuong = doiTuong;
        this.chiTiet = chiTiet;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(String thoiDiem) {
        this.thoiDiem = thoiDiem;
    }

    public String getLoai() {
        return loai;
    }

    public void setLoai(String loai) {
        this.loai = loai;
    }

    public String getMaSuCo() {
        return maSuCo;
    }

    public void setMaSuCo(String maSuCo) {
        this.maSuCo = maSuCo;
    }

    public String getThuThu() {
        return thuThu;
    }

    public void setThuThu(String thuThu) {
        this.thuThu = thuThu;
    }

    public String getDoiTuong() {
        return doiTuong;
    }

    public void setDoiTuong(String doiTuong) {
        this.doiTuong = doiTuong;
    }

    public String getChiTiet() {
        return chiTiet;
    }

    public void setChiTiet(String chiTiet) {
        this.chiTiet = chiTiet;
    }
}
