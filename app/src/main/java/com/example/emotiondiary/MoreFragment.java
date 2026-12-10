package com.example.emotiondiary;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.emotiondiary.backup.BackupManager;
import com.example.emotiondiary.entities.AppSettings;
import com.example.emotiondiary.repository.AppRepository;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.List;

public class MoreFragment extends Fragment {

    private static final String TAG = "MoreFragment";

    private Switch switchBackup;
    private AppRepository repository;
    private LinearLayout notesLayout;
    private LinearLayout passwordLayout;
    private LinearLayout layoutBackupCreate;
    private LinearLayout layoutBackupRestore;

    private FirebaseAuth mAuth;
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);
        mAuth = FirebaseAuth.getInstance();
        initViews(view);
        setupClickListeners(view);
        loadSettings();
        return view;
    }

    private void initViews(View view) {
        notesLayout = view.findViewById(R.id.layout_notes);
        passwordLayout = view.findViewById(R.id.layout_password);
        switchBackup = view.findViewById(R.id.switch_backup);
        layoutBackupCreate = view.findViewById(R.id.layout_backup_create);
        layoutBackupRestore = view.findViewById(R.id.layout_backup_restore);

        if (getActivity() != null) {
            MainApplication app = (MainApplication) getActivity().getApplicationContext();
            repository = app.getRepository();
        }
    }

    private void setupClickListeners(View view) {
        notesLayout.setOnClickListener(v -> openNotes());
        passwordLayout.setOnClickListener(v -> openPinSetup());
        switchBackup.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Log.d(TAG, "Switch changed to: " + isChecked);
            handleBackupSetting(isChecked);
        });
        layoutBackupCreate.setOnClickListener(v -> performBackupWithAuth());
        layoutBackupRestore.setOnClickListener(v -> confirmRestore());
    }

    // ---------- Ручное создание резервной копии ----------

    private void performBackupWithAuth() {
        showAuthDialog(true);
    }

    // ---------- Автоматическое резервное копирование (переключатель) ----------

    private void handleBackupSetting(boolean isEnabled) {
        Log.d(TAG, "handleBackupSetting: isEnabled = " + isEnabled);
        if (repository == null) {
            Log.e(TAG, "Repository is null");
            return;
        }

        if (isEnabled) {
            Log.d(TAG, "showAuthDialogForBackupSetting called");
            showAuthDialogForBackupSetting();
        } else {
            // Отключаем
            new Thread(() -> {
                try {
                    AppSettings settings = repository.getSettings();
                    if (settings != null) {
                        settings.setBackupEnabled(false);
                        repository.updateSettings(settings);
                        // Показываем Toast в UI-потоке
                        mainHandler.post(() -> showToast("Автоматическое резервное копирование отключено"));
                    } else {
                        mainHandler.post(() -> showToast("Ошибка: настройки не найдены"));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error disabling backup", e);
                    mainHandler.post(() -> showToast("Ошибка отключения: " + e.getMessage()));
                }
            }).start();
        }
    }

    private void showAuthDialogForBackupSetting() {
        // Получаем список сохранённых email'ов в фоне, затем показываем диалог в UI
        new Thread(() -> {
            try {
                AppSettings settings = repository.getSettings();
                if (settings == null) {
                    mainHandler.post(() -> {
                        showToast("Ошибка загрузки настроек");
                        switchBackup.setChecked(false);
                    });
                    return;
                }

                final List<String> emails = settings.getBackupEmailList();
                Log.d(TAG, "Emails list size: " + emails.size());
                final AppSettings finalSettings = settings;

                mainHandler.post(() -> {
                    if (emails.isEmpty()) {
                        Log.d(TAG, "No emails, showing new email dialog");
                        showNewEmailAndPasswordDialog(finalSettings);
                    } else {
                        Log.d(TAG, "Emails found, showing choice dialog");
                        showEmailChoiceAndPasswordDialog(finalSettings, emails);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error loading emails", e);
                mainHandler.post(() -> {
                    showToast("Ошибка загрузки email'ов");
                    switchBackup.setChecked(false);
                });
            }
        }).start();
    }

    // ---------- Диалоги аутентификации ----------

    // Универсальный диалог для ручного бэкапа (вход/регистрация)
    private void showAuthDialog(boolean forBackup) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Подтверждение");
        builder.setMessage("Введите email и пароль для создания резервной копии.");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_auth, null);
        final EditText etEmail = dialogView.findViewById(R.id.et_auth_email);
        final EditText etPassword = dialogView.findViewById(R.id.et_auth_password);
        builder.setView(dialogView);

        builder.setPositiveButton("Продолжить", (dialog, which) -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                showToast("Заполните оба поля");
                return;
            }
            authenticateAndPerformBackup(email, password);
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    // Диалог для автоматического бэкапа (с выбором email)
    private void showEmailChoiceAndPasswordDialog(final AppSettings settings, final List<String> emails) {
        String[] items = emails.toArray(new String[0]);
        String[] finalItems = new String[items.length + 1];
        System.arraycopy(items, 0, finalItems, 0, items.length);
        finalItems[items.length] = "+ Добавить новый email";

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Выберите email и введите пароль");
        builder.setItems(finalItems, (dialog, which) -> {
            if (which == finalItems.length - 1) {
                showNewEmailAndPasswordDialog(settings);
            } else {
                String selectedEmail = finalItems[which];
                showPasswordDialog(settings, selectedEmail);
            }
        });
        builder.setNegativeButton("Отмена", (dialog, which) -> {
            Log.d(TAG, "Email choice dialog cancelled");
            switchBackup.setChecked(false);
            dialog.dismiss();
        });
        builder.setOnCancelListener(dialog -> {
            Log.d(TAG, "Email choice dialog cancelled (onCancel)");
            switchBackup.setChecked(false);
        });
        builder.show();
    }

    // Диалог ввода нового email и пароля
    private void showNewEmailAndPasswordDialog(final AppSettings settings) {
        Log.d(TAG, "showNewEmailAndPasswordDialog called");
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Новый email");
        builder.setMessage("Введите email и пароль для автоматического резервного копирования.");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_auth, null);
        final EditText etEmail = dialogView.findViewById(R.id.et_auth_email);
        final EditText etPassword = dialogView.findViewById(R.id.et_auth_password);
        builder.setView(dialogView);

        builder.setPositiveButton("Сохранить", (dialog, which) -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                showToast("Заполните оба поля");
                return;
            }
            authenticateAndEnableBackup(settings, email, password);
        });
        builder.setNegativeButton("Отмена", (dialog, which) -> {
            Log.d(TAG, "New email dialog cancelled");
            switchBackup.setChecked(false);
            dialog.dismiss();
        });
        builder.setOnCancelListener(dialog -> {
            Log.d(TAG, "New email dialog cancelled (onCancel)");
            switchBackup.setChecked(false);
        });
        builder.show();
    }

    // Диалог ввода пароля для существующего email
    private void showPasswordDialog(final AppSettings settings, final String email) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Введите пароль");
        builder.setMessage("Введите пароль для email: " + email);

        final EditText input = new EditText(getContext());
        input.setHint("Пароль");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(input);

        builder.setPositiveButton("Подтвердить", (dialog, which) -> {
            String password = input.getText().toString().trim();
            if (TextUtils.isEmpty(password)) {
                showToast("Введите пароль");
                return;
            }
            authenticateAndEnableBackup(settings, email, password);
        });
        builder.setNegativeButton("Отмена", (dialog, which) -> {
            Log.d(TAG, "Password dialog cancelled");
            switchBackup.setChecked(false);
            dialog.dismiss();
        });
        builder.setOnCancelListener(dialog -> {
            Log.d(TAG, "Password dialog cancelled (onCancel)");
            switchBackup.setChecked(false);
        });
        builder.show();
    }

    // ---------- Аутентификация и действия ----------

    private void authenticateAndPerformBackup(final String email, final String password) {
        ProgressDialog progress = new ProgressDialog(getContext());
        progress.setMessage("Подключение...");
        progress.setCancelable(false);
        progress.show();

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        progress.dismiss();
                        showToast("Вход выполнен");
                        saveBackupEmail(email);
                        startBackup(mAuth.getCurrentUser());
                    } else {
                        // Если нет аккаунта – регистрируем
                        mAuth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener(taskReg -> {
                                    progress.dismiss();
                                    if (taskReg.isSuccessful()) {
                                        showToast("Аккаунт создан");
                                        saveBackupEmail(email);
                                        startBackup(mAuth.getCurrentUser());
                                    } else {
                                        showToast("Ошибка: " + taskReg.getException().getMessage());
                                    }
                                });
                    }
                });
    }

    private void authenticateAndEnableBackup(final AppSettings settings, final String email, final String password) {
        ProgressDialog progress = new ProgressDialog(getContext());
        progress.setMessage("Подключение...");
        progress.setCancelable(false);
        progress.show();

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        progress.dismiss();
                        showToast("Вход выполнен");
                        // Сохраняем email и включаем бэкап
                        settings.addBackupEmail(email);
                        settings.setBackupEmail(email);
                        settings.setBackupEnabled(true);
                        repository.updateSettings(settings);
                        switchBackup.setChecked(true);
                        showToast("Автоматическое резервное копирование включено для: " + email);
                    } else {
                        // Если нет аккаунта – регистрируем
                        mAuth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener(taskReg -> {
                                    progress.dismiss();
                                    if (taskReg.isSuccessful()) {
                                        showToast("Аккаунт создан");
                                        settings.addBackupEmail(email);
                                        settings.setBackupEmail(email);
                                        settings.setBackupEnabled(true);
                                        repository.updateSettings(settings);
                                        switchBackup.setChecked(true);
                                        showToast("Автоматическое резервное копирование включено для: " + email);
                                    } else {
                                        showToast("Ошибка: " + taskReg.getException().getMessage());
                                        switchBackup.setChecked(false);
                                    }
                                });
                    }
                });
    }

    private void saveBackupEmail(String email) {
        new Thread(() -> {
            AppSettings settings = repository.getSettings();
            if (settings != null) {
                settings.addBackupEmail(email);
                settings.setBackupEmail(email);
                repository.updateSettings(settings);
                Log.d(TAG, "Email saved: " + email);
            }
        }).start();
    }

    private void startBackup(FirebaseUser user) {
        ProgressDialog progress = new ProgressDialog(getContext());
        progress.setMessage("Создание резервной копии...");
        progress.setCancelable(false);
        progress.show();

        BackupManager backupManager = new BackupManager(requireContext());
        backupManager.uploadBackup(new BackupManager.BackupCallback() {
            @Override
            public void onSuccess() {
                requireActivity().runOnUiThread(() -> {
                    progress.dismiss();
                    showToast("Резервная копия сохранена в облаке!");
                });
            }

            @Override
            public void onFailure(Exception e) {
                requireActivity().runOnUiThread(() -> {
                    progress.dismiss();
                    showToast("Ошибка: " + e.getMessage());
                });
            }
        });
    }

    // ---------- Восстановление ----------

    private void confirmRestore() {
        if (mAuth.getCurrentUser() == null) {
            showAuthDialog(false);
            return;
        }

        new AlertDialog.Builder(getContext())
                .setTitle("Восстановление данных")
                .setMessage("Все текущие данные будут заменены. Продолжить?")
                .setPositiveButton("Восстановить", (dialog, which) -> performRestore())
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void performRestore() {
        ProgressDialog progress = new ProgressDialog(getContext());
        progress.setMessage("Восстановление данных...");
        progress.setCancelable(false);
        progress.show();

        BackupManager backupManager = new BackupManager(requireContext());
        backupManager.downloadAndRestoreBackup(new BackupManager.BackupCallback() {
            @Override
            public void onSuccess() {
                requireActivity().runOnUiThread(() -> {
                    progress.dismiss();
                    Toast.makeText(getContext(), "Данные восстановлены. Перезапустите приложение.", Toast.LENGTH_LONG).show();
                    Intent intent = requireActivity().getBaseContext().getPackageManager()
                            .getLaunchIntentForPackage(requireActivity().getBaseContext().getPackageName());
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        startActivity(intent);
                        requireActivity().finish();
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                requireActivity().runOnUiThread(() -> {
                    progress.dismiss();
                    Toast.makeText(getContext(), "Ошибка восстановления: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    // ---------- Прочие методы ----------

    private void openNotes() {
        NotesFragment notesFragment = new NotesFragment();
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, notesFragment)
                .addToBackStack("more_to_notes")
                .commit();
    }

    private void openPinSetup() {
        PinSetupDialog pinDialog = new PinSetupDialog();
        pinDialog.setOnPinSetListener(success -> {
            if (success) showToast("Настройки PIN-кода обновлены");
        });
        pinDialog.show(getParentFragmentManager(), "pin_setup_dialog");
    }

    private void loadSettings() {
        new Thread(() -> {
            try {
                AppSettings settings = repository.getSettings();
                if (settings != null && getActivity() != null) {
                    requireActivity().runOnUiThread(() -> {
                        switchBackup.setChecked(settings.isBackupEnabled());
                        Log.d(TAG, "Switch state loaded: " + settings.isBackupEnabled());
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading settings", e);
            }
        }).start();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}