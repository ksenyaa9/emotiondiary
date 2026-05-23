package com.example.emotiondiary.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.room.Ignore;        // ← добавить импорт
import com.example.emotiondiary.database.Converters;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity(tableName = "mood_entries")
@TypeConverters({Converters.class})
public class MoodEntry {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private int day;
    private int month; // 0-11
    private int year;
    private String moodType;
    private String title;
    private String description;
    private List<String> imagePaths;  // список путей к фото
    private String audioPath;
    private Date createdAt;
    private Date updatedAt;

    // Основной конструктор
    public MoodEntry(int day, int month, int year, String moodType, String title,
                     String description, List<String> imagePaths, String audioPath) {
        this.day = day;
        this.month = month;
        this.year = year;
        this.moodType = moodType;
        this.title = title;
        this.description = description;
        this.imagePaths = imagePaths != null ? imagePaths : new ArrayList<>();
        this.audioPath = audioPath;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    // ★ Пустой конструктор, помечаем @Ignore (если не нужен – удалите)
    @Ignore
    public MoodEntry() {
    }

    // Геттеры
    public int getId() { return id; }
    public int getDay() { return day; }
    public int getMonth() { return month; }
    public int getYear() { return year; }
    public String getMoodType() { return moodType; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public List<String> getImagePaths() { return imagePaths; }
    public String getAudioPath() { return audioPath; }
    public Date getCreatedAt() { return createdAt; }
    public Date getUpdatedAt() { return updatedAt; }

    // Сеттеры
    public void setId(int id) { this.id = id; }
    public void setDay(int day) { this.day = day; }
    public void setMonth(int month) { this.month = month; }
    public void setYear(int year) { this.year = year; }
    public void setMoodType(String moodType) {
        this.moodType = moodType;
        this.updatedAt = new Date();
    }
    public void setTitle(String title) {
        this.title = title;
        this.updatedAt = new Date();
    }
    public void setDescription(String description) {
        this.description = description;
        this.updatedAt = new Date();
    }
    public void setImagePaths(List<String> imagePaths) {
        this.imagePaths = imagePaths;
        this.updatedAt = new Date();
    }
    public void setAudioPath(String audioPath) {
        this.audioPath = audioPath;
        this.updatedAt = new Date();
    }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    // Удобный метод для получения первого фото
    public String getFirstImagePath() {
        if (imagePaths != null && !imagePaths.isEmpty()) {
            return imagePaths.get(0);
        }
        return null;
    }
}