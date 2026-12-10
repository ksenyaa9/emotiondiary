package com.example.emotiondiary.backup;

import android.content.Context;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.emotiondiary.database.AppDatabase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

public class BackupManager {

    private static final String TAG = "BackupManager";
    private final Context context;
    private final FirebaseAuth mAuth;
    private final DatabaseReference databaseRef;

    public BackupManager(Context context) {
        this.context = context.getApplicationContext();
        this.mAuth = FirebaseAuth.getInstance();
        this.databaseRef = FirebaseDatabase.getInstance().getReference();
    }

    public interface BackupCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public void uploadBackup(BackupCallback callback) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("Пользователь не авторизован"));
            return;
        }

        new Thread(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(context);
                db.close();

                performFullCheckpoint();

                File dbFile = context.getDatabasePath("emotion_diary.db");
                if (dbFile == null || !dbFile.exists()) {
                    throw new IOException("Файл базы данных не найден");
                }

                String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
                File tempBackupFile = new File(context.getCacheDir(), "backup_" + timestamp + ".db");
                copyFile(dbFile, tempBackupFile);

                String base64Data = encodeFileToBase64(tempBackupFile);
                if (base64Data == null) {
                    throw new IOException("Ошибка кодирования файла");
                }

                Map<String, Object> backupData = new HashMap<>();
                backupData.put("data", base64Data);
                backupData.put("timestamp", System.currentTimeMillis());
                backupData.put("size", tempBackupFile.length());

                DatabaseReference userBackupRef = databaseRef.child("backups")
                        .child(user.getUid())
                        .child("latest");

                CountDownLatch latch = new CountDownLatch(1);
                final Exception[] uploadError = {null};

                userBackupRef.setValue(backupData, (error, ref) -> {
                    if (error != null) {
                        uploadError[0] = error.toException();
                    }
                    latch.countDown();
                });

                latch.await();
                if (uploadError[0] != null) {
                    throw uploadError[0];
                }

                tempBackupFile.delete();
                AppDatabase.getInstance(context);

                Log.d(TAG, "Backup saved successfully, size: " + base64Data.length());
                callback.onSuccess();

            } catch (Exception e) {
                Log.e(TAG, "Ошибка загрузки бэкапа", e);
                callback.onFailure(e);
            }
        }).start();
    }

    public void downloadAndRestoreBackup(BackupCallback callback) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("Пользователь не авторизован"));
            return;
        }

        new Thread(() -> {
            try {
                DatabaseReference userBackupRef = databaseRef.child("backups")
                        .child(user.getUid())
                        .child("latest");

                CountDownLatch latch = new CountDownLatch(1);
                final String[] base64Data = {null};
                final Exception[] downloadError = {null};

                userBackupRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            base64Data[0] = snapshot.child("data").getValue(String.class);
                        } else {
                            downloadError[0] = new Exception("Резервная копия не найдена");
                        }
                        latch.countDown();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        downloadError[0] = error.toException();
                        latch.countDown();
                    }
                });

                latch.await();
                if (downloadError[0] != null) {
                    throw downloadError[0];
                }
                if (base64Data[0] == null || base64Data[0].isEmpty()) {
                    throw new IOException("Получены пустые данные");
                }

                restoreDatabaseFromBase64(base64Data[0]);
                callback.onSuccess();

            } catch (Exception e) {
                Log.e(TAG, "Ошибка восстановления из бэкапа", e);
                callback.onFailure(e);
            }
        }).start();
    }

    // ========== Вспомогательные методы ==========

    private void performFullCheckpoint() {
        try {
            AppDatabase db = AppDatabase.getInstance(context);
            // Используем execSQL с PRAGMA wal_checkpoint(TRUNCATE)
            db.getOpenHelper().getWritableDatabase().execSQL("PRAGMA wal_checkpoint(TRUNCATE)");
            Log.d(TAG, "Checkpoint (TRUNCATE) completed");
        } catch (Exception e) {
            Log.e(TAG, "Checkpoint failed", e);
        }
    }

    private String encodeFileToBase64(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) file.length()];
            int bytesRead = fis.read(bytes);
            if (bytesRead != bytes.length) {
                throw new IOException("Не удалось прочитать весь файл");
            }
            return Base64.encodeToString(bytes, Base64.DEFAULT);
        }
    }

    private void restoreDatabaseFromBase64(String base64Data) throws IOException {
        byte[] decodedBytes = Base64.decode(base64Data, Base64.DEFAULT);
        if (decodedBytes == null || decodedBytes.length == 0) {
            throw new IOException("Ошибка декодирования Base64");
        }

        Log.d(TAG, "Decoded backup size: " + decodedBytes.length + " bytes");

        AppDatabase db = AppDatabase.getInstance(context);
        db.close();

        File dbFile = context.getDatabasePath("emotion_diary.db");
        File walFile = new File(dbFile.getParent(), "emotion_diary.db-wal");
        File shmFile = new File(dbFile.getParent(), "emotion_diary.db-shm");

        if (dbFile.exists()) dbFile.delete();
        if (walFile.exists()) walFile.delete();
        if (shmFile.exists()) shmFile.delete();

        try (FileOutputStream fos = new FileOutputStream(dbFile)) {
            fos.write(decodedBytes);
            fos.flush();
        }

        Log.d(TAG, "New database file written, size: " + dbFile.length());

        // Переоткрываем БД
        AppDatabase.getInstance(context).getOpenHelper().getWritableDatabase().execSQL("SELECT 1");
        Log.d(TAG, "Database reinitialized");
    }

    private void copyFile(File source, File dest) throws IOException {
        try (FileInputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(dest)) {
            FileChannel inChannel = in.getChannel();
            FileChannel outChannel = out.getChannel();
            inChannel.transferTo(0, inChannel.size(), outChannel);
        }
    }
}