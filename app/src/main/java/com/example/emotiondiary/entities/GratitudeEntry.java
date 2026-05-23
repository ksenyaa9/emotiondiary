package com.example.emotiondiary.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.room.Ignore;        // ← добавить импорт
import java.util.Date;

@Entity(tableName = "gratitude_entries")
@TypeConverters({com.example.emotiondiary.database.Converters.class})
public class GratitudeEntry {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int day;
    public int month;
    public int year;
    public String question1;
    public String question2;
    public String question3;
    public String question4;
    public String question5;
    public String question6;
    public Date createdAt;

    // Основной конструктор, используемый Room
    public GratitudeEntry(int day, int month, int year,
                          String question1, String question2, String question3,
                          String question4, String question5, String question6) {
        this.day = day;
        this.month = month;
        this.year = year;
        this.question1 = question1;
        this.question2 = question2;
        this.question3 = question3;
        this.question4 = question4;
        this.question5 = question5;
        this.question6 = question6;
        this.createdAt = new Date();
    }

    // ★ Пустой конструктор, необходимый Room для некоторых операций, помечаем @Ignore
    // Если вы не используете пустой конструктор, можете удалить этот метод.
    @Ignore
    public GratitudeEntry() {
    }

    // Геттеры
    public int getId() { return id; }
    public int getDay() { return day; }
    public int getMonth() { return month; }
    public int getYear() { return year; }
    public String getQuestion1() { return question1; }
    public String getQuestion2() { return question2; }
    public String getQuestion3() { return question3; }
    public String getQuestion4() { return question4; }
    public String getQuestion5() { return question5; }
    public String getQuestion6() { return question6; }
    public Date getCreatedAt() { return createdAt; }

    // Сеттеры
    public void setId(int id) { this.id = id; }
    public void setDay(int day) { this.day = day; }
    public void setMonth(int month) { this.month = month; }
    public void setYear(int year) { this.year = year; }
    public void setQuestion1(String question1) { this.question1 = question1; }
    public void setQuestion2(String question2) { this.question2 = question2; }
    public void setQuestion3(String question3) { this.question3 = question3; }
    public void setQuestion4(String question4) { this.question4 = question4; }
    public void setQuestion5(String question5) { this.question5 = question5; }
    public void setQuestion6(String question6) { this.question6 = question6; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}