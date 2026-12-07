package com.example.androidstudio10.domain.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Tiện ích bản địa hoá ngày (dd/MM/yyyy, UTC+7), ISO (YYYY-MM-DD) và tiền tệ ("15.000 đ") (Mục 4.3, DB-04).
 */
public final class FormatUtils {

    private static final DateTimeFormatter VN_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter ISO_DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private FormatUtils() {
    }

    public static String toIsoDate(LocalDate date) {
        return date == null ? "" : date.format(ISO_DATE_FORMAT);
    }

    public static LocalDate parseIsoDate(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) {
            return null;
        }
        return LocalDate.parse(isoDate.trim(), ISO_DATE_FORMAT);
    }

    public static String formatDateVn(LocalDate date) {
        return date == null ? "" : date.format(VN_DATE_FORMAT);
    }

    public static String formatIsoDateToVn(String isoDate) {
        LocalDate date = parseIsoDate(isoDate);
        return formatDateVn(date);
    }

    public static String formatTimestampIso(ZonedDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(ISO_TIMESTAMP_FORMAT);
    }

    /**
     * Định dạng tiền tệ Việt Nam theo mục 4.3: "15.000 đ" (dấu chấm ngăn cách hàng nghìn, không thập phân).
     */
    public static String formatCurrencyVnd(long amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(amount) + " đ";
    }
}
