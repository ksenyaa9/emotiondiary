package com.example.emotiondiary;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import com.example.emotiondiary.repository.AppRepository;
import com.example.emotiondiary.entities.AppSettings;

public class PinSetupDialog extends DialogFragment {

    private EditText currentPinEditText;
    private EditText newPinEditText;
    private EditText confirmPinEditText;
    private Button submitButton;
    private Button disableButton;
    private LinearLayout currentPinLayout;
    private TextView titleTextView;
    private TextView messageTextView;

    private AppRepository repository;
    private boolean isChangingPassword = false;
    private OnPinSetListener listener;

    public interface OnPinSetListener {
        void onPinSet(boolean success);
    }

    public void setOnPinSetListener(OnPinSetListener listener) {
        this.listener = listener;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_pin_setup, container, false);

        initViews(view);
        setupViews();
        loadSettings();

        return view;
    }

    private void initViews(View view) {
        titleTextView = view.findViewById(R.id.titleTextView);
        messageTextView = view.findViewById(R.id.messageTextView);
        currentPinLayout = view.findViewById(R.id.currentPinLayout);
        currentPinEditText = view.findViewById(R.id.currentPinEditText);
        newPinEditText = view.findViewById(R.id.newPinEditText);
        confirmPinEditText = view.findViewById(R.id.confirmPinEditText);
        submitButton = view.findViewById(R.id.submitButton);
        disableButton = view.findViewById(R.id.disableButton);

        if (getActivity() != null) {
            MainApplication app = (MainApplication) getActivity().getApplicationContext();
            repository = app.getRepository();
        }
    }

    private void setupViews() {
        // Настройка TextWatcher для всех полей для активации кнопки
        TextWatcher textWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateSubmitButtonState();
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Автоматический переход к следующему полю при вводе 4 цифр
                if (s.length() == 4) {
                    if (currentPinEditText.isFocused() && currentPinEditText.getVisibility() == View.VISIBLE) {
                        newPinEditText.requestFocus();
                    } else if (newPinEditText.isFocused()) {
                        confirmPinEditText.requestFocus();
                    }
                }
            }
        };

        currentPinEditText.addTextChangedListener(textWatcher);
        newPinEditText.addTextChangedListener(textWatcher);
        confirmPinEditText.addTextChangedListener(textWatcher);

        submitButton.setOnClickListener(v -> handlePinSetup());

        disableButton.setOnClickListener(v -> showDisablePinDialog());

        // Скрываем клавиатуру при касании фона
        View rootView = getView();
        if (rootView != null) {
            rootView.setOnClickListener(v -> {
                if (getActivity() != null) {
                    View focusedView = getActivity().getCurrentFocus();
                    if (focusedView != null) {
                        focusedView.clearFocus();
                    }
                }
            });
        }

        // Изначально кнопка неактивна
        submitButton.setEnabled(false);
        updateSubmitButtonState();
    }

    private void updateSubmitButtonState() {
        String newPin = newPinEditText.getText().toString();
        String confirmPin = confirmPinEditText.getText().toString();

        boolean isValid = true;

        if (isChangingPassword) {
            String currentPin = currentPinEditText.getText().toString();
            isValid = currentPin.length() == 4;
        }

        isValid = isValid &&
                newPin.length() == 4 &&
                confirmPin.length() == 4 &&
                newPin.equals(confirmPin);

        submitButton.setEnabled(isValid);

        // Меняем текст кнопки в зависимости от режима
        if (isChangingPassword) {
            submitButton.setText("Изменить PIN");
        } else {
            submitButton.setText("Установить PIN");
        }
    }

    private void loadSettings() {
        if (repository != null) {
            new Thread(() -> {
                AppSettings settings = repository.getSettings();
                if (settings != null && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (settings.isPasswordEnabled() && settings.getPassword() != null && !settings.getPassword().isEmpty()) {
                            // Режим изменения PIN-кода
                            isChangingPassword = true;
                            titleTextView.setText("Изменить PIN-код");
                            messageTextView.setText("Введите текущий PIN-код и новый PIN-код");
                            currentPinLayout.setVisibility(View.VISIBLE);
                            disableButton.setVisibility(View.VISIBLE);
                            currentPinEditText.requestFocus();
                        } else {
                            // Режим установки нового PIN-кода
                            isChangingPassword = false;
                            titleTextView.setText("Установить PIN-код");
                            messageTextView.setText("Введите новый 4-значный PIN-код");
                            currentPinLayout.setVisibility(View.GONE);
                            disableButton.setVisibility(View.GONE);
                            newPinEditText.requestFocus();
                        }
                        updateSubmitButtonState();
                    });
                }
            }).start();
        }
    }

    private void handlePinSetup() {
        String newPin = newPinEditText.getText().toString();
        String confirmPin = confirmPinEditText.getText().toString();

        if (!isValidPin(newPin)) {
            showToast("PIN-код должен содержать 4 цифры");
            return;
        }

        if (!newPin.equals(confirmPin)) {
            showToast("PIN-коды не совпадают");
            return;
        }

        if (isChangingPassword) {
            String currentPin = currentPinEditText.getText().toString();
            if (currentPin.length() != 4) {
                showToast("Введите текущий PIN-код");
                return;
            }
            verifyAndUpdatePin(currentPin, newPin);
        } else {
            setNewPin(newPin);
        }
    }

    private void verifyAndUpdatePin(String currentPin, String newPin) {
        new Thread(() -> {
            try {
                AppSettings settings = repository.getSettings();
                if (settings != null && settings.getPassword() != null) {
                    if (settings.getPassword().equals(currentPin)) {
                        updatePinInSettings(settings, newPin);
                    } else {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    showToast("Неверный текущий PIN-код"));
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            showToast("Ошибка: " + e.getMessage()));
                }
            }
        }).start();
    }

    private void setNewPin(String newPin) {
        new Thread(() -> {
            try {
                AppSettings settings = repository.getSettings();
                if (settings == null) {
                    settings = new AppSettings();
                }
                updatePinInSettings(settings, newPin);
            } catch (Exception e) {
                e.printStackTrace();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            showToast("Ошибка: " + e.getMessage()));
                }
            }
        }).start();
    }

    private void updatePinInSettings(AppSettings settings, String newPin) {
        settings.setPassword(newPin);
        settings.setPasswordEnabled(!newPin.isEmpty());

        repository.updateSettings(settings);

        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                String message = newPin.isEmpty() ?
                        "PIN-код отключен" :
                        "PIN-код " + (isChangingPassword ? "изменен" : "установлен");
                showToast(message);

                if (listener != null) {
                    listener.onPinSet(true);
                }
                dismiss();
            });
        }
    }

    private void showDisablePinDialog() {
        // Простой диалог для отключения PIN-кода
        if (getActivity() != null) {
            new androidx.appcompat.app.AlertDialog.Builder(getActivity())
                    .setTitle("Отключить PIN-код")
                    .setMessage("Вы уверены, что хотите отключить PIN-код?")
                    .setPositiveButton("Отключить", (dialog, which) -> {
                        disablePin();
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        }
    }

    private void disablePin() {
        new Thread(() -> {
            try {
                AppSettings settings = repository.getSettings();
                if (settings != null) {
                    settings.setPassword("");
                    settings.setPasswordEnabled(false);
                    repository.updateSettings(settings);

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            showToast("PIN-код отключен");
                            if (listener != null) {
                                listener.onPinSet(true);
                            }
                            dismiss();
                        });
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            showToast("Ошибка отключения PIN-кода"));
                }
            }
        }).start();
    }

    private boolean isValidPin(String pin) {
        return pin != null && pin.length() == 4 && pin.matches("\\d{4}");
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        return dialog;
    }
}