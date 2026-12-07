package com.example.androidstudio10;

import com.example.androidstudio10.domain.security.PasswordHasher;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.util.ClockProvider;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Kiểm thử băm mật khẩu PBKDF2 (NFR-08) và hết hạn phiên 30 phút (NFR-11).
 */
public class SecurityAndSessionTest {

    @Test
    public void nfr08_passwordHashingUsesRandomSaltAndVerifies() {
        PasswordHasher hasher = new PasswordHasher();
        String hash1 = hasher.hash("Thuvien@2026");
        String hash2 = hasher.hash("Thuvien@2026");

        assertNotEquals(hash1, hash2);
        assertTrue(hash1.startsWith("pbkdf2_sha256$"));
        assertTrue(hasher.verify("Thuvien@2026", hash1));
        assertTrue(hasher.verify("Thuvien@2026", hash2));
        assertFalse(hasher.verify("SaiMatKhau", hash1));
    }

    @Test
    public void nfr11_sessionExpiresAfter30MinutesInactivity() {
        AtomicLong now = new AtomicLong(1_700_000_000_000L);
        ClockProvider fakeClock = now::get;
        SessionManager sessionManager = new SessionManager(fakeClock);

        sessionManager.startSession("thuthu");
        assertTrue(sessionManager.isAuthenticated());

        // Sau 20 phút có thao tác -> gia hạn phiên
        now.addAndGet(20L * 60L * 1000L);
        assertTrue(sessionManager.isAuthenticated());
        sessionManager.touch();

        // Thêm 20 phút nữa (chỉ 20 phút kể từ lần thao tác cuối) -> vẫn còn hiệu lực
        now.addAndGet(20L * 60L * 1000L);
        assertTrue(sessionManager.isAuthenticated());

        // Thêm 30 phút không thao tác -> hết hạn
        now.addAndGet(30L * 60L * 1000L);
        assertFalse(sessionManager.isAuthenticated());
        assertNull(sessionManager.getCurrentUsername());
    }
}
