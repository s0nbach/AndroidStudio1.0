package com.example.androidstudio10.domain.util;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Nguồn thời gian trừu tượng cố định múi giờ Việt Nam (UTC+7, mục 2.2 & 4.3),
 * cho phép giả lập thời gian trong kiểm thử đơn vị và tích hợp.
 */
public interface ClockProvider {
    ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    long currentTimeMillis();

    default LocalDate today() {
        return java.time.Instant.ofEpochMilli(currentTimeMillis())
                .atZone(VN_ZONE)
                .toLocalDate();
    }

    default ZonedDateTime nowVn() {
        return java.time.Instant.ofEpochMilli(currentTimeMillis())
                .atZone(VN_ZONE);
    }

    static ClockProvider systemDefault() {
        return System::currentTimeMillis;
    }
}
