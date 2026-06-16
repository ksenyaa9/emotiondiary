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

    /**
     * Создание резервной копии: кодируем файл БД в Base64 и сохраняем в Realtime Database
     */
    public void uploadBackup(BackupCallback callback) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("Пользователь не авторизован"));
            return;
        }

        new Thread(() -> {
            try {
                File dbFile = context.getDatabasePath("emotion_diary.db");
                if (dbFile == null || !dbFile.exists()) {
                    throw new IOException("Файл базы данных не найден");
                }

                // Делаем checkpoint для целостности
                checkpointDatabase();

                // Кодируем файл в Base64
                String base64Data = encodeFileToBase64(dbFile);
                if (base64Data == null) {
                    throw new IOException("Ошибка кодирования файла");
                }

                // Данные для сохранения
                Map<String, Object> backupData = new HashMap<>();
                backupData.put("data", base64Data);
                backupData.put("timestamp", System.currentTimeMillis());
                backupData.put("size", dbFile.length());

                // Сохраняем в Realtime Database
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

                Log.d(TAG, "Backup saved successfully, size: " + base64Data.length());
                callback.onSuccess();

            } catch (Exception e) {
                Log.e(TAG, "Ошибка загрузки бэкапа", e);
                callback.onFailure(e);
            }
        }).start();
    }

    /**
     * Скачивание и восстановление из последней резервной копии
     */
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

                // Восстанавливаем файл из Base64
                restoreDatabaseFromBase64(base64Data[0]);
                callback.onSuccess();

            } catch (Exception e) {
                Log.e(TAG, "Ошибка восстановления из бэкапа", e);
                callback.onFailure(e);
            }
        }).start();
    }

    // ========== Вспомогательные методы ==========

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

        // Закрываем текущее соединение с БД
        AppDatabase db = AppDatabase.getInstance(context);
        db.close();

        // Перезаписываем файл
        File dbFile = context.getDatabasePath("emotion_diary.db");
        if (dbFile.exists()) {
            dbFile.delete();
        }
        try (FileOutputStream fos = new FileOutputStream(dbFile)) {
            fos.write(decodedBytes);
            fos.flush();
        }
        Log.d(TAG, "Database restored, size: " + decodedBytes.length);
    }

    private void copyFile(File source, File dest) throws IOException {
        try (FileInputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(dest)) {
            FileChannel inChannel = in.getChannel();
            FileChannel outChannel = out.getChannel();
            inChannel.transferTo(0, inChannel.size(), outChannel);
        }
    }

    private void checkpointDatabase() {
        try {
            AppDatabase db = AppDatabase.getInstance(context);
            // Используем query, а не rawQuery – SupportSQLiteDatabase не имеет rawQuery
            db.getOpenHelper().getWritableDatabase().query("PRAGMA wal_checkpoint(FULL)").close();
            Log.d(TAG, "Checkpoint completed");
        } catch (Exception e) {
            Log.e(TAG, "Checkpoint failed", e);
        }
    }
}