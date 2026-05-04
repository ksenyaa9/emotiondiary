package com.example.emotiondiary;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import android.util.Log;

import com.example.emotiondiary.entities.MoodEntry;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DayViewHolder> {
    private List<CalendarFragment.CalendarDay> days;
    private OnDayClickListener listener;
    private Context context;

    public interface OnDayClickListener {
        void onDayClick(CalendarFragment.CalendarDay day);
    }

    public void setDays(List<CalendarFragment.CalendarDay> days) {
        this.days = days;
        notifyDataSetChanged();
    }

    public CalendarAdapter(Context context, List<CalendarFragment.CalendarDay> days, OnDayClickListener listener) {
        this.context = context;
        this.days = days;
        this.listener = listener;
        Log.d("CalendarAdapter", "Adapter created with " + days.size() + " days");
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        CalendarFragment.CalendarDay day = days.get(position);

        if (day == null) {
            holder.dayText.setText("");
            holder.dayText.setVisibility(View.INVISIBLE);
            holder.circleView.setVisibility(View.INVISIBLE);
            holder.moodIcon.setVisibility(View.GONE);
        } else {
            holder.dayText.setText(String.valueOf(day.getDay()));
            holder.dayText.setVisibility(View.VISIBLE);

            // Устанавливаем цвет текста в зависимости от месяца
            if (day.isCurrentMonth()) {
                holder.dayText.setTextColor(0xFF151515);
                holder.circleView.setVisibility(View.VISIBLE);
                holder.circleView.setSelected(true);
            } else {
                holder.dayText.setTextColor(0x80151515);
                holder.circleView.setVisibility(View.VISIBLE);
                holder.circleView.setSelected(false);
            }

            // ★ ВАЖНО: Сначала скрываем иконку и показываем круг
            holder.moodIcon.setVisibility(View.GONE);
            holder.circleView.setVisibility(View.VISIBLE);

            // Загружаем и отображаем настроение для этой даты
            loadMoodForDate(holder, day);

            // Устанавливаем обработчик клика
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDayClick(day);
                }
            });
        }
    }

    private void loadMoodForDate(DayViewHolder holder, CalendarFragment.CalendarDay day) {
        if (day.isCurrentMonth() && context != null) {
            new Thread(() -> {
                try {
                    MainApplication app = (MainApplication) context.getApplicationContext();

                    // ★ ПРЯМОЙ ЗАПРОС БЕЗ ПРЕОБРАЗОВАНИЙ
                    MoodEntry moodEntry = app.getRepository().getMoodByDate(
                            day.getDay(),
                            day.getMonth(), // Уже в формате 0-11
                            day.getYear()
                    );

                    Log.d("CalendarAdapter", "Loaded mood for " + day.getDay() + "." +
                            (day.getMonth() + 1) + "." + day.getYear() + ": " +
                            (moodEntry != null ? moodEntry.getMoodType() : "null"));

                    // ★ ВАЖНО: Обновляем UI в главном потоке
                    if (context instanceof android.app.Activity) {
                        ((android.app.Activity) context).runOnUiThread(() -> {
                            updateDayView(holder, moodEntry, day);
                        });
                    }
                } catch (Exception e) {
                    Log.e("CalendarAdapter", "Error loading mood for day " + day.getDay() +
                            " month " + day.getMonth() + " year " + day.getYear() + ": " + e.getMessage());

                    // В случае ошибки показываем круг
                    if (context instanceof android.app.Activity) {
                        ((android.app.Activity) context).runOnUiThread(() -> {
                            holder.moodIcon.setVisibility(View.GONE);
                            holder.circleView.setVisibility(View.VISIBLE);
                        });
                    }
                }
            }).start();
        } else {
            // Для дней не из текущего месяца всегда показываем круг
            holder.moodIcon.setVisibility(View.GONE);
            holder.circleView.setVisibility(View.VISIBLE);
        }
    }

    // ★ НОВЫЙ МЕТОД: Обновление отображения дня
    private void updateDayView(DayViewHolder holder, MoodEntry moodEntry, CalendarFragment.CalendarDay day) {
        if (moodEntry != null && moodEntry.getMoodType() != null) {
            // Есть запись настроения - показываем иконку, скрываем круг
            int moodIconRes = getMoodIconResource(moodEntry.getMoodType());
            if (moodIconRes != 0) {
                holder.moodIcon.setVisibility(View.VISIBLE);
                holder.moodIcon.setImageResource(moodIconRes);
                holder.circleView.setVisibility(View.GONE);
                Log.d("CalendarAdapter", "✓ Showing mood icon for day " + day.getDay() +
                        " (" + moodEntry.getMoodType() + ")");
            } else {
                // Нет подходящей иконки - показываем круг
                holder.moodIcon.setVisibility(View.GONE);
                holder.circleView.setVisibility(View.VISIBLE);
                Log.d("CalendarAdapter", "✗ No icon for mood type: " + moodEntry.getMoodType());
            }
        } else {
            // Нет записи настроения - показываем круг, скрываем иконку
            holder.moodIcon.setVisibility(View.GONE);
            holder.circleView.setVisibility(View.VISIBLE);
            Log.d("CalendarAdapter", "✗ No mood entry for day " + day.getDay());
        }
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
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        View circleView;
        TextView dayText;
        ImageView moodIcon;

        DayViewHolder(View itemView) {
            super(itemView);
            circleView = itemView.findViewById(R.id.circle_view);
            dayText = itemView.findViewById(R.id.day_text);
            moodIcon = itemView.findViewById(R.id.mood_icon);
        }
    }
}