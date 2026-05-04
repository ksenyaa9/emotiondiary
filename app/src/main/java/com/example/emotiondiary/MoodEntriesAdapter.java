package com.example.emotiondiary;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.util.List;

import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.utils.Dialogs;

public class MoodEntriesAdapter extends RecyclerView.Adapter<MoodEntriesAdapter.ViewHolder> {

    private List<MoodEntry> moodEntries;
    private OnMoodEntryClickListener listener;

    public interface OnMoodEntryClickListener {
        void onMoodEntryClick(MoodEntry moodEntry);
        void onMoodEntryDelete(MoodEntry moodEntry);
    }

    public MoodEntriesAdapter(List<MoodEntry> moodEntries, OnMoodEntryClickListener listener) {
        this.moodEntries = moodEntries;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mood_entry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MoodEntry entry = moodEntries.get(position);

        if (entry == null) return;

        // Форматируем дату
        String[] months = {"ЯНВАРЯ", "ФЕВРАЛЯ", "МАРТА", "АПРЕЛЯ", "МАЯ", "ИЮНЯ",
                "ИЮЛЯ", "АВГУСТА", "СЕНТЯБРЯ", "ОКТЯБРЯ", "НОЯБРЯ", "ДЕКАБРЯ"};
        String date = entry.getDay() + " " + months[entry.getMonth()];
        holder.dateText.setText(date);

        // Устанавливаем заголовок и описание
        holder.titleText.setText(entry.getTitle() != null ? entry.getTitle() : "Без названия");
        holder.descriptionText.setText(entry.getDescription() != null ? entry.getDescription() : "Без описания");

        // Устанавливаем иконку настроения
        int moodIconRes = getMoodIconResource(entry.getMoodType());
        if (moodIconRes != 0) {
            holder.moodIcon.setImageResource(moodIconRes);
            holder.moodIcon.setVisibility(View.VISIBLE);
        } else {
            holder.moodIcon.setVisibility(View.GONE);
        }

        // Отображаем первое фото, если есть
        List<String> imagePaths = entry.getImagePaths();
        if (imagePaths != null && !imagePaths.isEmpty()) {
            String firstPath = imagePaths.get(0);
            File imgFile = new File(firstPath);
            if (imgFile.exists()) {
                holder.thumbnailImage.setVisibility(View.VISIBLE);
                holder.thumbnailImage.setImageURI(Uri.fromFile(imgFile));
            } else {
                holder.thumbnailImage.setVisibility(View.GONE);
            }
        } else {
            holder.thumbnailImage.setVisibility(View.GONE);
        }

        // Обработчик клика - для редактирования
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMoodEntryClick(entry);
            }
        });

        // Долгое нажатие для удаления
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                Dialogs.showConfirmDialog(
                        holder.itemView.getContext(),
                        "Удаление записи",
                        "Вы точно хотите удалить запись настроения за " +
                                entry.getDay() + "." + (entry.getMonth() + 1) + "." + entry.getYear() + "?",
                        new Dialogs.OnConfirmListener() {
                            @Override
                            public void onConfirm() {
                                listener.onMoodEntryDelete(entry);
                            }

                            @Override
                            public void onCancel() {
                                // Ничего не делаем
                            }
                        }
                );
                return true;
            }
            return false;
        });
    }

    private int getMoodIconResource(String moodType) {
        if (moodType == null) return 0;

        switch (moodType) {
            case "excellent": return R.drawable.great;
            case "good": return R.drawable.good;
            case "normal": return R.drawable.normal;
            case "bad": return R.drawable.bad;
            case "terrible": return R.drawable.terribly;
            default: return 0;
        }
    }

    @Override
    public int getItemCount() {
        return moodEntries.size();
    }

    public void setMoodEntries(List<MoodEntry> moodEntries) {
        this.moodEntries = moodEntries;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView dateText, titleText, descriptionText;
        ImageView moodIcon, thumbnailImage;   // добавлено поле

        ViewHolder(View itemView) {
            super(itemView);
            dateText = itemView.findViewById(R.id.date_text);
            titleText = itemView.findViewById(R.id.title_text);
            descriptionText = itemView.findViewById(R.id.description_text);
            moodIcon = itemView.findViewById(R.id.mood_icon);
            thumbnailImage = itemView.findViewById(R.id.thumbnail_image);
        }
    }
}