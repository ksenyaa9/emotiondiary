package com.example.emotiondiary;

import android.app.Application;
import android.util.Log;
import com.example.emotiondiary.repository.AppRepository;
import com.example.emotiondiary.entities.Article;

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

            initializeSampleData();
            Log.d(TAG, "Sample data initialization completed");

        } catch (Exception e) {
            Log.e(TAG, "Error during application initialization: " + e.getMessage(), e);
        }
    }

    public AppRepository getRepository() {
        Log.d(TAG, "getRepository called, repository is: " + (repository != null ? "not null" : "null"));
        return repository;
    }



    private void initializeSampleData() {
        new Thread(() -> {
            try {
                Log.d(TAG, "Sample data thread started");
                if (repository != null && repository.getAllArticles() != null && repository.getAllArticles().isEmpty()) {

                    Article article1 = new Article(
                            "Как управлять своими эмоциями",
                            "Эмоции - это естественная часть нашей жизни. Научитесь управлять ими...",
                            "psychology",
                            5,
                            null
                    );

                    Article article2 = new Article(
                            "Польза ведения дневника благодарностей",
                            "Ежедневная практика благодарности может изменить ваше мышление...",
                            "self_help",
                            3,
                            null
                    );

                    repository.insertArticle(article1);
                    repository.insertArticle(article2);
                    Log.d(TAG, "Sample articles inserted");
                } else {
                    Log.d(TAG, "Articles already exist or repository is null");
                }
            } catch (Exception e) {
                Log.e(TAG, "Error initializing sample data: " + e.getMessage(), e);
            }
        }).start();
    }
}