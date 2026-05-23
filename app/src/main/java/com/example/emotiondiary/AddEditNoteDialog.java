package com.example.emotiondiary;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.example.emotiondiary.entities.Note;
import com.example.emotiondiary.repository.AppRepository;

public class AddEditNoteDialog extends DialogFragment {
    private Note note;
    private OnNoteSavedListener listener;
    private EditText etTitle, etContent;

    public interface OnNoteSavedListener {
        void onNoteSaved();
    }

    public AddEditNoteDialog(Note note, OnNoteSavedListener listener) {
        this.note = note;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_edit_note, null);
        etTitle = view.findViewById(R.id.edit_note_title);
        etContent = view.findViewById(R.id.edit_note_content);

        if (note != null) {
            etTitle.setText(note.getTitle());
            etContent.setText(note.getContent());
            builder.setTitle("Редактировать заметку");
        } else {
            builder.setTitle("Новая заметка");
        }

        builder.setView(view)
                .setPositiveButton("Сохранить", (dialog, which) -> saveNote())
                .setNegativeButton("Отмена", null);
        return builder.create();
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        if (title.isEmpty()) {
            Toast.makeText(getContext(), "Введите заголовок", Toast.LENGTH_SHORT).show();
            return;
        }
        new Thread(() -> {
            MainApplication app = (MainApplication) requireContext().getApplicationContext();
            AppRepository repo = app.getRepository();
            if (note == null) {
                note = new Note(title, content);
                repo.insertNote(note);
            } else {
                note.setTitle(title);
                note.setContent(content);
                repo.updateNote(note);
            }
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (listener != null) listener.onNoteSaved();
                    dismiss();
                });
            }
        }).start();
    }
}