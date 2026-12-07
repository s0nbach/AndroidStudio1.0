package com.example.androidstudio10.domain.security;

import com.example.androidstudio10.domain.util.ClockProvider;

/**
 * Quản lý phiên làm việc của thủ thư với thời gian chờ 30 phút không thao tác (FR-08, NFR-11).
 */
public class SessionManager {

    public static final long SESSION_TIMEOUT_MS = 30L * 60L * 1000L; // 30 phút

    private final ClockProvider clock;
    private String currentUsername;
    private long lastActivityEpochMs;

    public SessionManager(ClockProvider clock) {
        this.clock = clock;
    }

    public synchronized void startSession(String username) {
        this.currentUsername = username;
        this.lastActivityEpochMs = clock.currentTimeMillis();
    }

    public synchronized void touch() {
        if (currentUsername != null && !isExpiredInternal()) {
            this.lastActivityEpochMs = clock.currentTimeMillis();
        }
    }

    public synchronized boolean isAuthenticated() {
        if (currentUsername == null) {
            return false;
        }
        if (isExpiredInternal()) {
            logout();
            return false;
        }
        return true;
    }

    public synchronized boolean isExpired() {
        return currentUsername != null && isExpiredInternal();
    }

    private boolean isExpiredInternal() {
        return (clock.currentTimeMillis() - lastActivityEpochMs) >= SESSION_TIMEOUT_MS;
    }

    public synchronized String getCurrentUsername() {
        return isAuthenticated() ? currentUsername : null;
    }

    public synchronized void logout() {
        this.currentUsername = null;
        this.lastActivityEpochMs = 0L;
    }
}
