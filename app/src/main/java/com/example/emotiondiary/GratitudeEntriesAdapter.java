package com.example.emotiondiary;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Locale;

import com.example.emotiondiary.entities.GratitudeEntry;
import com.example.emotiondiary.utils.Dialogs;

public class GratitudeEntriesAdapter extends RecyclerView.Adapter<GratitudeEntriesAdapter.ViewHolder> {

    private List<GratitudeEntry> gratitudeEntries;
    private OnGratitudeEntryClickListener listener;

    public interface OnGratitudeEntryClickListener {
        void onGratitudeEntryClick(int gratitudeId);
        void onGratitudeEntryDelete(int gratitudeId);
    }

    public GratitudeEntriesAdapter(List<GratitudeEntry> gratitudeEntries, OnGratitudeEntryClickListener listener) {
        this.gratitudeEntries = gratitudeEntries;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_gratitude_entry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        GratitudeEntry entry = gratitudeEntries.get(position);
        if (entry == null) return;

        // Форматируем дату и время
        String dateTime = formatDateTime(entry);
        holder.gratitudeDate.setText(dateTime);

        // Устанавливаем текст благодарности (берем из первого вопроса)
        String gratitudeText = entry.getQuestion1();
        if (gratitudeText == null || gratitudeText.isEmpty()) {
            // Если первый вопрос пустой, пробуем взять текст из других вопросов
            gratitudeText = getFirstNonEmptyQuestion(entry);
        }
        holder.gratitudeText.setText(gratitudeText != null ? gratitudeText : "Без текста");

        // Обработка клика на элементе
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGratitudeEntryClick(entry.getId());
            }
        });

        // Обработка клика на кнопке удаления
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                Dialogs.showConfirmDialog(
                        holder.itemView.getContext(),
                        "Удаление записи",
                        "Вы точно хотите удалить эту запись благодарности?",
                        new Dialogs.OnConfirmListener() {
                            @Override
                            public void onConfirm() {
                                listener.onGratitudeEntryDelete(entry.getId());
                            }

                            @Override
                            public void onCancel() {
                                // Ничего не делаем, пользователь отменил удаление
                            }
                        }
                );
            }
        });
    }

    private String formatDateTime(GratitudeEntry entry) {
        try {
            String[] months = {"ЯНВАРЯ", "ФЕВРАЛЯ", "МАРТА", "АПРЕЛЯ", "МАЯ", "ИЮНЯ",
                    "ИЮЛЯ", "АВГУСТА", "СЕНТЯБРЯ", "ОКТЯБРЯ", "НОЯБРЯ", "ДЕКАБРЯ"};

            String monthStr = months[entry.getMonth()];
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            String timeStr = timeFormat.format(entry.getCreatedAt());

            return entry.getDay() + " " + monthStr + " " + entry.getYear() + ", " + timeStr;
        } catch (Exception e) {
            return "Дата не указана";
        }
    }

    private String getFirstNonEmptyQuestion(GratitudeEntry entry) {
        if (entry.getQuestion1() != null && !entry.getQuestion1().isEmpty()) return entry.getQuestion1();
        if (entry.getQuestion2() != null && !entry.getQuestion2().isEmpty()) return entry.getQuestion2();
        if (entry.getQuestion3() != null && !entry.getQuestion3().isEmpty()) return entry.getQuestion3();
        if (entry.getQuestion4() != null && !entry.getQuestion4().isEmpty()) return entry.getQuestion4();
        if (entry.getQuestion5() != null && !entry.getQuestion5().isEmpty()) return entry.getQuestion5();
        if (entry.getQuestion6() != null && !entry.getQuestion6().isEmpty()) return entry.getQuestion6();
        return null;
    }

    @Override
    public int getItemCount() {
        return gratitudeEntries.size();
    }

    public void setGratitudeEntries(List<GratitudeEntry> gratitudeEntries) {
        this.gratitudeEntries = gratitudeEntries;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView gratitudeDate, gratitudeText;
        ImageButton btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            gratitudeDate = itemView.findViewById(R.id.gratitude_date);
            gratitudeText = itemView.findViewById(R.id.gratitude_text);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}