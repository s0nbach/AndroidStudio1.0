package com.example.androidstudio10.data.model;

/**
 * Thực thể Đầu sách tương ứng bảng {@code sach} (DB-01: soBanCon được tính động từ phiếu mở).
 */
public class Book {
    private long id;
    private String isbn;
    private String ten;
    private String tacGia;
    private Integer namXb;
    private int soBan;
    private int soBanCon;

    public Book() {
    }

    public Book(long id, String isbn, String ten, String tacGia, Integer namXb, int soBan, int soBanCon) {
        this.id = id;
        this.isbn = isbn;
        this.ten = ten;
        this.tacGia = tacGia;
        this.namXb = namXb;
        this.soBan = soBan;
        this.soBanCon = soBanCon;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTen() {
        return ten;
    }

    public void setTen(String ten) {
        this.ten = ten;
    }

    public String getTacGia() {
        return tacGia;
    }

    public void setTacGia(String tacGia) {
        this.tacGia = tacGia;
    }

    public Integer getNamXb() {
        return namXb;
    }

    public void setNamXb(Integer namXb) {
        this.namXb = namXb;
    }

    public int getSoBan() {
        return soBan;
    }

    public void setSoBan(int soBan) {
        this.soBan = soBan;
    }

    public int getSoBanCon() {
        return soBanCon;
    }

    public void setSoBanCon(int soBanCon) {
        this.soBanCon = soBanCon;
    }

    public int getDangMuon() {
        return Math.max(0, soBan - soBanCon);
    }
}
