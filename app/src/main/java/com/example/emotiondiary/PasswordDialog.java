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

public class PasswordDialog extends DialogFragment {

    private static final String TAG = "PasswordDialog";

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());

            // Используем простой макет вместо кастомного
            builder.setTitle("Настройка PIN-кода")
                    .setMessage("Функция находится в разработке")
                    .setPositiveButton("OK", (dialog, id) -> dismiss());

            return builder.create();

        } catch (Exception e) {
            Log.e(TAG, "Error creating PasswordDialog: " + e.getMessage(), e);

            // Fallback - простейший диалог
            return new AlertDialog.Builder(getActivity())
                    .setTitle("PIN-код")
                    .setMessage("Функция в разработке")
                    .setPositiveButton("OK", null)
                    .create();
        }
    }
}