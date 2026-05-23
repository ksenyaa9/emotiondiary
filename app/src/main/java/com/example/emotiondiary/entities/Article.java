/*package com.example.emotiondiary.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import java.util.Date;

@Entity(tableName = "articles")
@TypeConverters({com.example.emotiondiary.database.Converters.class})
public class Article {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private String title;
    private String content;
    private String category;
    private int readTime;
    private String imagePath;
    private Date createdAt;
    private boolean isFavorite;

    public Article(String title, String content, String category, int readTime, String imagePath) {
        this.title = title;
        this.content = content;
        this.category = category;
        this.readTime = readTime;
        this.imagePath = imagePath;
        this.createdAt = new Date();
        this.isFavorite = false;
    }

    // Геттеры
    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getCategory() { return category; }
    public int getReadTime() { return readTime; }
    public String getImagePath() { return imagePath; }
    public Date getCreatedAt() { return createdAt; }
    public boolean isFavorite() { return isFavorite; }

    // Сеттеры
    public void setId(int id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setContent(String content) { this.content = content; }
    public void setCategory(String category) { this.category = category; }
    public void setReadTime(int readTime) { this.readTime = readTime; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public void setFavorite(boolean favorite) { isFavorite = favorite; }
}*/