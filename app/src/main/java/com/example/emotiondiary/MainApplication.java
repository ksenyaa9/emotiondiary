package com.example.emotiondiary;

import android.app.Application;
import android.util.Log;
import com.example.emotiondiary.repository.AppRepository;
// Удалён импорт Article

public class MainApplication extends Application {
    private static final String TAG = "MainApplication";
    private AppRepository repository;

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            Log.d(TAG, "Application onCreate started");
            repository = new AppRepository(this);
            Log.d(TAG, "Repository created: " + (repository != null));

            // Удалён вызов initializeSampleData()
        } catch (Exception e) {
            Log.e(TAG, "Error during application initialization: " + e.getMessage(), e);
        }
    }

    public AppRepository getRepository() {
        return repository;
    }
}