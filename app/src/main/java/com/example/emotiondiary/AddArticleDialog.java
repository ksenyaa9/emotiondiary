package com.example.emotiondiary;

import android.app.AlertDialog;
import android.app.Dialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.example.emotiondiary.entities.Article;
import com.google.android.material.textfield.TextInputEditText;

public class AddArticleDialog extends DialogFragment {

    public interface OnArticleAddedListener {
        void onArticleAdded(Article article);
    }

    private OnArticleAddedListener listener;
    private ImageView articleImage;
    private TextInputEditText editTitle, editContent, editHashtags;
    private Uri imageUri;
    private String selectedCategory = "Психология";

    public AddArticleDialog(OnArticleAddedListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_add_article, null);

        initViews(view);
        setupClickListeners(view);

        builder.setView(view)
                .setTitle("Добавить статью")
                .setPositiveButton("Сохранить", (dialog, id) -> saveArticle())
                .setNegativeButton("Отмена", (dialog, id) -> dismiss());

        return builder.create();
    }

    private void initViews(View view) {
        articleImage = view.findViewById(R.id.article_image);
        editTitle = view.findViewById(R.id.edit_title);
        editContent = view.findViewById(R.id.edit_content);
        editHashtags = view.findViewById(R.id.edit_hashtags);
    }

    private void setupClickListeners(View view) {
        articleImage.setOnClickListener(v -> selectImage());

        // Кнопка выбора категории
        view.findViewById(R.id.btn_select_category).setOnClickListener(v -> showCategoryDialog());
    }

    private void selectImage() {
        // TODO: Реализовать выбор изображения из галереи
        Toast.makeText(getContext(), "Выбор изображения будет реализован позже", Toast.LENGTH_SHORT).show();
    }

    private void showCategoryDialog() {
        String[] categories = {"Психология", "Саморазвитие", "Мотивация", "Здоровье", "Отношения"};

        new AlertDialog.Builder(getContext())
                .setTitle("Выберите категорию")
                .setItems(categories, (dialog, which) -> {
                    selectedCategory = categories[which];
                    // Можно показать выбранную категорию где-то в интерфейсе
                    Toast.makeText(getContext(), "Категория: " + selectedCategory, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void saveArticle() {
        String title = editTitle.getText().toString().trim();
        String content = editContent.getText().toString().trim();
        String hashtags = editHashtags.getText().toString().trim();

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(getContext(), "Заполните заголовок и содержание", Toast.LENGTH_SHORT).show();
            return;
        }

        // Создаем статью
        Article article = new Article(
                title,
                content,
                selectedCategory,
                calculateReadTime(content), // Автоматический расчет времени чтения
                imageUri != null ? imageUri.toString() : null
        );

        if (listener != null) {
            listener.onArticleAdded(article);
        }

        dismiss();
    }

    private int calculateReadTime(String content) {
        // Примерный расчет: 200 слов в минуту, в среднем 5 символов на слово
        int wordCount = content.split("\\s+").length;
        return Math.max(1, wordCount / 200);
    }
}