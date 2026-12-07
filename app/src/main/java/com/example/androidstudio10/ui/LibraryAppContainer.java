package com.example.androidstudio10.ui;

import android.content.Context;

import com.example.androidstudio10.data.backup.DatabaseBackupManager;
import com.example.androidstudio10.data.dao.BookDao;
import com.example.androidstudio10.data.dao.LibrarianDao;
import com.example.androidstudio10.data.dao.LoanDao;
import com.example.androidstudio10.data.dao.ReaderDao;
import com.example.androidstudio10.data.dao.SystemLogDao;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;
import com.example.androidstudio10.domain.security.PasswordHasher;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.service.AuthService;
import com.example.androidstudio10.domain.service.BookService;
import com.example.androidstudio10.domain.service.HealthAndMaintenanceService;
import com.example.androidstudio10.domain.service.LoanService;
import com.example.androidstudio10.domain.service.ReaderService;
import com.example.androidstudio10.domain.util.ClockProvider;

/**
 * Container quản lý vòng đời các thành phần Tầng Dữ liệu và Tầng Nghiệp vụ (NFR-15).
 */
public class LibraryAppContainer {

    private static volatile LibraryAppContainer instance;

    private final ClockProvider clock;
    private final SessionManager sessionManager;
    private final AuthService authService;
    private final BookService bookService;
    private final ReaderService readerService;
    private final LoanService loanService;
    private final HealthAndMaintenanceService maintenanceService;

    private LibraryAppContainer(Context context) {
        Context appContext = context.getApplicationContext();
        this.clock = ClockProvider.systemDefault();
        LibrarySqliteHelper dbHelper = LibrarySqliteHelper.getInstance(appContext);

        BookDao bookDao = new BookDao(dbHelper);
        ReaderDao readerDao = new ReaderDao(dbHelper);
        LoanDao loanDao = new LoanDao(dbHelper);
        LibrarianDao librarianDao = new LibrarianDao(dbHelper);
        SystemLogDao logDao = new SystemLogDao(dbHelper);
        DatabaseBackupManager backupManager = new DatabaseBackupManager(appContext);

        PasswordHasher passwordHasher = new PasswordHasher();
        this.sessionManager = new SessionManager(clock);

        this.authService = new AuthService(librarianDao, logDao, passwordHasher, sessionManager, clock);
        this.bookService = new BookService(bookDao, logDao, sessionManager, clock);
        this.readerService = new ReaderService(readerDao, logDao, sessionManager, clock);
        this.loanService = new LoanService(loanDao, logDao, sessionManager, clock);
        this.maintenanceService = new HealthAndMaintenanceService(appContext, logDao, backupManager, sessionManager, clock);

        this.authService.ensureDefaultLibrarianExists();
        this.maintenanceService.runDailyMaintenance();
    }

    public static LibraryAppContainer getInstance(Context context) {
        if (instance == null) {
            synchronized (LibraryAppContainer.class) {
                if (instance == null) {
                    instance = new LibraryAppContainer(context);
                }
            }
        }
        return instance;
    }

    public ClockProvider getClock() {
        return clock;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public BookService getBookService() {
        return bookService;
    }

    public ReaderService getReaderService() {
        return readerService;
    }

    public LoanService getLoanService() {
        return loanService;
    }

    public HealthAndMaintenanceService getMaintenanceService() {
        return maintenanceService;
    }
}
