package com.example.androidstudio10.data.model;

/**
 * Thực thể Thủ thư tương ứng bảng {@code thu_thu} (FR-08, NFR-08, NFR-12).
 */
public class Librarian {
    private long id;
    private String tenDangNhap;
    private String matKhauHash;
    private int soLanSai;
    private long khoaDenEpochMs;
    private String ngayTao;

    public Librarian() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    public String getMatKhauHash() {
        return matKhauHash;
    }

    public void setMatKhauHash(String matKhauHash) {
        this.matKhauHash = matKhauHash;
    }

    public int getSoLanSai() {
        return soLanSai;
    }

    public void setSoLanSai(int soLanSai) {
        this.soLanSai = soLanSai;
    }

    public long getKhoaDenEpochMs() {
        return khoaDenEpochMs;
    }

    public void setKhoaDenEpochMs(long khoaDenEpochMs) {
        this.khoaDenEpochMs = khoaDenEpochMs;
    }

    public String getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(String ngayTao) {
        this.ngayTao = ngayTao;
    }
}
