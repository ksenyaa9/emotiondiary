package com.example.emotiondiary.repository;

import android.app.Application;
import android.util.Log;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.example.emotiondiary.database.AppDatabase;
import com.example.emotiondiary.daos.MoodDao;
import com.example.emotiondiary.daos.GratitudeDao;
import com.example.emotiondiary.daos.SettingsDao;
import com.example.emotiondiary.daos.NoteDao;
import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.entities.GratitudeEntry;
import com.example.emotiondiary.entities.AppSettings;
import com.example.emotiondiary.entities.Note;

public class AppRepository {
    private static final String TAG = "AppRepository";

    private MoodDao moodDao;
    private GratitudeDao gratitudeDao;
    private SettingsDao settingsDao;
    private NoteDao noteDao;          // вместо ArticleDao
    private ExecutorService executor;

    public AppRepository(Application application) {
        try {
            Log.d(TAG, "Initializing AppRepository");
            AppDatabase database = AppDatabase.getInstance(application);
            moodDao = database.moodDao();
            gratitudeDao = database.gratitudeDao();
            settingsDao = database.settingsDao();
            noteDao = database.noteDao();
            executor = Executors.newSingleThreadExecutor();
            Log.d(TAG, "AppRepository initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing AppRepository", e);
            throw new RuntimeException("Failed to initialize AppRepository", e);
        }
    }

    // ---------- Mood operations ----------
    public void insertMood(MoodEntry moodEntry) {
        executor.execute(() -> {
            try {
                moodDao.insert(moodEntry);
                Log.d(TAG, "Mood entry inserted");
            } catch (Exception e) {
                Log.e(TAG, "Error inserting mood", e);
            }
        });
    }

    public void updateMood(MoodEntry moodEntry) {
        executor.execute(() -> {
            try {
                moodDao.update(moodEntry);
                Log.d(TAG, "Mood entry updated");
            } catch (Exception e) {
                Log.e(TAG, "Error updating mood", e);
            }
        });
    }

    public MoodEntry getMoodByDate(int day, int month, int year) {
        try {
            Future<MoodEntry> future = executor.submit(() -> moodDao.getMoodByDate(day, month, year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood by date", e);
            return null;
        }
    }

    public MoodEntry getMoodById(int id) {
        try {
            Future<MoodEntry> future = executor.submit(() -> moodDao.getMoodById(id));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood by id", e);
            return null;
        }
    }

    public List<MoodEntry> getMoodsByYear(int year) {
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> moodDao.getMoodsByYear(year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting moods by year", e);
            return null;
        }
    }

    public int getMoodCount(String moodType, int month, int year) {
        try {
            Future<Integer> future = executor.submit(() -> moodDao.getMoodCount(moodType, month, year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood count", e);
            return 0;
        }
    }

    public List<MoodEntry> getAllMoodEntries() {
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> moodDao.getAllMoodEntries());
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting all mood entries", e);
            return new ArrayList<>();
        }
    }

    public List<MoodEntry> getMoodsByMonth(int year, int month) {
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> moodDao.getMoodsByMonth(month, year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting moods by month", e);
            return new ArrayList<>();
        }
    }

    public void deleteMoodByDate(int day, int month, int year) {
        executor.execute(() -> {
            try {
                moodDao.deleteByDate(day, month, year);
                Log.d(TAG, "Mood entry deleted");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting mood", e);
            }
        });
    }

    public List<MoodEntry> getRecentMoods(int limit) {
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> moodDao.getRecentMoods(limit));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting recent moods", e);
            return null;
        }
    }

    public List<MoodEntry> getMoodsByWeekRange(int yearStart, int monthStart, int dayStart,
                                               int yearEnd, int monthEnd, int dayEnd) {
        try {
            Future<List<MoodEntry>> future = executor.submit(() ->
                    moodDao.getMoodsByWeekRange(yearStart, monthStart, dayStart, yearEnd, monthEnd, dayEnd));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting moods by week range", e);
            return new ArrayList<>();
        }
    }

    // ---------- Gratitude operations ----------
    public void insertGratitude(GratitudeEntry gratitudeEntry) {
        executor.execute(() -> {
            try {
                gratitudeDao.insert(gratitudeEntry);
                Log.d(TAG, "Gratitude inserted");
            } catch (Exception e) {
                Log.e(TAG, "Error inserting gratitude", e);
            }
        });
    }

    public void updateGratitude(GratitudeEntry gratitudeEntry) {
        executor.execute(() -> {
            try {
                gratitudeDao.update(gratitudeEntry);
                Log.d(TAG, "Gratitude updated");
            } catch (Exception e) {
                Log.e(TAG, "Error updating gratitude", e);
            }
        });
    }

    public GratitudeEntry getGratitudeByDate(int day, int month, int year) {
        try {
            Future<GratitudeEntry> future = executor.submit(() -> gratitudeDao.getGratitudeByDate(day, month, year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitude by date", e);
            return null;
        }
    }

    public List<GratitudeEntry> getGratitudesByMonth(int month, int year) {
        try {
            Future<List<GratitudeEntry>> future = executor.submit(() -> gratitudeDao.getGratitudesByMonth(month, year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitudes by month", e);
            return null;
        }
    }

    public List<GratitudeEntry> getRecentGratitudes(int limit) {
        try {
            Future<List<GratitudeEntry>> future = executor.submit(() -> gratitudeDao.getRecentGratitudes(limit));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting recent gratitudes", e);
            return null;
        }
    }

    public GratitudeEntry getGratitudeById(int id) {
        try {
            Future<GratitudeEntry> future = executor.submit(() -> gratitudeDao.getGratitudeById(id));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitude by id", e);
            return null;
        }
    }

    public void deleteGratitudeById(int id) {
        executor.execute(() -> {
            try {
                gratitudeDao.deleteById(id);
                Log.d(TAG, "Gratitude deleted by id");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting gratitude by id", e);
            }
        });
    }

    public List<GratitudeEntry> getGratitudesByDate(int day, int month, int year) {
        try {
            Future<List<GratitudeEntry>> future = executor.submit(() -> gratitudeDao.getGratitudesByDate(day, month, year));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitudes by date", e);
            return new ArrayList<>();
        }
    }

    public void deleteGratitudeByDate(int day, int month, int year) {
        executor.execute(() -> {
            try {
                gratitudeDao.deleteByDate(day, month, year);
                Log.d(TAG, "Gratitude deleted by date");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting gratitude by date", e);
            }
        });
    }

    // ---------- Settings operations ----------
    public AppSettings getSettings() {
        try {
            Future<AppSettings> future = executor.submit(() -> settingsDao.getSettings());
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting settings", e);
            return null;
        }
    }

    public void updateSettings(AppSettings settings) {
        executor.execute(() -> {
            try {
                settingsDao.update(settings);
                Log.d(TAG, "Settings updated");
            } catch (Exception e) {
                Log.e(TAG, "Error updating settings", e);
            }
        });
    }

    // ---------- Note operations (вместо статей) ----------
    public void insertNote(Note note) {
        executor.execute(() -> {
            try {
                noteDao.insert(note);
                Log.d(TAG, "Note inserted");
            } catch (Exception e) {
                Log.e(TAG, "Error inserting note", e);
            }
        });
    }

    public void updateNote(Note note) {
        executor.execute(() -> {
            try {
                noteDao.update(note);
                Log.d(TAG, "Note updated");
            } catch (Exception e) {
                Log.e(TAG, "Error updating note", e);
            }
        });
    }

    public void deleteNote(Note note) {
        executor.execute(() -> {
            try {
                noteDao.delete(note);
                Log.d(TAG, "Note deleted");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting note", e);
            }
        });
    }

    public List<Note> getAllNotes() {
        try {
            Future<List<Note>> future = executor.submit(() -> noteDao.getAllNotes());
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting all notes", e);
            return new ArrayList<>();
        }
    }

    public Note getNoteById(int id) {
        try {
            Future<Note> future = executor.submit(() -> noteDao.getNoteById(id));
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting note by id", e);
            return null;
        }
    }

    // Вспомогательный метод для проверки инициализации
    public boolean isInitialized() {
        return moodDao != null && gratitudeDao != null && settingsDao != null && noteDao != null;
    }
}