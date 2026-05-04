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
import com.example.emotiondiary.daos.ArticleDao;
import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.entities.GratitudeEntry;
import com.example.emotiondiary.entities.AppSettings;
import com.example.emotiondiary.entities.Article;

public class AppRepository {
    private static final String TAG = "AppRepository";

    private MoodDao moodDao;
    private GratitudeDao gratitudeDao;
    private SettingsDao settingsDao;
    private ArticleDao articleDao;
    private ExecutorService executor;

    public AppRepository(Application application) {
        try {
            Log.d(TAG, "Initializing AppRepository");

            AppDatabase database = AppDatabase.getInstance(application);
            moodDao = database.moodDao();
            gratitudeDao = database.gratitudeDao();
            settingsDao = database.settingsDao();
            articleDao = database.articleDao();
            executor = Executors.newSingleThreadExecutor();

            Log.d(TAG, "AppRepository initialized successfully");
            Log.d(TAG, "MoodDao: " + (moodDao != null));
            Log.d(TAG, "GratitudeDao: " + (gratitudeDao != null));
            Log.d(TAG, "SettingsDao: " + (settingsDao != null));
            Log.d(TAG, "ArticleDao: " + (articleDao != null));

        } catch (Exception e) {
            Log.e(TAG, "Error initializing AppRepository: " + e.getMessage(), e);
            throw new RuntimeException("Failed to initialize AppRepository", e);
        }
    }

    // Mood operations
    public void insertMood(MoodEntry moodEntry) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in insertMood");
            return;
        }
        executor.execute(() -> {
            try {
                moodDao.insert(moodEntry);
                Log.d(TAG, "Mood entry inserted successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error inserting mood: " + e.getMessage(), e);
            }
        });
    }

    public void updateMood(MoodEntry moodEntry) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in updateMood");
            return;
        }
        executor.execute(() -> {
            try {
                moodDao.update(moodEntry);
                Log.d(TAG, "Mood entry updated successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error updating mood: " + e.getMessage(), e);
            }
        });
    }

    public MoodEntry getMoodByDate(int day, int month, int year) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getMoodByDate");
            return null;
        }
        try {
            Future<MoodEntry> future = executor.submit(() -> {
                try {
                    return moodDao.getMoodByDate(day, month, year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getMoodByDate query: " + e.getMessage(), e);
                    return null;
                }
            });
            MoodEntry result = future.get();
            Log.d(TAG, "getMoodByDate result: " + (result != null ? "found" : "not found"));
            return result;
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood by date: " + e.getMessage(), e);
            return null;
        }
    }


    public MoodEntry getMoodById(int id) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getMoodById");
            return null;
        }
        try {
            Future<MoodEntry> future = executor.submit(() -> {
                try {
                    return moodDao.getMoodById(id);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getMoodById query: " + e.getMessage(), e);
                    return null;
                }
            });
            MoodEntry result = future.get();
            Log.d(TAG, "getMoodById result: " + (result != null ? "found" : "not found"));
            return result;
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood by id: " + e.getMessage(), e);
            return null;
        }
    }

    public List<MoodEntry> getMoodsByYear(int year) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getMoodsByYear");
            return null;
        }
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> {
                try {
                    return moodDao.getMoodsByYear(year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getMoodsByYear query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting moods by year: " + e.getMessage(), e);
            return null;
        }
    }

    public int getMoodCount(String moodType, int month, int year) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getMoodCount");
            return 0;
        }
        try {
            Future<Integer> future = executor.submit(() -> {
                try {
                    return moodDao.getMoodCount(moodType, month, year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getMoodCount query: " + e.getMessage(), e);
                    return 0;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood count: " + e.getMessage(), e);
            return 0;
        }
    }

    // ★ ВАЖНО: Добавьте этот метод для получения всех записей настроения
    public List<MoodEntry> getAllMoodEntries() {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getAllMoodEntries");
            return new ArrayList<>();
        }
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> {
                try {
                    return moodDao.getAllMoodEntries();
                } catch (Exception e) {
                    Log.e(TAG, "Error in getAllMoodEntries query: " + e.getMessage(), e);
                    return new ArrayList<>();
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting all mood entries: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    public void deleteGratitudeByDate(int day, int month, int year) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in deleteGratitudeByDate");
            return;
        }
        executor.execute(() -> {
            try {
                gratitudeDao.deleteByDate(day, month, year);
                Log.d(TAG, "Gratitude entry deleted successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting gratitude: " + e.getMessage(), e);
            }
        });
    }

    public List<GratitudeEntry> getGratitudesByMonth(int month, int year) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in getGratitudesByMonth");
            return null;
        }
        try {
            Future<List<GratitudeEntry>> future = executor.submit(() -> {
                try {
                    return gratitudeDao.getGratitudesByMonth(month, year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getGratitudesByMonth query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitudes by month: " + e.getMessage(), e);
            return null;
        }
    }

    public List<MoodEntry> getMoodsByMonth(int year, int month) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getMoodsByMonth");
            return new ArrayList<>();
        }
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> {
                try {
                    // Правильный порядок параметров: месяц, год
                    return moodDao.getMoodsByMonth(month, year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getMoodsByMonth query: " + e.getMessage(), e);
                    return new ArrayList<>();
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting moods by month: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    // Gratitude operations
    public void insertGratitude(GratitudeEntry gratitudeEntry) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in insertGratitude");
            return;
        }
        executor.execute(() -> {
            try {
                gratitudeDao.insert(gratitudeEntry);
                Log.d(TAG, "Gratitude entry inserted successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error inserting gratitude: " + e.getMessage(), e);
            }
        });
    }

    public GratitudeEntry getGratitudeByDate(int day, int month, int year) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in getGratitudeByDate");
            return null;
        }
        try {
            Future<GratitudeEntry> future = executor.submit(() -> {
                try {
                    return gratitudeDao.getGratitudeByDate(day, month, year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getGratitudeByDate query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitude by date: " + e.getMessage(), e);
            return null;
        }
    }

    // Settings operations
    public AppSettings getSettings() {
        if (settingsDao == null) {
            Log.e(TAG, "SettingsDao is null in getSettings");
            return null;
        }
        try {
            Future<AppSettings> future = executor.submit(() -> {
                try {
                    return settingsDao.getSettings();
                } catch (Exception e) {
                    Log.e(TAG, "Error in getSettings query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting settings: " + e.getMessage(), e);
            return null;
        }
    }

    public void updateSettings(AppSettings settings) {
        if (settingsDao == null) {
            Log.e(TAG, "SettingsDao is null in updateSettings");
            return;
        }
        executor.execute(() -> {
            try {
                settingsDao.update(settings);
                Log.d(TAG, "Settings updated successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error updating settings: " + e.getMessage(), e);
            }
        });
    }

    public void deleteMoodByDate(int day, int month, int year) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in deleteMoodByDate");
            return;
        }
        executor.execute(() -> {
            try {
                moodDao.deleteByDate(day, month, year);
                Log.d(TAG, "Mood entry deleted successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting mood: " + e.getMessage(), e);
            }
        });
    }

    public List<MoodEntry> getRecentMoods(int limit) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getRecentMoods");
            return null;
        }
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> {
                try {
                    return moodDao.getRecentMoods(limit);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getRecentMoods query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting recent moods: " + e.getMessage(), e);
            return null;
        }
    }

    public void updateGratitude(GratitudeEntry gratitudeEntry) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in updateGratitude");
            return;
        }
        executor.execute(() -> {
            try {
                gratitudeDao.update(gratitudeEntry);
                Log.d(TAG, "Gratitude entry updated successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error updating gratitude: " + e.getMessage(), e);
            }
        });
    }

    public List<GratitudeEntry> getRecentGratitudes(int limit) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in getRecentGratitudes");
            return null;
        }
        try {
            Future<List<GratitudeEntry>> future = executor.submit(() -> {
                try {
                    return gratitudeDao.getRecentGratitudes(limit);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getRecentGratitudes query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting recent gratitudes: " + e.getMessage(), e);
            return null;
        }
    }

    // Article operations
    public List<Article> getAllArticles() {
        if (articleDao == null) {
            Log.e(TAG, "ArticleDao is null in getAllArticles");
            return null;
        }
        try {
            Future<List<Article>> future = executor.submit(() -> {
                try {
                    return articleDao.getAllArticles();
                } catch (Exception e) {
                    Log.e(TAG, "Error in getAllArticles query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting all articles: " + e.getMessage(), e);
            return null;
        }
    }

    public void insertArticle(Article article) {
        if (articleDao == null) {
            Log.e(TAG, "ArticleDao is null in insertArticle");
            return;
        }
        executor.execute(() -> {
            try {
                articleDao.insert(article);
                Log.d(TAG, "Article inserted successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error inserting article: " + e.getMessage(), e);
            }
        });
    }

    // Метод для проверки работоспособности репозитория
    public boolean isInitialized() {
        return moodDao != null && gratitudeDao != null && settingsDao != null && articleDao != null;
    }

    // Добавьте эти методы в класс AppRepository:

    public GratitudeEntry getGratitudeById(int id) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in getGratitudeById");
            return null;
        }
        try {
            Future<GratitudeEntry> future = executor.submit(() -> {
                try {
                    return gratitudeDao.getGratitudeById(id);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getGratitudeById query: " + e.getMessage(), e);
                    return null;
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitude by id: " + e.getMessage(), e);
            return null;
        }
    }

    public void deleteGratitudeById(int id) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in deleteGratitudeById");
            return;
        }
        executor.execute(() -> {
            try {
                gratitudeDao.deleteById(id);
                Log.d(TAG, "Gratitude entry deleted successfully by id");
            } catch (Exception e) {
                Log.e(TAG, "Error deleting gratitude by id: " + e.getMessage(), e);
            }
        });
    }

    public List<GratitudeEntry> getGratitudesByDate(int day, int month, int year) {
        if (gratitudeDao == null) {
            Log.e(TAG, "GratitudeDao is null in getGratitudesByDate");
            return new ArrayList<>();
        }
        try {
            Future<List<GratitudeEntry>> future = executor.submit(() -> {
                try {
                    return gratitudeDao.getGratitudesByDate(day, month, year);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getGratitudesByDate query: " + e.getMessage(), e);
                    return new ArrayList<>();
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting gratitudes by date: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    public List<MoodEntry> getMoodsByWeekRange(int yearStart, int monthStart, int dayStart,
                                               int yearEnd, int monthEnd, int dayEnd) {
        if (moodDao == null) {
            Log.e(TAG, "MoodDao is null in getMoodsByWeekRange");
            return new ArrayList<>();
        }
        try {
            Future<List<MoodEntry>> future = executor.submit(() -> {
                try {
                    return moodDao.getMoodsByWeekRange(yearStart, monthStart, dayStart,
                            yearEnd, monthEnd, dayEnd);
                } catch (Exception e) {
                    Log.e(TAG, "Error in getMoodsByWeekRange query: " + e.getMessage(), e);
                    return new ArrayList<>();
                }
            });
            return future.get();
        } catch (Exception e) {
            Log.e(TAG, "Error getting moods by week range: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

}