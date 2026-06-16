package com.example.emotiondiary;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.emotiondiary.backup.BackupManager;
import com.example.emotiondiary.entities.AppSettings;
import com.example.emotiondiary.repository.AppRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MoreFragment extends Fragment {

    private Switch switchBackup;
    private AppRepository repository;
    private LinearLayout notesLayout;
    private LinearLayout passwordLayout;
    private LinearLayout layoutBackupCreate;
    private LinearLayout layoutBackupRestore;

    private FirebaseAuth mAuth;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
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
        switchBackup.setOnCheckedChangeListener((buttonView, isChecked) -> handleBackupSetting(isChecked));
        layoutBackupCreate.setOnClickListener(v -> checkAuthAndPerformBackup());
        layoutBackupRestore.setOnClickListener(v -> confirmRestore());
    }

    private void confirmRestore() {
        if (mAuth.getCurrentUser() == null) {
            showAuthDialogForRestore();
        } else {
            new AlertDialog.Builder(getContext())
                    .setTitle("Восстановление данных")
                    .setMessage("Все текущие данные будут заменены. Продолжить?")
                    .setPositiveButton("Восстановить", (dialog, which) -> performRestore())
                    .setNegativeButton("Отмена", null)
                    .show();
        }
    }

    private void checkAuthAndPerformBackup() {
        if (mAuth.getCurrentUser() != null) {
            performBackup();
        } else {
            showAuthDialog();
        }
    }

    private void showAuthDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Облачное резервное копирование");
        builder.setMessage("Для сохранения резервной копии необходимо войти или зарегистрироваться.");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_auth, null);
        EditText etEmail = dialogView.findViewById(R.id.et_auth_email);
        EditText etPassword = dialogView.findViewById(R.id.et_auth_password);
        builder.setView(dialogView);

        builder.setPositiveButton("Продолжить", (dialog, which) -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                Toast.makeText(getContext(), "Заполните оба поля", Toast.LENGTH_SHORT).show();
                return;
            }
            signInOrRegister(email, password);
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    private void showAuthDialogForRestore() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Вход в аккаунт");
        builder.setMessage("Для восстановления данных войдите в аккаунт, использованный для бэкапа.");

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_auth, null);
        EditText etEmail = dialogView.findViewById(R.id.et_auth_email);
        EditText etPassword = dialogView.findViewById(R.id.et_auth_password);
        builder.setView(dialogView);

        builder.setPositiveButton("Войти", (dialog, which) -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
                Toast.makeText(getContext(), "Заполните оба поля", Toast.LENGTH_SHORT).show();
                return;
            }
            signInAndRestore(email, password);
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    private void signInOrRegister(String email, String password) {
        ProgressDialog progress = new ProgressDialog(getContext());
        progress.setMessage("Подключение...");
        progress.setCancelable(false);
        progress.show();

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        progress.dismiss();
                        Toast.makeText(getContext(), "Вход выполнен", Toast.LENGTH_SHORT).show();
                        performBackup();
                    } else {
                        mAuth.createUserWithEmailAndPassword(email, password)
                                .addOnCompleteListener(taskReg -> {
                                    progress.dismiss();
                                    if (taskReg.isSuccessful()) {
                                        Toast.makeText(getContext(), "Аккаунт создан", Toast.LENGTH_SHORT).show();
                                        performBackup();
                                    } else {
                                        Toast.makeText(getContext(), "Ошибка: " + taskReg.getException().getMessage(),
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                    }
                });
    }

    private void signInAndRestore(String email, String password) {
        ProgressDialog progress = new ProgressDialog(getContext());
        progress.setMessage("Вход...");
        progress.show();

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    progress.dismiss();
                    if (task.isSuccessful()) {
                        performRestore();
                    } else {
                        Toast.makeText(getContext(), "Неверный email или пароль", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void performBackup() {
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
                    Toast.makeText(getContext(), "Резервная копия сохранена", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onFailure(Exception e) {
                requireActivity().runOnUiThread(() -> {
                    progress.dismiss();
                    Toast.makeText(getContext(), "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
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
                    Toast.makeText(getContext(), "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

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

    private void handleBackupSetting(boolean isEnabled) {
        new Thread(() -> {
            AppSettings settings = repository.getSettings();
            if (settings != null) {
                settings.setBackupEnabled(isEnabled);
                repository.updateSettings(settings);
                requireActivity().runOnUiThread(() -> {
                    if (isEnabled) showToast("Автоматическое резервное копирование включено");
                    else showToast("Автоматическое резервное копирование отключено");
                });
            }
        }).start();
    }

    private void loadSettings() {
        new Thread(() -> {
            AppSettings settings = repository.getSettings();
            if (settings != null && getActivity() != null) {
                getActivity().runOnUiThread(() -> switchBackup.setChecked(settings.isBackupEnabled()));
            }
        }).start();
    }

    private void showToast(String msg) {
        if (getContext() != null) Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
    }
}