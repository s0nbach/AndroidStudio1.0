package com.example.androidstudio10.data.backup;

import android.content.Context;

import com.example.androidstudio10.data.db.LibraryDbContract;
import com.example.androidstudio10.data.db.LibrarySqliteHelper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Quản lý sao lưu tự động hằng ngày (giữ tối đa 30 bản gần nhất) và khôi phục CSDL (NFR-05, NFR-06, LG-04).
 */
public class DatabaseBackupManager {

    public static final int MAX_BACKUP_FILES = 30;
    private static final String BACKUP_DIR_NAME = "backups";
    private static final String BACKUP_PREFIX = "thu_vien_mini_";
    private static final String BACKUP_SUFFIX = ".db";

    private final Context appContext;

    public DatabaseBackupManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public File getBackupDirectory() {
        File dir = new File(appContext.getFilesDir(), BACKUP_DIR_NAME);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    /**
     * Thực hiện sao lưu nếu chưa có bản sao lưu cho ngày hôm nay (dạng YYYY-MM-DD).
     */
    public synchronized File ensureDailyBackup(String todayIsoDate) throws IOException {
        File dailyFile = new File(getBackupDirectory(), BACKUP_PREFIX + todayIsoDate + BACKUP_SUFFIX);
        if (dailyFile.exists() && dailyFile.length() > 0) {
            return dailyFile;
        }
        return createBackupWithName(dailyFile.getName());
    }

    public synchronized File createManualBackup(String timestampTag) throws IOException {
        return createBackupWithName(BACKUP_PREFIX + timestampTag + BACKUP_SUFFIX);
    }

    private File createBackupWithName(String fileName) throws IOException {
        // Đảm bảo DB đã được khởi tạo trước khi sao chép
        LibrarySqliteHelper helper = LibrarySqliteHelper.getInstance(appContext);
        helper.getReadableDatabase();

        File dbFile = appContext.getDatabasePath(LibraryDbContract.DATABASE_NAME);
        File target = new File(getBackupDirectory(), fileName);
        if (dbFile.exists()) {
            copyFile(dbFile, target);
            pruneOldBackups();
        }
        return target;
    }

    public synchronized List<File> listBackupsNewestFirst() {
        File[] files = getBackupDirectory().listFiles((dir, name) ->
                name.startsWith(BACKUP_PREFIX) && name.endsWith(BACKUP_SUFFIX));
        if (files == null || files.length == 0) {
            return new ArrayList<>();
        }
        Arrays.sort(files, Comparator.comparing(File::getName).reversed());
        return Arrays.asList(files);
    }

    /**
     * Khôi phục CSDL từ một bản sao lưu đã chọn (NFR-06).
     */
    public synchronized void restoreFromBackup(File backupFile) throws IOException {
        if (backupFile == null || !backupFile.exists() || backupFile.length() == 0) {
            throw new IOException("Tệp sao lưu không tồn tại hoặc rỗng.");
        }
        File dbFile = appContext.getDatabasePath(LibraryDbContract.DATABASE_NAME);
        LibrarySqliteHelper.resetInstance();
        copyFile(backupFile, dbFile);
        // Xoá tệp WAL/SHM cũ nếu có để tránh lệch dữ liệu
        File walFile = new File(dbFile.getPath() + "-wal");
        File shmFile = new File(dbFile.getPath() + "-shm");
        if (walFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            walFile.delete();
        }
        if (shmFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            shmFile.delete();
        }
        LibrarySqliteHelper.getInstance(appContext).getReadableDatabase();
    }

    private void pruneOldBackups() {
        List<File> backups = listBackupsNewestFirst();
        for (int i = MAX_BACKUP_FILES; i < backups.size(); i++) {
            //noinspection ResultOfMethodCallIgnored
            backups.get(i).delete();
        }
    }

    private static void copyFile(File source, File dest) throws IOException {
        try (FileInputStream inStream = new FileInputStream(source);
             FileOutputStream outStream = new FileOutputStream(dest);
             FileChannel inChannel = inStream.getChannel();
             FileChannel outChannel = outStream.getChannel()) {
            long transferred = 0;
            long size = inChannel.size();
            while (transferred < size) {
                transferred += inChannel.transferTo(transferred, size - transferred, outChannel);
            }
        }
    }
}
