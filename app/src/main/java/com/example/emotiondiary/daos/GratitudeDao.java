package com.example.emotiondiary.daos;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Delete;
import java.util.List;
import com.example.emotiondiary.entities.GratitudeEntry;

@Dao
public interface GratitudeDao {

    @Insert
    void insert(GratitudeEntry gratitudeEntry);

    @Update
    void update(GratitudeEntry gratitudeEntry);

    @Delete
    void delete(GratitudeEntry gratitudeEntry);

    @Query("SELECT * FROM gratitude_entries WHERE day = :day AND month = :month AND year = :year")
    GratitudeEntry getGratitudeByDate(int day, int month, int year);

    @Query("SELECT * FROM gratitude_entries WHERE month = :month AND year = :year ORDER BY day ASC")
    List<GratitudeEntry> getGratitudesByMonth(int month, int year);

    @Query("SELECT * FROM gratitude_entries ORDER BY year DESC, month DESC, day DESC, createdAt DESC LIMIT :limit")
    List<GratitudeEntry> getRecentGratitudes(int limit);

    @Query("SELECT * FROM gratitude_entries WHERE id = :id")
    GratitudeEntry getGratitudeById(int id);

    @Query("DELETE FROM gratitude_entries WHERE day = :day AND month = :month AND year = :year")
    void deleteByDate(int day, int month, int year);

    @Query("DELETE FROM gratitude_entries WHERE id = :id")
    void deleteById(int id);

    @Query("SELECT * FROM gratitude_entries WHERE day = :day AND month = :month AND year = :year ORDER BY createdAt DESC")
    List<GratitudeEntry> getGratitudesByDate(int day, int month, int year);
}