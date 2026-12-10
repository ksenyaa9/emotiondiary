package com.example.emotiondiary.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import com.example.emotiondiary.database.Converters;

import java.util.ArrayList;
import java.util.List;

@Entity(tableName = "app_settings")
@TypeConverters(Converters.class)
public class AppSettings {
    @PrimaryKey
    private int id = 1;

    private String password;
    private String backupEmail;
    private boolean isPasswordEnabled;
    private boolean isBackupEnabled;

    // Новое поле: список email'ов в виде JSON-строки
    private String backupEmails;

    public AppSettings() {
        this.backupEmails = "[]";
    }

    // Геттеры и сеттеры
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getBackupEmail() { return backupEmail; }
    public void setBackupEmail(String backupEmail) { this.backupEmail = backupEmail; }

    public boolean isPasswordEnabled() { return isPasswordEnabled; }
    public void setPasswordEnabled(boolean passwordEnabled) { isPasswordEnabled = passwordEnabled; }

    public boolean isBackupEnabled() { return isBackupEnabled; }
    public void setBackupEnabled(boolean backupEnabled) { isBackupEnabled = backupEnabled; }

    public String getBackupEmails() { return backupEmails; }
    public void setBackupEmails(String backupEmails) { this.backupEmails = backupEmails; }

    // Удобные методы для работы со списком
    public List<String> getBackupEmailList() {
        if (backupEmails == null || backupEmails.isEmpty()) {
            return new ArrayList<>();
        }
        return Converters.stringToList(backupEmails);
    }

    public void setBackupEmailList(List<String> emails) {
        this.backupEmails = Converters.listToString(emails);
    }

    public void addBackupEmail(String email) {
        List<String> list = getBackupEmailList();
        if (!list.contains(email)) {
            list.add(email);
            setBackupEmailList(list);
        }
    }
}