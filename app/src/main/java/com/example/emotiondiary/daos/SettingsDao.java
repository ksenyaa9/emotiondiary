package com.example.emotiondiary.daos;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.example.emotiondiary.entities.AppSettings;

@Dao
public interface SettingsDao {

    @Insert
    void insert(AppSettings settings);

    @Update
    void update(AppSettings settings);

    @Query("SELECT * FROM app_settings WHERE id = 1")
    AppSettings getSettings();

    @Query("SELECT COUNT(*) FROM app_settings")
    int getCount();
}