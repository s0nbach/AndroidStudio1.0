package com.example.androidstudio10.domain.rules;

import com.example.androidstudio10.data.model.Book;

import java.text.Collator;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Tập trung toàn bộ 8 Quy tắc nghiệp vụ (BR-01 đến BR-08), sắp xếp và tìm kiếm tiếng Việt (Mục 3.3.5 & 4.3).
 * Lớp thuần Java để đạt độ phủ Unit Test cao (NFR-15).
 */
public final class LibraryRules {

    public static final int MAX_OPEN_LOANS_PER_READER = 3;      // BR-02
    public static final int LOAN_DURATION_DAYS = 14;             // BR-03
    public static final long DAILY_LATE_FEE_VND = 5_000L;        // BR-05
    public static final long MAX_LATE_FEE_VND = 100_000L;        // BR-05
    public static final int BOOKS_PER_PAGE = 20;                 // FR-02.1

    private static final Locale VI_LOCALE = new Locale("vi", "VN");
    private static final Pattern ISBN_13_PATTERN = Pattern.compile("^\\d{13}$");
    private static final Pattern ISBN_10_PATTERN = Pattern.compile("^\\d{9}[\\dX]$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    );

    private LibraryRules() {
    }

    // ======================== BR-01: ISBN ========================

    /**
     * Bỏ dấu gạch ngang và khoảng trắng đầu/cuối, chuẩn hoá chữ 'x' cuối sang 'X'.
     */
    public static String normalizeIsbn(String rawIsbn) {
        if (rawIsbn == null) {
            return "";
        }
        return rawIsbn.trim().replace("-", "").toUpperCase(Locale.US);
    }

    /**
     * BR-01: ISBN gồm 13 chữ số, hoặc 10 ký tự với 9 ký tự đầu là chữ số và ký tự cuối là chữ số hoặc X.
     */
    public static boolean isValidIsbn(String rawIsbn) {
        String normalized = normalizeIsbn(rawIsbn);
        return ISBN_13_PATTERN.matcher(normalized).matches()
                || ISBN_10_PATTERN.matcher(normalized).matches();
    }

    // ======================== BR-02: Giới hạn 3 phiếu mở ========================

    public static boolean canBorrowMore(int currentOpenLoans) {
        return currentOpenLoans < MAX_OPEN_LOANS_PER_READER;
    }

    // ======================== BR-03 & BR-04: Hạn trả & Quá hạn ========================

    public static LocalDate calculateDueDate(LocalDate borrowDate) {
        if (borrowDate == null) {
            throw new IllegalArgumentException("Ngày mượn không được rỗng");
        }
        return borrowDate.plusDays(LOAN_DURATION_DAYS);
    }

    /**
     * BR-03: Phiếu quá hạn khi còn mở (returnDate == null) và hạn trả trước hôm nay (dueDate < today).
     */
    public static boolean isOverdue(LocalDate dueDate, LocalDate returnDate, LocalDate today) {
        if (returnDate != null || dueDate == null || today == null) {
            return false;
        }
        return dueDate.isBefore(today);
    }

    // ======================== BR-05: Tính phí trễ hạn ========================

    public static int calculateLateDays(LocalDate dueDate, LocalDate returnOrReferenceDate) {
        if (dueDate == null || returnOrReferenceDate == null) {
            return 0;
        }
        long diff = ChronoUnit.DAYS.between(dueDate, returnOrReferenceDate);
        return diff > 0 ? (int) diff : 0;
    }

    /**
     * BR-05: Phí trễ = 5.000 đ × số ngày trễ, tối đa 100.000 đ mỗi phiếu; đúng/trước hạn = 0 đ.
     */
    public static long calculateLateFee(LocalDate dueDate, LocalDate returnOrReferenceDate) {
        int lateDays = calculateLateDays(dueDate, returnOrReferenceDate);
        if (lateDays <= 0) {
            return 0L;
        }
        long rawFee = (long) lateDays * DAILY_LATE_FEE_VND;
        return Math.min(rawFee, MAX_LATE_FEE_VND);
    }

    // ======================== BR-06: Xoá đầu sách ========================

    public static boolean canDeleteBook(int totalLoanCount) {
        return totalLoanCount == 0;
    }

    // ======================== BR-07: Số bản & Số bản còn ========================

    public static int calculateAvailableCopies(int totalCopies, int openLoans) {
        return Math.max(0, totalCopies - Math.max(0, openLoans));
    }

    public static boolean isValidTotalCopiesUpdate(int newTotalCopies, int currentOpenLoans) {
        return newTotalCopies >= 1 && newTotalCopies >= currentOpenLoans;
    }

    // ======================== BR-08: Mã thẻ & Email ========================

    public static String formatCardCode(int sequenceNumber) {
        if (sequenceNumber < 1) {
            throw new IllegalArgumentException("Số thứ tự thẻ phải >= 1");
        }
        return String.format(Locale.US, "DG%04d", sequenceNumber);
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    public static boolean isValidEmail(String email) {
        String normalized = normalizeEmail(email);
        return !normalized.isEmpty() && normalized.length() <= 120 && EMAIL_PATTERN.matcher(normalized).matches();
    }

    // ======================== FR-02 & Mục 4.3: Tìm kiếm & Sắp xếp tiếng Việt ========================

    /**
     * FR-02.2: Tìm theo tên hoặc tác giả, không phân biệt hoa thường, CÓ phân biệt dấu tiếng Việt.
     */
    public static boolean matchesBookSearch(Book book, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return true;
        }
        String q = keyword.trim().toLowerCase(VI_LOCALE);
        String title = book.getTen() == null ? "" : book.getTen().toLowerCase(VI_LOCALE);
        String author = book.getTacGia() == null ? "" : book.getTacGia().toLowerCase(VI_LOCALE);
        return title.contains(q) || author.contains(q);
    }

    /**
     * Mục 4.3 & FR-02.1: Sắp xếp theo tên sách A→Z theo thứ tự chữ cái tiếng Việt ("Đ" sau "D").
     */
    public static List<Book> sortBooksVietnamese(List<Book> books) {
        Collator viCollator = Collator.getInstance(VI_LOCALE);
        viCollator.setStrength(Collator.TERTIARY);
        List<Book> sorted = new ArrayList<>(books);
        sorted.sort(Comparator.comparing(
                b -> b.getTen() == null ? "" : b.getTen(),
                viCollator
        ));
        return sorted;
    }
}
