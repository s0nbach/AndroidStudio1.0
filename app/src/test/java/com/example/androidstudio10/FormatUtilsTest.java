package com.example.androidstudio10;

import com.example.androidstudio10.domain.util.FormatUtils;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;

/**
 * Kiểm thử định dạng ngày dd/MM/yyyy và tiền tệ tiếng Việt (Mục 4.3).
 */
public class FormatUtilsTest {

    @Test
    public void formatDateAndCurrency() {
        LocalDate date = LocalDate.of(2026, 12, 15);
        assertEquals("2026-12-15", FormatUtils.toIsoDate(date));
        assertEquals("15/12/2026", FormatUtils.formatDateVn(date));
        assertEquals("15/12/2026", FormatUtils.formatIsoDateToVn("2026-12-15"));

        assertEquals("0 đ", FormatUtils.formatCurrencyVnd(0));
        assertEquals("5.000 đ", FormatUtils.formatCurrencyVnd(5000));
        assertEquals("15.000 đ", FormatUtils.formatCurrencyVnd(15000));
        assertEquals("100.000 đ", FormatUtils.formatCurrencyVnd(100000));
    }
}
