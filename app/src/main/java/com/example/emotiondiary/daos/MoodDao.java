package com.example.emotiondiary.daos;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;
import com.example.emotiondiary.entities.MoodEntry;

@Dao
public interface MoodDao {

    @Insert
    void insert(MoodEntry moodEntry);

    @Update
    void update(MoodEntry moodEntry);

    @Query("SELECT * FROM mood_entries WHERE day = :day AND month = :month AND year = :year")
    MoodEntry getMoodByDate(int day, int month, int year);

    @Query("SELECT * FROM mood_entries WHERE month = :month AND year = :year ORDER BY day ASC")
    List<MoodEntry> getMoodsByMonth(int month, int year);

    @Query("SELECT * FROM mood_entries WHERE year = :year ORDER BY month ASC, day ASC")
    List<MoodEntry> getMoodsByYear(int year);

    @Query("DELETE FROM mood_entries WHERE day = :day AND month = :month AND year = :year")
    void deleteByDate(int day, int month, int year);

    @Query("SELECT COUNT(*) FROM mood_entries WHERE moodType = :moodType AND month = :month AND year = :year")
    int getMoodCount(String moodType, int month, int year);

    @Query("SELECT * FROM mood_entries ORDER BY year DESC, month DESC, day DESC LIMIT :limit")
    List<MoodEntry> getRecentMoods(int limit);

    // ★ ДОБАВЬТЕ ЭТОТ МЕТОД ДЛЯ ПОЛУЧЕНИЯ ВСЕХ ЗАПИСЕЙ ★
    @Query("SELECT * FROM mood_entries ORDER BY year DESC, month DESC, day DESC")
    List<MoodEntry> getAllMoodEntries();

    @Query("SELECT * FROM mood_entries WHERE " +
            "((year = :yearStart AND month = :monthStart AND day >= :dayStart) OR " +
            "(year = :yearEnd AND month = :monthEnd AND day <= :dayEnd) OR " +
            "(year > :yearStart AND year < :yearEnd) OR " +
            "(year = :yearStart AND month > :monthStart) OR " +
            "(year = :yearEnd AND month < :monthEnd)) " +
            "ORDER BY year DESC, month DESC, day DESC")
    List<MoodEntry> getMoodsByWeekRange(int yearStart, int monthStart, int dayStart,
                                        int yearEnd, int monthEnd, int dayEnd);

    // ★ ВАЖНО: ДОБАВЬТЕ ЭТОТ МЕТОД ДЛЯ ПОЛУЧЕНИЯ ЗАПИСИ ПО ID ★
    @Query("SELECT * FROM mood_entries WHERE id = :id")
    MoodEntry getMoodById(int id);
}