package com.example.emotiondiary.database;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import android.content.Context;
import android.util.Log;

import com.example.emotiondiary.daos.MoodDao;
import com.example.emotiondiary.daos.GratitudeDao;
import com.example.emotiondiary.daos.SettingsDao;
import com.example.emotiondiary.daos.ArticleDao;
import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.entities.GratitudeEntry;
import com.example.emotiondiary.entities.AppSettings;
import com.example.emotiondiary.entities.Article;

@Database(
        entities = {
                MoodEntry.class,
                GratitudeEntry.class,
                AppSettings.class,
                Article.class
        },
        version = 2,
        exportSchema = false
)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {
    private static final String TAG = "AppDatabase";

    public abstract MoodDao moodDao();
    public abstract GratitudeDao gratitudeDao();
    public abstract SettingsDao settingsDao();
    public abstract ArticleDao articleDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        Log.d(TAG, "getInstance called");

        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    try {
                        Log.d(TAG, "Creating new database instance");
                        INSTANCE = Room.databaseBuilder(
                                        context.getApplicationContext(),
                                        AppDatabase.class,
                                        "emotion_diary.db"
                                )
                                .fallbackToDestructiveMigration()
                                .build();
                        Log.d(TAG, "Database instance created successfully");

                        // Инициализация настроек в фоновом потоке
                        initializeSettings(INSTANCE);

                    } catch (Exception e) {
                        Log.e(TAG, "Error creating database: " + e.getMessage(), e);
                        throw new RuntimeException("Failed to create database", e);
                    }
                }
            }
        }
        return INSTANCE;
    }

    private static void initializeSettings(AppDatabase database) {
        new Thread(() -> {
            try {
                Log.d(TAG, "Initializing settings...");
                if (database.settingsDao().getCount() == 0) {
                    AppSettings defaultSettings = new AppSettings();
                    defaultSettings.setPasswordEnabled(false);
                    defaultSettings.setBackupEnabled(false);
                    database.settingsDao().insert(defaultSettings);
                    Log.d(TAG, "Default settings inserted");
                } else {
                    Log.d(TAG, "Settings already exist");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error initializing settings: " + e.getMessage(), e);
            }
        }).start();
    }
}