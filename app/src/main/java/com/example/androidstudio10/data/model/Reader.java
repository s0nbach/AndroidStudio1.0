package com.example.androidstudio10.data.model;

/**
 * Thực thể Độc giả tương ứng bảng {@code doc_gia} (FR-04, BR-08, LG-01, LG-02).
 */
public class Reader {
    private long id;
    private String maThe;
    private String hoTen;
    private String email;
    private String sdt;
    private boolean dongYDuLieu;
    private String ngayTao;
    private int soPhieuMo;

    public Reader() {
    }

    public Reader(long id, String maThe, String hoTen, String email, String sdt,
                  boolean dongYDuLieu, String ngayTao, int soPhieuMo) {
        this.id = id;
        this.maThe = maThe;
        this.hoTen = hoTen;
        this.email = email;
        this.sdt = sdt;
        this.dongYDuLieu = dongYDuLieu;
        this.ngayTao = ngayTao;
        this.soPhieuMo = soPhieuMo;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getMaThe() {
        return maThe;
    }

    public void setMaThe(String maThe) {
        this.maThe = maThe;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSdt() {
        return sdt;
    }

    public void setSdt(String sdt) {
        this.sdt = sdt;
    }

    public boolean isDongYDuLieu() {
        return dongYDuLieu;
    }

    public void setDongYDuLieu(boolean dongYDuLieu) {
        this.dongYDuLieu = dongYDuLieu;
    }

    public String getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(String ngayTao) {
        this.ngayTao = ngayTao;
    }

    public int getSoPhieuMo() {
        return soPhieuMo;
    }

    public void setSoPhieuMo(int soPhieuMo) {
        this.soPhieuMo = soPhieuMo;
    }
}
