package com.example.emotiondiary;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;
import com.example.emotiondiary.repository.AppRepository;
import com.example.emotiondiary.entities.AppSettings;

public class SplashActivity extends AppCompatActivity {

    private AppRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        MainApplication app = (MainApplication) getApplicationContext();
        repository = app.getRepository();

        // Через 3 секунды проверяем настройки PIN-кода
        new Handler().postDelayed(() -> {
            checkPinStatusAndNavigate();
        }, 3000); // 3000 мс = 3 сек
    }

    private void checkPinStatusAndNavigate() {
        new Thread(() -> {
            AppSettings settings = repository.getSettings();
            runOnUiThread(() -> {
                if (settings != null && settings.isPasswordEnabled() &&
                        settings.getPassword() != null && !settings.getPassword().isEmpty()) {
                    // PIN-код включен - переходим на экран ввода PIN
                    startActivity(new Intent(SplashActivity.this, PinEntryActivity.class));
                } else {
                    // PIN-код отключен - переходим прямо в приложение
                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                }
                finish();
            });
        }).start();
    }
}