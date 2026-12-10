package com.example.emotiondiary.database;

import android.content.Context;
import android.util.Log;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.emotiondiary.daos.GratitudeDao;
import com.example.emotiondiary.daos.MoodDao;
import com.example.emotiondiary.daos.NoteDao;
import com.example.emotiondiary.daos.SettingsDao;
import com.example.emotiondiary.entities.AppSettings;
import com.example.emotiondiary.entities.GratitudeEntry;
import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.entities.Note;

@Database(
        entities = {
                MoodEntry.class,
                GratitudeEntry.class,
                AppSettings.class,
                Note.class
        },
        version = 4,  // Увеличено с 2 до 3
        exportSchema = false
)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {
    private static final String TAG = "AppDatabase";

    public abstract MoodDao moodDao();
    public abstract GratitudeDao gratitudeDao();
    public abstract SettingsDao settingsDao();
    public abstract NoteDao noteDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "emotion_diary.db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                    initializeSettings(INSTANCE);
                }
            }
        }
        return INSTANCE;
    }

    private static void initializeSettings(final AppDatabase database) {
        new Thread(() -> {
            try {
                if (database.settingsDao().getCount() == 0) {
                    AppSettings defaultSettings = new AppSettings();
                    defaultSettings.setPasswordEnabled(false);
                    defaultSettings.setBackupEnabled(false);
                    database.settingsDao().insert(defaultSettings);
                    Log.d(TAG, "Default settings inserted");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error initializing settings", e);
            }
        }).start();
    }
}