package com.example.emotiondiary;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import android.util.Log;

public class BackupEmailDialog extends DialogFragment {

    public interface OnEmailSetListener {
        void onEmailSet(String email);
    }

    private OnEmailSetListener listener;
    private static final String TAG = "BackupEmailDialog";

    public BackupEmailDialog(OnEmailSetListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());

            // Используем встроенный макет вместо кастомного
            final EditText input = new EditText(getActivity());
            input.setHint("Введите email");

            builder.setTitle("Резервное копирование")
                    .setMessage("Введите email для резервного копирования:")
                    .setView(input)
                    .setPositiveButton("Сохранить", (dialog, id) -> {
                        String email = input.getText().toString().trim();
                        if (isValidEmail(email) && listener != null) {
                            listener.onEmailSet(email);
                        } else if (listener != null) {
                            // Можно показать ошибку или просто закрыть
                        }
                    })
                    .setNegativeButton("Отмена", (dialog, id) -> dismiss());

            return builder.create();

        } catch (Exception e) {
            Log.e(TAG, "Error creating BackupEmailDialog: " + e.getMessage(), e);

            // Fallback
            return new AlertDialog.Builder(getActivity())
                    .setTitle("Резервное копирование")
                    .setMessage("Функция в разработке")
                    .setPositiveButton("OK", null)
                    .create();
        }
    }

    private boolean isValidEmail(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }
}