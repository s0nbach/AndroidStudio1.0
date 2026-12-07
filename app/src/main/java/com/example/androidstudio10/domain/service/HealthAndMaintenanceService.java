package com.example.androidstudio10.domain.service;

import android.content.Context;

import com.example.androidstudio10.data.backup.DatabaseBackupManager;
import com.example.androidstudio10.data.dao.SystemLogDao;
import com.example.androidstudio10.data.model.AuditLogEntry;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.util.ClockProvider;
import com.example.androidstudio10.domain.util.FormatUtils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Dịch vụ kiểm tra tình trạng (/health - SF-06), ghi nhật ký lỗi lưu 90 ngày (SF-02, SF-03),
 * và sao lưu/khôi phục CSDL (NFR-05, NFR-06).
 */
public class HealthAndMaintenanceService {

    public static final int ERROR_LOG_RETENTION_DAYS = 90;

    private final Context appContext;
    private final SystemLogDao logDao;
    private final DatabaseBackupManager backupManager;
    private final SessionManager sessionManager;
    private final ClockProvider clock;

    public HealthAndMaintenanceService(Context context,
                                       SystemLogDao logDao,
                                       DatabaseBackupManager backupManager,
                                       SessionManager sessionManager,
                                       ClockProvider clock) {
        this.appContext = context.getApplicationContext();
        this.logDao = logDao;
        this.backupManager = backupManager;
        this.sessionManager = sessionManager;
        this.clock = clock;
    }

    /**
     * Khởi chạy bảo trì hằng ngày: đảm bảo sao lưu hôm nay (giữ 30 bản) và dọn log lỗi quá 90 ngày.
     */
    public void runDailyMaintenance() {
        try {
            String todayIso = FormatUtils.toIsoDate(clock.today());
            backupManager.ensureDailyBackup(todayIso);
        } catch (Exception ex) {
            recordUnexpectedError("DailyBackup", ex);
        }
        try {
            ZonedDateTime cutoff = clock.nowVn().minusDays(ERROR_LOG_RETENTION_DAYS);
            logDao.purgeOldErrorLogs(FormatUtils.formatTimestampIso(cutoff));
        } catch (Exception ignored) {
            // Tránh vòng lặp lỗi khi DB đang có sự cố
        }
    }

    /**
     * SF-06: Tương đương endpoint /health kiểm tra ứng dụng và CSDL hoạt động.
     */
    public boolean checkHealth() {
        return logDao.checkDatabaseHealth();
    }

    public File createManualBackup() throws IOException {
        String tag = clock.nowVn().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss", Locale.US));
        return backupManager.createManualBackup(tag);
    }

    public List<File> listBackups() {
        return backupManager.listBackupsNewestFirst();
    }

    public void restoreBackup(File backupFile) throws IOException {
        backupManager.restoreFromBackup(backupFile);
    }

    public List<AuditLogEntry> getRecentLogs(int limit) {
        return logDao.findRecentLogs(limit);
    }

    /**
     * SF-02 & SF-03: Sinh mã sự cố, ghi log kỹ thuật vào CSDL + tệp log nội bộ, trả thông báo thân thiện.
     */
    public String recordUnexpectedError(String contextTag, Throwable throwable) {
        String incidentId = "ERR-" + clock.today().toString().replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.US);
        String timestamp = FormatUtils.formatTimestampIso(clock.nowVn());
        String stackTrace = getStackTrace(throwable);

        try {
            logDao.insertLog(new AuditLogEntry(
                    timestamp,
                    AuditLogEntry.TYPE_ERROR,
                    incidentId,
                    sessionManager.getCurrentUsername(),
                    contextTag,
                    stackTrace
            ));
        } catch (Exception ignored) {
        }

        writeErrorToFile(timestamp, incidentId, contextTag, stackTrace);

        return "Đã có lỗi xảy ra, vui lòng thử lại hoặc liên hệ phụ trách CNTT (Mã sự cố: " + incidentId + ")";
    }

    private void writeErrorToFile(String timestamp, String incidentId, String contextTag, String stackTrace) {
        try {
            File logDir = new File(appContext.getFilesDir(), "logs");
            if (!logDir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                logDir.mkdirs();
            }
            File logFile = new File(logDir, "errors_" + FormatUtils.toIsoDate(clock.today()) + ".log");
            try (FileWriter fw = new FileWriter(logFile, true);
                 PrintWriter pw = new PrintWriter(fw)) {
                pw.println("[" + timestamp + "] [" + incidentId + "] [" + contextTag + "]");
                pw.println(stackTrace);
                pw.println("---");
            }
        } catch (Exception ignored) {
        }
    }

    private static String getStackTrace(Throwable t) {
        if (t == null) {
            return "Unknown error";
        }
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }
}
