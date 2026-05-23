package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.util.Log;
import androidx.fragment.app.Fragment;

import com.example.emotiondiary.repository.AppRepository;
import com.example.emotiondiary.entities.AppSettings;

public class MoreFragment extends Fragment {

    private static final String TAG = "MoreFragment";

    private Switch switchBackup;
    private AppRepository repository;
    private LinearLayout notesLayout;        // вместо articlesLayout
    private LinearLayout passwordLayout;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView started");

        try {
            View view = inflater.inflate(R.layout.fragment_more, container, false);
            Log.d(TAG, "View inflated successfully");

            initViews(view);
            setupClickListeners(view);
            loadSettings();

            Log.d(TAG, "MoreFragment created successfully");
            return view;

        } catch (Exception e) {
            Log.e(TAG, "Error in onCreateView: " + e.getMessage(), e);
            return createErrorView();
        }
    }

    private void initViews(View view) {
        try {
            notesLayout = view.findViewById(R.id.layout_notes);      // изменён id
            passwordLayout = view.findViewById(R.id.layout_password);
            switchBackup = view.findViewById(R.id.switch_backup);

            if (getActivity() != null) {
                MainApplication app = (MainApplication) getActivity().getApplicationContext();
                repository = app.getRepository();
                Log.d(TAG, "Repository initialized: " + (repository != null));
            }

            Log.d(TAG, "Views initialized successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error initializing views: " + e.getMessage(), e);
        }
    }

    private void setupClickListeners(View view) {
        try {
            // Заметки (вместо статей)
            if (notesLayout != null) {
                notesLayout.setOnClickListener(v -> {
                    try {
                        NotesFragment notesFragment = new NotesFragment();
                        getParentFragmentManager().beginTransaction()
                                .replace(R.id.fragment_container, notesFragment)
                                .addToBackStack("more_to_notes")
                                .commit();
                        Log.d(TAG, "Opened NotesFragment");
                    } catch (Exception e) {
                        Log.e(TAG, "Error opening NotesFragment: " + e.getMessage());
                        showToast("Ошибка открытия заметок");
                    }
                });
            }

            // Пароль (PIN)
            if (passwordLayout != null) {
                passwordLayout.setOnClickListener(v -> {
                    try {
                        PinSetupDialog pinDialog = new PinSetupDialog();
                        pinDialog.setOnPinSetListener(success -> {
                            if (success) {
                                showToast("Настройки PIN-кода обновлены");
                            }
                        });
                        pinDialog.show(getParentFragmentManager(), "pin_setup_dialog");
                    } catch (Exception e) {
                        Log.e(TAG, "Error opening PinSetupDialog: " + e.getMessage());
                        showToast("Ошибка настройки PIN-кода");
                    }
                });
            }

            // Резервное копирование
            if (switchBackup != null) {
                switchBackup.setOnCheckedChangeListener((buttonView, isChecked) -> handleBackupSetting(isChecked));
            }

            Log.d(TAG, "Click listeners setup successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error setting up click listeners: " + e.getMessage(), e);
        }
    }

    private void handleBackupSetting(boolean isEnabled) {
        if (repository != null) {
            new Thread(() -> {
                try {
                    AppSettings settings = repository.getSettings();
                    if (settings != null) {
                        if (isEnabled && (settings.getBackupEmail() == null || settings.getBackupEmail().isEmpty())) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> showBackupEmailDialog(settings));
                            }
                        } else {
                            settings.setBackupEnabled(isEnabled);
                            repository.updateSettings(settings);
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    if (isEnabled) {
                                        showToast("Резервное копирование включено для email: " + settings.getBackupEmail());
                                    } else {
                                        showToast("Резервное копирование отключено");
                                    }
                                });
                            }
                        }
                    } else {
                        Log.e(TAG, "Settings is null");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error handling backup setting: " + e.getMessage(), e);
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> showToast("Ошибка настройки резервного копирования"));
                    }
                }
            }).start();
        } else {
            Log.e(TAG, "Repository is null in handleBackupSetting");
            showToast("Ошибка: репозиторий не доступен");
        }
    }

    private void showBackupEmailDialog(AppSettings settings) {
        try {
            BackupEmailDialog dialog = new BackupEmailDialog(email -> {
                settings.setBackupEmail(email);
                settings.setBackupEnabled(true);
                repository.updateSettings(settings);
                showToast("Резервное копирование включено для email: " + email);
            });
            dialog.show(getParentFragmentManager(), "backup_email_dialog");
        } catch (Exception e) {
            Log.e(TAG, "Error showing backup email dialog: " + e.getMessage(), e);
            showToast("Ошибка открытия диалога email");
        }
    }

    private void loadSettings() {
        if (repository != null) {
            new Thread(() -> {
                try {
                    AppSettings settings = repository.getSettings();
                    if (settings != null && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (switchBackup != null) {
                                switchBackup.setChecked(settings.isBackupEnabled());
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading settings: " + e.getMessage(), e);
                }
            }).start();
        } else {
            Log.e(TAG, "Repository is null in loadSettings");
        }
    }

    private View createErrorView() {
        android.widget.TextView errorView = new android.widget.TextView(getContext());
        errorView.setText("Раздел 'Больше' временно недоступен");
        errorView.setTextSize(16f);
        errorView.setTextColor(android.graphics.Color.BLACK);
        errorView.setPadding(50, 50, 50, 50);
        errorView.setGravity(android.view.Gravity.CENTER);
        return errorView;
    }

    private void showToast(String message) {
        try {
            if (getContext() != null) {
                android.widget.Toast.makeText(getContext(), message, android.widget.Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error showing toast: " + e.getMessage());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "MoreFragment resumed");
    }
}