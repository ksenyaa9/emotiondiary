package com.example.emotiondiary.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.Ignore;  // <-- добавьте этот импорт

@Entity(tableName = "app_settings")
public class AppSettings {
    @PrimaryKey
    private int id = 1;

    private String password;
    private String backupEmail;
    private boolean isPasswordEnabled;
    private boolean isBackupEnabled;

    public AppSettings() {}  // Room использует этот конструктор

    @Ignore  // <-- добавить аннотацию
    public AppSettings(String password, String backupEmail, boolean isPasswordEnabled, boolean isBackupEnabled) {
        this.password = password;
        this.backupEmail = backupEmail;
        this.isPasswordEnabled = isPasswordEnabled;
        this.isBackupEnabled = isBackupEnabled;
    }

    // Геттеры
    public int getId() { return id; }
    public String getPassword() { return password; }
    public String getBackupEmail() { return backupEmail; }
    public boolean isPasswordEnabled() { return isPasswordEnabled; }
    public boolean isBackupEnabled() { return isBackupEnabled; }

    // Сеттеры
    public void setId(int id) { this.id = id; }
    public void setPassword(String password) { this.password = password; }
    public void setBackupEmail(String backupEmail) { this.backupEmail = backupEmail; }
    public void setPasswordEnabled(boolean passwordEnabled) { isPasswordEnabled = passwordEnabled; }
    public void setBackupEnabled(boolean backupEnabled) { isBackupEnabled = backupEnabled; }
}