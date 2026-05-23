/*package com.example.emotiondiary.daos;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;
import com.example.emotiondiary.entities.Article; // Добавьте этот импорт

@Dao
public interface ArticleDao {

    @Insert
    void insert(Article article);

    @Update
    void update(Article article);

    @Query("SELECT * FROM articles ORDER BY createdAt DESC")
    List<Article> getAllArticles();

    @Query("SELECT * FROM articles WHERE category = :category ORDER BY createdAt DESC")
    List<Article> getArticlesByCategory(String category);

    @Query("SELECT * FROM articles WHERE isFavorite = 1 ORDER BY createdAt DESC")
    List<Article> getFavoriteArticles();

    @Query("SELECT * FROM articles WHERE id = :id")
    Article getArticleById(int id);

    @Query("SELECT DISTINCT category FROM articles")
    List<String> getCategories();
}*/