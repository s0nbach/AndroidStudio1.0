package com.example.androidstudio10;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.androidstudio10.data.model.AuditLogEntry;
import com.example.androidstudio10.domain.service.HealthAndMaintenanceService;
import com.example.androidstudio10.ui.LibraryAppContainer;
import com.example.androidstudio10.ui.fragment.BookFormFragment;
import com.example.androidstudio10.ui.fragment.BookListFragment;
import com.example.androidstudio10.ui.fragment.BorrowBookFragment;
import com.example.androidstudio10.ui.fragment.LoginFragment;
import com.example.androidstudio10.ui.fragment.OpenLoansFragment;
import com.example.androidstudio10.ui.fragment.OverdueLoansFragment;
import com.example.androidstudio10.ui.fragment.ReaderListFragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.util.List;

/**
 * Activity trung tâm quản lý thanh menu dùng chung (6 mục: Sách · Độc giả · Mượn sách · Phiếu mở · Quá hạn · Đăng xuất),
 * bảo vệ phiên làm việc (FR-08.3, NFR-11) và xử lý lỗi tập trung (SF-02).
 */
public class MainActivity extends AppCompatActivity {

    private LibraryAppContainer container;
    private MaterialToolbar topAppBar;
    private BottomNavigationView bottomNavigation;
    private TextView tvGlobalBanner;
    private boolean isShowingLogin = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomInset);
            return WindowInsetsCompat.CONSUMED;
        });

        container = LibraryAppContainer.getInstance(this);
        topAppBar = findViewById(R.id.top_app_bar);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        tvGlobalBanner = findViewById(R.id.tv_global_banner);

        setSupportActionBar(topAppBar);
        setupBottomNavigation();

        if (!container.getSessionManager().isAuthenticated()) {
            showLoginScreen(null);
        } else {
            showAuthenticatedUi();
            if (savedInstanceState == null) {
                bottomNavigation.setSelectedItemId(R.id.nav_books);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkSessionValidity();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (!isShowingLogin) {
            if (!checkSessionValidity()) {
                return true;
            }
            container.getSessionManager().touch();
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.top_app_bar_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem logoutItem = menu.findItem(R.id.action_logout);
        MenuItem healthItem = menu.findItem(R.id.action_health_backup);
        if (logoutItem != null) {
            logoutItem.setVisible(!isShowingLogin);
        }
        if (healthItem != null) {
            healthItem.setVisible(!isShowingLogin);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_logout) {
            logoutUser();
            return true;
        } else if (id == R.id.action_health_backup) {
            showSystemStatusDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (!checkSessionValidity()) {
                return false;
            }
            clearBanner();
            int id = item.getItemId();
            if (id == R.id.nav_books) {
                replaceContent(new BookListFragment());
                return true;
            } else if (id == R.id.nav_readers) {
                replaceContent(new ReaderListFragment());
                return true;
            } else if (id == R.id.nav_borrow) {
                replaceContent(new BorrowBookFragment());
                return true;
            } else if (id == R.id.nav_open_loans) {
                replaceContent(new OpenLoansFragment());
                return true;
            } else if (id == R.id.nav_overdue) {
                replaceContent(new OverdueLoansFragment());
                return true;
            }
            return false;
        });
    }

    public boolean checkSessionValidity() {
        if (!isShowingLogin && !container.getSessionManager().isAuthenticated()) {
            showLoginScreen("Phiên làm việc đã hết hạn hoặc chưa đăng nhập. Vui lòng đăng nhập lại.");
            return false;
        }
        return true;
    }

    public void onLoginSuccess() {
        showAuthenticatedUi();
        showBanner("Đăng nhập thành công (" + container.getSessionManager().getCurrentUsername() + ")", false);
        bottomNavigation.setSelectedItemId(R.id.nav_books);
    }

    public void logoutUser() {
        container.getAuthService().logout();
        showLoginScreen("Đã đăng xuất an toàn.");
    }

    private void showLoginScreen(String bannerMessage) {
        isShowingLogin = true;
        bottomNavigation.setVisibility(View.GONE);
        invalidateOptionsMenu();
        topAppBar.setSubtitle(getString(R.string.app_subtitle));
        if (bannerMessage != null) {
            showBanner(bannerMessage, false);
        } else {
            clearBanner();
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new LoginFragment())
                .commit();
    }

    private void showAuthenticatedUi() {
        isShowingLogin = false;
        bottomNavigation.setVisibility(View.VISIBLE);
        invalidateOptionsMenu();
        String user = container.getSessionManager().getCurrentUsername();
        topAppBar.setSubtitle("Thủ thư: " + (user != null ? user : ""));
    }

    public void navigateToBookForm(Long bookId) {
        if (!checkSessionValidity()) {
            return;
        }
        clearBanner();
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, BookFormFragment.newInstance(bookId))
                .commit();
    }

    public void navigateBackToBookList(String successMessage) {
        if (!checkSessionValidity()) {
            return;
        }
        if (successMessage != null) {
            showBanner(successMessage, false);
        } else {
            clearBanner();
        }
        replaceContent(new BookListFragment());
    }

    private void replaceContent(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    public void showBanner(String message, boolean isError) {
        tvGlobalBanner.setText(message);
        if (isError) {
            tvGlobalBanner.setBackgroundColor(ContextCompat.getColor(this, R.color.error_bg));
            tvGlobalBanner.setTextColor(ContextCompat.getColor(this, R.color.error_text));
        } else {
            tvGlobalBanner.setBackgroundColor(ContextCompat.getColor(this, R.color.success_bg));
            tvGlobalBanner.setTextColor(ContextCompat.getColor(this, R.color.success_text));
        }
        tvGlobalBanner.setVisibility(View.VISIBLE);
    }

    public void clearBanner() {
        tvGlobalBanner.setVisibility(View.GONE);
        tvGlobalBanner.setText("");
    }

    public void handleUnexpectedError(String contextTag, Throwable throwable) {
        String safeMessage = container.getMaintenanceService().recordUnexpectedError(contextTag, throwable);
        showBanner(safeMessage, true);
    }

    private void showSystemStatusDialog() {
        if (!checkSessionValidity()) {
            return;
        }
        HealthAndMaintenanceService maintenance = container.getMaintenanceService();
        boolean healthy = maintenance.checkHealth();
        List<File> backups = maintenance.listBackups();
        List<AuditLogEntry> logs = maintenance.getRecentLogs(5);

        StringBuilder sb = new StringBuilder();
        sb.append("• Trạng thái CSDL (/health): ").append(healthy ? "200 OK (Hoạt động)" : "LỖI KẾT NỐI").append("\n");
        sb.append("• Số bản sao lưu hiện có: ").append(backups.size()).append(" / tối đa 30 bản\n");
        if (!backups.isEmpty()) {
            sb.append("• Bản gần nhất: ").append(backups.get(0).getName()).append("\n");
        }
        sb.append("\nNhật ký gần nhất:\n");
        for (AuditLogEntry e : logs) {
            sb.append("- [").append(e.getLoai()).append("] ").append(e.getChiTiet()).append("\n");
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Tình trạng hệ thống & Sao lưu")
                .setMessage(sb.toString())
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Sao lưu ngay", (d, w) -> {
                    try {
                        File created = maintenance.createManualBackup();
                        showBanner("Đã tạo bản sao lưu: " + created.getName(), false);
                    } catch (Exception ex) {
                        handleUnexpectedError("ManualBackup", ex);
                    }
                });

        if (!backups.isEmpty()) {
            builder.setNeutralButton("Khôi phục bản mới nhất", (d, w) -> confirmRestoreLatestBackup(backups.get(0)));
        }
        builder.show();
    }

    private void confirmRestoreLatestBackup(File backupFile) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận khôi phục CSDL")
                .setMessage("Khôi phục từ " + backupFile.getName() + " sẽ ghi đè dữ liệu hiện tại. Bạn có chắc chắn?")
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Khôi phục", (d, w) -> {
                    try {
                        container.getMaintenanceService().restoreBackup(backupFile);
                        showBanner("Đã khôi phục dữ liệu thành công từ " + backupFile.getName(), false);
                        bottomNavigation.setSelectedItemId(R.id.nav_books);
                    } catch (Exception ex) {
                        handleUnexpectedError("RestoreBackup", ex);
                    }
                })
                .show();
    }
}
