package com.example.androidstudio10.domain.service;

import com.example.androidstudio10.data.dao.ReaderDao;
import com.example.androidstudio10.data.dao.SystemLogDao;
import com.example.androidstudio10.data.model.AuditLogEntry;
import com.example.androidstudio10.data.model.Reader;
import com.example.androidstudio10.domain.rules.LibraryRules;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.util.ClockProvider;
import com.example.androidstudio10.domain.util.FormatUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nghiệp vụ Cấp thẻ & Quản lý Độc giả (FR-04, BR-08, LG-01, LG-02).
 */
public class ReaderService {

    public static final String FIELD_HO_TEN = "hoTen";
    public static final String FIELD_EMAIL = "email";
    public static final String FIELD_SDT = "sdt";
    public static final String FIELD_DONG_Y = "dongY";

    private final ReaderDao readerDao;
    private final SystemLogDao logDao;
    private final SessionManager sessionManager;
    private final ClockProvider clock;

    public ReaderService(ReaderDao readerDao, SystemLogDao logDao, SessionManager sessionManager, ClockProvider clock) {
        this.readerDao = readerDao;
        this.logDao = logDao;
        this.sessionManager = sessionManager;
        this.clock = clock;
    }

    public List<Reader> getAllReaders() {
        return readerDao.findAllWithOpenLoanCount();
    }

    public Reader findByCardCode(String cardCode) {
        if (cardCode == null || cardCode.trim().isEmpty()) {
            return null;
        }
        return readerDao.findByCardCode(cardCode.trim());
    }

    /**
     * FR-04, BR-08, LG-02: Kiểm tra họ tên, email, xác nhận đồng ý xử lý dữ liệu và cấp mã thẻ DG0001...
     */
    public Reader registerReader(String rawHoTen, String rawEmail, String rawSdt, boolean dongYDuLieu) {
        Map<String, String> errors = new LinkedHashMap<>();

        String hoTen = rawHoTen == null ? "" : rawHoTen.trim();
        if (hoTen.isEmpty()) {
            errors.put(FIELD_HO_TEN, "Vui lòng nhập họ tên độc giả");
        } else if (hoTen.length() > 100) {
            errors.put(FIELD_HO_TEN, "Họ tên tối đa 100 ký tự");
        }

        String emailLower = LibraryRules.normalizeEmail(rawEmail);
        if (emailLower.isEmpty() || !LibraryRules.isValidEmail(emailLower)) {
            errors.put(FIELD_EMAIL, "Email không đúng định dạng");
        }

        String sdt = rawSdt == null ? "" : rawSdt.trim();
        if (!sdt.isEmpty()) {
            if (!sdt.matches("^[0-9+\\s.-]{8,15}$")) {
                errors.put(FIELD_SDT, "Số điện thoại không hợp lệ (8–15 ký tự)");
            }
        }

        if (!dongYDuLieu) {
            errors.put(FIELD_DONG_Y, "Độc giả cần xác nhận đồng ý xử lý dữ liệu cá nhân theo Luật 91/2025/QH15");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        if (readerDao.existsByEmailLower(emailLower)) {
            throw new ValidationException(FIELD_EMAIL, "Email đã được dùng");
        }

        String todayIso = FormatUtils.toIsoDate(clock.today());
        Reader created = readerDao.insertWithGeneratedCardCode(hoTen, emailLower, sdt, true, todayIso);

        logDao.insertLog(new AuditLogEntry(
                FormatUtils.formatTimestampIso(clock.nowVn()),
                AuditLogEntry.TYPE_BUSINESS,
                null,
                sessionManager.getCurrentUsername(),
                "doc_gia:" + created.getMaThe(),
                "Cấp thẻ độc giả " + created.getMaThe() + " - " + created.getHoTen()
        ));
        return created;
    }
}
