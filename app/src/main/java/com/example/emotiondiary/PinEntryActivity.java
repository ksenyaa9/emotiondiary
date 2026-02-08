package com.example.emotiondiary;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log; // ДОБАВЬТЕ ЭТУ СТРОЧКУ
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.emotiondiary.repository.AppRepository;
import com.example.emotiondiary.entities.AppSettings;

public class PinEntryActivity extends AppCompatActivity {

    private EditText pinEditText;
    private Button submitButton;
    private Button forgotPinButton;
    private TextView titleTextView;
    private TextView attemptsTextView;

    private AppRepository repository;
    private int attemptsLeft = 5;
    private static final int MAX_ATTEMPTS = 5;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_entry);

        initViews();
        setupViews();
        loadSettings();
    }

    private void initViews() {
        pinEditText = findViewById(R.id.pinEditText);
        submitButton = findViewById(R.id.submitButton);
        forgotPinButton = findViewById(R.id.forgotPinButton);
        titleTextView = findViewById(R.id.titleTextView);
        attemptsTextView = findViewById(R.id.attemptsTextView);

        MainApplication app = (MainApplication) getApplicationContext();
        repository = app.getRepository();
    }

    private void setupViews() {
        // Настройка ввода PIN-кода
        pinEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                submitButton.setEnabled(s.length() == 4);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Обработка нажатия Enter
        pinEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                if (pinEditText.getText().length() == 4) {
                    verifyPin();
                    return true;
                }
            }
            return false;
        });

        submitButton.setOnClickListener(v -> verifyPin());

        forgotPinButton.setOnClickListener(v -> {
            // Для сброса PIN-кода (в реальном приложении нужна дополнительная проверка)
            showResetPinDialog();
        });

        updateAttemptsDisplay();
    }

    private void loadSettings() {
        new Thread(() -> {
            AppSettings settings = repository.getSettings();
            if (settings != null && !settings.isPasswordEnabled()) {
                // Если PIN-код отключен, сразу переходим в MainActivity
                runOnUiThread(() -> {
                    startMainActivity();
                    finish();
                });
            }
        }).start();
    }

    private void verifyPin() {
        String enteredPin = pinEditText.getText().toString();

        if (enteredPin.length() != 4) {
            showToast("Введите 4-значный PIN-код");
            return;
        }

        new Thread(() -> {
            try {
                AppSettings settings = repository.getSettings();
                Log.d("PinEntryActivity", "Settings loaded: " + (settings != null));
                Log.d("PinEntryActivity", "Password enabled: " + (settings != null ? settings.isPasswordEnabled() : "null"));
                Log.d("PinEntryActivity", "Saved password: " + (settings != null ? settings.getPassword() : "null"));
                Log.d("PinEntryActivity", "Entered password: " + enteredPin);

                if (settings != null) {
                    String savedPin = settings.getPassword();
                    boolean isCorrect = enteredPin.equals(savedPin);

                    Log.d("PinEntryActivity", "Password comparison: " + isCorrect);

                    runOnUiThread(() -> {
                        if (isCorrect) {
                            // Сброс счетчика попыток при успешном вводе
                            attemptsLeft = MAX_ATTEMPTS;
                            updateAttemptsDisplay();
                            showToast("PIN-код принят");
                            startMainActivity();
                            finish();
                        } else {
                            attemptsLeft--;
                            updateAttemptsDisplay();

                            if (attemptsLeft <= 0) {
                                // Блокировка после исчерпания попыток
                                showToast("Превышено количество попыток. Попробуйте позже.");
                                submitButton.setEnabled(false);
                                pinEditText.setEnabled(false);

                                // В реальном приложении здесь блокировка на время
                                // Например, через 5 минут разблокировка
                                new android.os.Handler().postDelayed(() -> {
                                    attemptsLeft = MAX_ATTEMPTS;
                                    updateAttemptsDisplay();
                                    submitButton.setEnabled(true);
                                    pinEditText.setEnabled(true);
                                    pinEditText.setText("");
                                }, 300000); // 5 минут
                            } else {
                                showToast("Неверный PIN-код. Осталось попыток: " + attemptsLeft);
                                pinEditText.setText("");
                                pinEditText.requestFocus();
                            }
                        }
                    });
                } else {
                    Log.e("PinEntryActivity", "Settings is null");
                    runOnUiThread(() -> showToast("Ошибка проверки PIN-кода"));
                }
            } catch (Exception e) {
                Log.e("PinEntryActivity", "Error verifying pin: " + e.getMessage(), e);
                runOnUiThread(() -> showToast("Ошибка: " + e.getMessage()));
            }
        }).start();
    }

    private void showResetPinDialog() {
        // В реальном приложении здесь должен быть безопасный способ сброса PIN-кода
        // Например, через email или секретный вопрос
        new android.app.AlertDialog.Builder(this)
                .setTitle("Сброс PIN-кода")
                .setMessage("Для сброса PIN-кода необходимо подтвердить вашу личность. Обратитесь в поддержку.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void updateAttemptsDisplay() {
        attemptsTextView.setText("Попыток: " + attemptsLeft + "/" + MAX_ATTEMPTS);
    }

    private void startMainActivity() {
        Intent intent = new Intent(PinEntryActivity.this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        // Предотвращаем возврат на заставку
        moveTaskToBack(true);
    }
}