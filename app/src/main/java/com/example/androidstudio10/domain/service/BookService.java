package com.example.androidstudio10.domain.service;

import com.example.androidstudio10.data.dao.BookDao;
import com.example.androidstudio10.data.dao.SystemLogDao;
import com.example.androidstudio10.data.model.AuditLogEntry;
import com.example.androidstudio10.data.model.Book;
import com.example.androidstudio10.domain.rules.LibraryRules;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.util.ClockProvider;
import com.example.androidstudio10.domain.util.FormatUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nghiệp vụ Quản lý đầu sách (FR-01, FR-02, FR-03, BR-01, BR-06, BR-07, SF-04).
 */
public class BookService {

    public static final String FIELD_ISBN = "isbn";
    public static final String FIELD_TEN = "ten";
    public static final String FIELD_TAC_GIA = "tacGia";
    public static final String FIELD_NAM_XB = "namXb";
    public static final String FIELD_SO_BAN = "soBan";

    private final BookDao bookDao;
    private final SystemLogDao logDao;
    private final SessionManager sessionManager;
    private final ClockProvider clock;

    public BookService(BookDao bookDao, SystemLogDao logDao, SessionManager sessionManager, ClockProvider clock) {
        this.bookDao = bookDao;
        this.logDao = logDao;
        this.sessionManager = sessionManager;
        this.clock = clock;
    }

    /**
     * FR-02: Xem danh sách sách, tìm kiếm tiếng Việt (không phân biệt hoa thường, có dấu),
     * sắp xếp A→Z theo chữ cái tiếng Việt ("Đ" sau "D") và phân trang tối đa 20 dòng/trang.
     */
    public PagedResult<Book> searchBooks(String keyword, int page) {
        List<Book> all = bookDao.findAllWithAvailable();
        List<Book> filtered = new ArrayList<>();
        for (Book book : all) {
            if (LibraryRules.matchesBookSearch(book, keyword)) {
                filtered.add(book);
            }
        }
        List<Book> sorted = LibraryRules.sortBooksVietnamese(filtered);

        int totalItems = sorted.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalItems / (double) LibraryRules.BOOKS_PER_PAGE));
        int safePage = Math.max(1, Math.min(page, totalPages));

        int fromIdx = (safePage - 1) * LibraryRules.BOOKS_PER_PAGE;
        int toIdx = Math.min(fromIdx + LibraryRules.BOOKS_PER_PAGE, totalItems);
        List<Book> pageItems = fromIdx < totalItems ? sorted.subList(fromIdx, toIdx) : new ArrayList<>();

        return new PagedResult<>(new ArrayList<>(pageItems), safePage, totalPages, totalItems);
    }

    public List<Book> getAvailableBooksForBorrow() {
        List<Book> all = bookDao.findAllWithAvailable();
        List<Book> available = new ArrayList<>();
        for (Book b : all) {
            if (b.getSoBanCon() > 0) {
                available.add(b);
            }
        }
        return LibraryRules.sortBooksVietnamese(available);
    }

    public Book getBookById(long id) {
        return bookDao.findById(id);
    }

    /**
     * FR-01: Thêm đầu sách mới.
     */
    public Book addBook(String rawIsbn, String ten, String tacGia, String rawNamXb, String rawSoBan) {
        Book validated = validateBookFields(rawIsbn, ten, tacGia, rawNamXb, rawSoBan, null);
        Book existing = bookDao.findByIsbn(validated.getIsbn());
        if (existing != null) {
            throw new ValidationException(FIELD_ISBN, "ISBN đã tồn tại");
        }
        long id = bookDao.insert(validated);
        validated.setId(id);
        validated.setSoBanCon(validated.getSoBan());
        logBusiness("sach:" + validated.getIsbn(), "Thêm đầu sách: " + validated.getTen() + " (SL: " + validated.getSoBan() + ")");
        return validated;
    }

    /**
     * FR-03: Sửa đầu sách.
     */
    public Book updateBook(long bookId, String rawIsbn, String ten, String tacGia, String rawNamXb, String rawSoBan) {
        Book current = bookDao.findById(bookId);
        if (current == null) {
            throw new BusinessException("Không tìm thấy đầu sách cần sửa");
        }

        int openLoans = bookDao.countOpenLoansForBook(bookId);
        Book validated = validateBookFields(rawIsbn, ten, tacGia, rawNamXb, rawSoBan, openLoans);
        validated.setId(bookId);

        Book sameIsbn = bookDao.findByIsbn(validated.getIsbn());
        if (sameIsbn != null && sameIsbn.getId() != bookId) {
            throw new ValidationException(FIELD_ISBN, "ISBN đã tồn tại");
        }

        bookDao.update(validated);
        validated.setSoBanCon(LibraryRules.calculateAvailableCopies(validated.getSoBan(), openLoans));
        logBusiness("sach:" + validated.getIsbn(), "Sửa đầu sách #" + bookId + ": " + validated.getTen() + " (SL: " + validated.getSoBan() + ")");
        return validated;
    }

    /**
     * FR-03.4 & BR-06: Chỉ xoá được đầu sách chưa từng có phiếu mượn.
     */
    public void deleteBook(long bookId) {
        Book current = bookDao.findById(bookId);
        if (current == null) {
            throw new BusinessException("Không tìm thấy đầu sách cần xoá");
        }
        int totalLoans = bookDao.countTotalLoansForBook(bookId);
        if (!LibraryRules.canDeleteBook(totalLoans)) {
            throw new BusinessException("BOOK_HAS_HISTORY", "Sách đã có lịch sử mượn, không thể xoá");
        }
        boolean deleted = bookDao.deleteIfNoLoans(bookId);
        if (!deleted) {
            throw new BusinessException("BOOK_HAS_HISTORY", "Sách đã có lịch sử mượn, không thể xoá");
        }
        logBusiness("sach:" + current.getIsbn(), "Xoá đầu sách: " + current.getTen());
    }

    private Book validateBookFields(String rawIsbn, String rawTen, String rawTacGia,
                                    String rawNamXb, String rawSoBan, Integer openLoansForUpdate) {
        Map<String, String> errors = new LinkedHashMap<>();

        String normalizedIsbn = LibraryRules.normalizeIsbn(rawIsbn);
        if (normalizedIsbn.isEmpty() || !LibraryRules.isValidIsbn(rawIsbn)) {
            errors.put(FIELD_ISBN, "ISBN không hợp lệ");
        }

        String ten = rawTen == null ? "" : rawTen.trim();
        if (ten.isEmpty()) {
            errors.put(FIELD_TEN, "Vui lòng nhập tên sách");
        } else if (ten.length() > 200) {
            errors.put(FIELD_TEN, "Tên sách tối đa 200 ký tự");
        }

        String tacGia = rawTacGia == null ? "" : rawTacGia.trim();
        if (tacGia.isEmpty()) {
            errors.put(FIELD_TAC_GIA, "Vui lòng nhập tác giả");
        } else if (tacGia.length() > 200) {
            errors.put(FIELD_TAC_GIA, "Tên tác giả tối đa 200 ký tự");
        }

        Integer namXb = null;
        if (rawNamXb != null && !rawNamXb.trim().isEmpty()) {
            try {
                int parsedYear = Integer.parseInt(rawNamXb.trim());
                if (parsedYear < 1000 || parsedYear > 2100) {
                    errors.put(FIELD_NAM_XB, "Năm xuất bản không hợp lệ");
                } else {
                    namXb = parsedYear;
                }
            } catch (NumberFormatException ex) {
                errors.put(FIELD_NAM_XB, "Năm xuất bản phải là số nguyên");
            }
        }

        int soBan = 0;
        if (rawSoBan == null || rawSoBan.trim().isEmpty()) {
            errors.put(FIELD_SO_BAN, "Số bản phải từ 1 trở lên");
        } else {
            try {
                soBan = Integer.parseInt(rawSoBan.trim());
                if (soBan < 1) {
                    errors.put(FIELD_SO_BAN, "Số bản phải từ 1 trở lên");
                } else if (openLoansForUpdate != null
                        && !LibraryRules.isValidTotalCopiesUpdate(soBan, openLoansForUpdate)) {
                    errors.put(FIELD_SO_BAN,
                            "Số bản không được nhỏ hơn số bản đang cho mượn (" + openLoansForUpdate + ")");
                }
            } catch (NumberFormatException ex) {
                errors.put(FIELD_SO_BAN, "Số bản phải là số nguyên");
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        Book book = new Book();
        book.setIsbn(normalizedIsbn);
        book.setTen(ten);
        book.setTacGia(tacGia);
        book.setNamXb(namXb);
        book.setSoBan(soBan);
        return book;
    }

    private void logBusiness(String target, String detail) {
        logDao.insertLog(new AuditLogEntry(
                FormatUtils.formatTimestampIso(clock.nowVn()),
                AuditLogEntry.TYPE_BUSINESS,
                null,
                sessionManager.getCurrentUsername(),
                target,
                detail
        ));
    }
}
