package com.example.androidstudio10.data.model;

/**
 * Thực thể Phiếu mượn tương ứng bảng {@code phieu_muon} (FR-05, FR-06, FR-07, DB-03).
 * Mỗi phiếu gắn đúng 1 cuốn sách và 1 độc giả; đang mở khi {@code ngayTra == null}.
 */
public class Loan {
    private long id;
    private long sachId;
    private long docGiaId;
    private String ngayMuon;
    private String hanTra;
    private String ngayTra;
    private long tienPhat;

    // Thuộc tính JOIN phục vụ hiển thị MH-06, MH-07
    private String maTheDocGia;
    private String hoTenDocGia;
    private String tenSach;
    private String isbnSach;

    // Trường tính toán phục vụ MH-07 (quá hạn)
    private int soNgayTreTamTinh;
    private long phiTamTinh;

    public Loan() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getSachId() {
        return sachId;
    }

    public void setSachId(long sachId) {
        this.sachId = sachId;
    }

    public long getDocGiaId() {
        return docGiaId;
    }

    public void setDocGiaId(long docGiaId) {
        this.docGiaId = docGiaId;
    }

    public String getNgayMuon() {
        return ngayMuon;
    }

    public void setNgayMuon(String ngayMuon) {
        this.ngayMuon = ngayMuon;
    }

    public String getHanTra() {
        return hanTra;
    }

    public void setHanTra(String hanTra) {
        this.hanTra = hanTra;
    }

    public String getNgayTra() {
        return ngayTra;
    }

    public void setNgayTra(String ngayTra) {
        this.ngayTra = ngayTra;
    }

    public long getTienPhat() {
        return tienPhat;
    }

    public void setTienPhat(long tienPhat) {
        this.tienPhat = tienPhat;
    }

    public String getMaTheDocGia() {
        return maTheDocGia;
    }

    public void setMaTheDocGia(String maTheDocGia) {
        this.maTheDocGia = maTheDocGia;
    }

    public String getHoTenDocGia() {
        return hoTenDocGia;
    }

    public void setHoTenDocGia(String hoTenDocGia) {
        this.hoTenDocGia = hoTenDocGia;
    }

    public String getTenSach() {
        return tenSach;
    }

    public void setTenSach(String tenSach) {
        this.tenSach = tenSach;
    }

    public String getIsbnSach() {
        return isbnSach;
    }

    public void setIsbnSach(String isbnSach) {
        this.isbnSach = isbnSach;
    }

    public boolean isOpen() {
        return ngayTra == null || ngayTra.trim().isEmpty();
    }

    public int getSoNgayTreTamTinh() {
        return soNgayTreTamTinh;
    }

    public void setSoNgayTreTamTinh(int soNgayTreTamTinh) {
        this.soNgayTreTamTinh = soNgayTreTamTinh;
    }

    public long getPhiTamTinh() {
        return phiTamTinh;
    }

    public void setPhiTamTinh(long phiTamTinh) {
        this.phiTamTinh = phiTamTinh;
    }
}
