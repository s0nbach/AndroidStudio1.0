package com.example.androidstudio10.domain.service;

import com.example.androidstudio10.data.dao.LibrarianDao;
import com.example.androidstudio10.data.dao.SystemLogDao;
import com.example.androidstudio10.data.model.AuditLogEntry;
import com.example.androidstudio10.data.model.Librarian;
import com.example.androidstudio10.domain.security.PasswordHasher;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.util.ClockProvider;
import com.example.androidstudio10.domain.util.FormatUtils;

/**
 * Nghiệp vụ đăng nhập, đăng xuất, khoá tạm thời và khởi tạo thủ thư (FR-08, NFR-08, NFR-11, NFR-12, SF-05).
 */
public class AuthService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final long LOCK_DURATION_MS = 5L * 60L * 1000L; // 5 phút
    public static final String GENERIC_LOGIN_ERROR = "Tên đăng nhập hoặc mật khẩu không đúng";

    private final LibrarianDao librarianDao;
    private final SystemLogDao logDao;
    private final PasswordHasher passwordHasher;
    private final SessionManager sessionManager;
    private final ClockProvider clock;

    public AuthService(LibrarianDao librarianDao,
                       SystemLogDao logDao,
                       PasswordHasher passwordHasher,
                       SessionManager sessionManager,
                       ClockProvider clock) {
        this.librarianDao = librarianDao;
        this.logDao = logDao;
        this.passwordHasher = passwordHasher;
        this.sessionManager = sessionManager;
        this.clock = clock;
    }

    /**
     * Tương đương lệnh quản trị ban đầu {@code flask create-librarian}: tạo tài khoản mặc định nếu chưa có thủ thư nào.
     */
    public void ensureDefaultLibrarianExists() {
        if (librarianDao.countLibrarians() == 0) {
            createLibrarian("thuthu", "Thuvien@2026");
        }
    }

    public void createLibrarian(String username, String plainPassword) {
        String cleanUser = username == null ? "" : username.trim();
        if (cleanUser.isEmpty() || cleanUser.length() > 50) {
            throw new ValidationException("username", "Tên đăng nhập phải từ 1 đến 50 ký tự");
        }
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new ValidationException("password", "Mật khẩu phải có ít nhất 6 ký tự");
        }
        if (librarianDao.findByUsername(cleanUser) != null) {
            throw new ValidationException("username", "Tên đăng nhập đã tồn tại");
        }
        String hash = passwordHasher.hash(plainPassword);
        String todayIso = FormatUtils.toIsoDate(clock.today());
        librarianDao.createLibrarian(cleanUser, hash, todayIso);
    }

    /**
     * FR-08.1, FR-08.2, NFR-12, SF-05: Xác thực thủ thư, ghi nhật ký (không ghi mật khẩu).
     */
    public Librarian login(String username, String plainPassword) {
        String cleanUser = username == null ? "" : username.trim();
        String pass = plainPassword == null ? "" : plainPassword;
        long nowMs = clock.currentTimeMillis();

        Librarian librarian = librarianDao.findByUsername(cleanUser);
        if (librarian == null) {
            logAuth(cleanUser, "Đăng nhập thất bại (không tồn tại tài khoản)");
            throw new BusinessException("AUTH_FAILED", GENERIC_LOGIN_ERROR);
        }

        // Kiểm tra khoá tạm thời (NFR-12)
        if (librarian.getKhoaDenEpochMs() > nowMs) {
            long remainingSeconds = Math.max(1, (librarian.getKhoaDenEpochMs() - nowMs + 999) / 1000);
            long mins = (remainingSeconds + 59) / 60;
            logAuth(cleanUser, "Từ chối đăng nhập do tài khoản đang bị khoá");
            throw new BusinessException("ACCOUNT_LOCKED",
                    "Tài khoản tạm khoá 5 phút do nhập sai quá 5 lần liên tiếp (còn khoảng " + mins + " phút)");
        }

        boolean ok = passwordHasher.verify(pass, librarian.getMatKhauHash());
        if (!ok) {
            int newFails = librarian.getSoLanSai() + 1;
            long lockUntil = 0L;
            if (newFails >= MAX_FAILED_ATTEMPTS) {
                lockUntil = nowMs + LOCK_DURATION_MS;
                librarianDao.updateFailureState(librarian.getId(), 0, lockUntil);
                logAuth(cleanUser, "Khoá tài khoản 5 phút sau 5 lần đăng nhập sai liên tiếp");
                throw new BusinessException("ACCOUNT_LOCKED",
                        "Tài khoản tạm khoá 5 phút do nhập sai quá 5 lần liên tiếp");
            } else {
                librarianDao.updateFailureState(librarian.getId(), newFails, 0L);
                logAuth(cleanUser, "Đăng nhập thất bại (lần " + newFails + ")");
                throw new BusinessException("AUTH_FAILED", GENERIC_LOGIN_ERROR);
            }
        }

        librarianDao.resetFailureState(librarian.getId());
        sessionManager.startSession(librarian.getTenDangNhap());
        logAuth(librarian.getTenDangNhap(), "Đăng nhập thành công");
        return librarian;
    }

    public void logout() {
        String user = sessionManager.getCurrentUsername();
        sessionManager.logout();
        if (user != null) {
            logAuth(user, "Đăng xuất");
        }
    }

    public void requireAuthenticated() {
        if (!sessionManager.isAuthenticated()) {
            throw new BusinessException("UNAUTHENTICATED", "Vui lòng đăng nhập để tiếp tục");
        }
        sessionManager.touch();
    }

    private void logAuth(String username, String detail) {
        logDao.insertLog(new AuditLogEntry(
                FormatUtils.formatTimestampIso(clock.nowVn()),
                AuditLogEntry.TYPE_AUTH,
                null,
                username,
                "thu_thu:" + username,
                detail
        ));
    }
}
