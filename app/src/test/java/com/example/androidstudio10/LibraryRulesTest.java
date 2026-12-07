package com.example.androidstudio10;

import com.example.androidstudio10.data.model.Book;
import com.example.androidstudio10.domain.rules.LibraryRules;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Kiểm thử đơn vị cho toàn bộ BR-01 đến BR-08, tìm kiếm và sắp xếp tiếng Việt (NFR-15).
 */
public class LibraryRulesTest {

    @Test
    public void br01_isbnValidationAndNormalization() {
        // Hợp lệ: 13 số, 10 số, 9 số + X (có hoặc không có dấu gạch)
        assertTrue(LibraryRules.isValidIsbn("9786041234567"));
        assertTrue(LibraryRules.isValidIsbn("978-604-123-456-7"));
        assertTrue(LibraryRules.isValidIsbn("0123456789"));
        assertTrue(LibraryRules.isValidIsbn("0-123-45678-X"));
        assertTrue(LibraryRules.isValidIsbn("012345678x"));
        assertEquals("9786041234567", LibraryRules.normalizeIsbn("978-604-123-456-7"));
        assertEquals("012345678X", LibraryRules.normalizeIsbn("012345678x"));

        // Không hợp lệ: 9, 11, 14 ký tự, 13 ký tự kết thúc bằng X, X không ở cuối
        assertFalse(LibraryRules.isValidIsbn("12345"));
        assertFalse(LibraryRules.isValidIsbn("123456789"));
        assertFalse(LibraryRules.isValidIsbn("12345678901"));
        assertFalse(LibraryRules.isValidIsbn("978604123456X"));
        assertFalse(LibraryRules.isValidIsbn("97860412345678"));
        assertFalse(LibraryRules.isValidIsbn("1234X67890"));
    }

    @Test
    public void br02_maxThreeOpenLoans() {
        assertTrue(LibraryRules.canBorrowMore(0));
        assertTrue(LibraryRules.canBorrowMore(2));
        assertFalse(LibraryRules.canBorrowMore(3));
        assertFalse(LibraryRules.canBorrowMore(4));
    }

    @Test
    public void br03_dueDateAndOverdueBoundaries() {
        // Cuối tháng & cuối năm
        assertEquals(LocalDate.of(2026, 12, 15),
                LibraryRules.calculateDueDate(LocalDate.of(2026, 12, 1)));
        assertEquals(LocalDate.of(2027, 1, 4),
                LibraryRules.calculateDueDate(LocalDate.of(2026, 12, 21)));

        LocalDate today = LocalDate.of(2026, 12, 20);
        // Hạn trả đúng hôm nay: chưa quá hạn
        assertFalse(LibraryRules.isOverdue(LocalDate.of(2026, 12, 20), null, today));
        // Hạn trả trước hôm nay và chưa trả: quá hạn
        assertTrue(LibraryRules.isOverdue(LocalDate.of(2026, 12, 18), null, today));
        // Đã trả thì không quá hạn
        assertFalse(LibraryRules.isOverdue(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 19), today));
    }

    @Test
    public void br05_lateFeeBoundaries() {
        LocalDate due = LocalDate.of(2026, 12, 15);

        // Trả sớm hoặc đúng hạn -> 0 ngày, 0 đ
        assertEquals(0, LibraryRules.calculateLateDays(due, LocalDate.of(2026, 12, 10)));
        assertEquals(0L, LibraryRules.calculateLateFee(due, LocalDate.of(2026, 12, 10)));
        assertEquals(0, LibraryRules.calculateLateDays(due, LocalDate.of(2026, 12, 15)));
        assertEquals(0L, LibraryRules.calculateLateFee(due, LocalDate.of(2026, 12, 15)));

        // Trễ 1, 3, 19 ngày
        assertEquals(5_000L, LibraryRules.calculateLateFee(due, due.plusDays(1)));
        assertEquals(15_000L, LibraryRules.calculateLateFee(due, due.plusDays(3)));
        assertEquals(95_000L, LibraryRules.calculateLateFee(due, due.plusDays(19)));

        // Trễ 20, 21, 30 ngày -> trần 100.000 đ
        assertEquals(100_000L, LibraryRules.calculateLateFee(due, due.plusDays(20)));
        assertEquals(100_000L, LibraryRules.calculateLateFee(due, due.plusDays(21)));
        assertEquals(100_000L, LibraryRules.calculateLateFee(due, due.plusDays(30)));
    }

    @Test
    public void br06_and_br07_bookDeletionAndCopies() {
        assertTrue(LibraryRules.canDeleteBook(0));
        assertFalse(LibraryRules.canDeleteBook(1));

        assertEquals(0, LibraryRules.calculateAvailableCopies(3, 3));
        assertEquals(0, LibraryRules.calculateAvailableCopies(2, 5));
        assertTrue(LibraryRules.isValidTotalCopiesUpdate(2, 2));
        assertFalse(LibraryRules.isValidTotalCopiesUpdate(1, 2));
        assertFalse(LibraryRules.isValidTotalCopiesUpdate(0, 0));
    }

    @Test
    public void br08_cardCodeAndEmail() {
        assertEquals("DG0001", LibraryRules.formatCardCode(1));
        assertEquals("DG0012", LibraryRules.formatCardCode(12));
        assertEquals("b.tran@example.com", LibraryRules.normalizeEmail("  B.Tran@Example.COM "));
        assertTrue(LibraryRules.isValidEmail("b.tran@example.com"));
        assertFalse(LibraryRules.isValidEmail("sai-dinh-dang"));
    }

    @Test
    public void fr02_vietnameseSearchAndSorting() {
        Book b1 = new Book(1, "9786041111111", "Đắc Nhân Tâm", "Dale Carnegie", 2020, 2, 2);
        Book b2 = new Book(2, "9786042222222", "Dữ Liệu Lớn", "Nguyễn Văn A", 2022, 3, 3);
        Book b3 = new Book(3, "9786043333333", "Lập trình Python cơ bản", "Trần B", 2023, 3, 3);

        // Không phân biệt hoa thường, có phân biệt dấu
        assertTrue(LibraryRules.matchesBookSearch(b3, "lập TRÌNH"));
        assertFalse(LibraryRules.matchesBookSearch(b3, "lap trinh"));

        // Sắp xếp tiếng Việt: "Dữ Liệu Lớn" (D) đứng trước "Đắc Nhân Tâm" (Đ)
        List<Book> sorted = LibraryRules.sortBooksVietnamese(Arrays.asList(b3, b1, b2));
        assertEquals("Dữ Liệu Lớn", sorted.get(0).getTen());
        assertEquals("Đắc Nhân Tâm", sorted.get(1).getTen());
        assertEquals("Lập trình Python cơ bản", sorted.get(2).getTen());
    }
}
