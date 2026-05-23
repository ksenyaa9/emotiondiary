package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import android.util.Log;

import com.example.emotiondiary.entities.MoodEntry;

public class CalendarFragment extends Fragment {

    private RecyclerView calendarRecycler;
    private TextView monthLabel;
    private ImageButton prevMonthButton;
    private ImageButton nextMonthButton;
    private Calendar calendar;
    private CalendarAdapter calendarAdapter;

    private RecyclerView entriesRecycler;
    private MoodEntriesAdapter entriesAdapter;
    private List<MoodEntry> moodEntries = new ArrayList<>();
    private TextView entriesTitle;
    private TextView emptyStateText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_calendar, container, false);

        calendarRecycler = view.findViewById(R.id.calendarRecycler);
        GridLayoutManager layoutManager = new GridLayoutManager(getContext(), 7);
        calendarRecycler.setLayoutManager(layoutManager);

        monthLabel = view.findViewById(R.id.month_label);
        prevMonthButton = view.findViewById(R.id.button_prev_month);
        nextMonthButton = view.findViewById(R.id.button_next_month);

        entriesRecycler = view.findViewById(R.id.entries_recycler);
        entriesTitle = view.findViewById(R.id.entries_title);
        emptyStateText = view.findViewById(R.id.empty_state_text);

        entriesRecycler.setLayoutManager(new LinearLayoutManager(getContext()));

        entriesAdapter = new MoodEntriesAdapter(moodEntries, new MoodEntriesAdapter.OnMoodEntryClickListener() {
            @Override
            public void onMoodEntryClick(MoodEntry moodEntry) {
                openMoodDetailForEdit(moodEntry);
            }

            @Override
            public void onMoodEntryDelete(MoodEntry moodEntry) {
                deleteMoodEntry(moodEntry);
            }
        });
        entriesRecycler.setAdapter(entriesAdapter);
        entriesRecycler.setNestedScrollingEnabled(false);

        calendar = Calendar.getInstance();
        checkArgumentsForMonth();

        List<CalendarDay> days = generateDaysForMonth(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH));
        calendarAdapter = new CalendarAdapter(requireContext(), days, new CalendarAdapter.OnDayClickListener() {
            @Override
            public void onDayClick(CalendarDay day) {
                // ★ ЗАПРЕТ НА БУДУЩИЕ ДАТЫ
                if (isFutureDate(day.getDay(), day.getMonth(), day.getYear())) {
                    Toast.makeText(getContext(), "Нельзя создавать записи на будущие даты", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!day.isCurrentMonth()) {
                    calendar.set(Calendar.YEAR, day.getYear());
                    calendar.set(Calendar.MONTH, day.getMonth());
                    updateMonthLabelAndCalendar();
                } else {
                    openDayDetailFragment(day);
                }
            }
        });
        calendarRecycler.setAdapter(calendarAdapter);

        updateMonthLabelAndCalendar();

        prevMonthButton.setOnClickListener(v -> {
            calendar.add(Calendar.MONTH, -1);
            updateMonthLabelAndCalendar();
        });

        nextMonthButton.setOnClickListener(v -> {
            calendar.add(Calendar.MONTH, 1);
            updateMonthLabelAndCalendar();
        });

        return view;
    }

    // ★ Проверка на будущую дату
    private boolean isFutureDate(int day, int month, int year) {
        Calendar today = Calendar.getInstance();
        Calendar selected = Calendar.getInstance();
        selected.set(year, month, day);
        selected.set(Calendar.HOUR_OF_DAY, 0);
        selected.set(Calendar.MINUTE, 0);
        selected.set(Calendar.SECOND, 0);
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        return selected.after(today);
    }

    private void checkArgumentsForMonth() {
        Bundle args = getArguments();
        if (args != null) {
            int selectedYear = args.getInt("selected_year", -1);
            int selectedMonth = args.getInt("selected_month", -1);
            if (selectedYear != -1 && selectedMonth != -1) {
                calendar.set(Calendar.YEAR, selectedYear);
                calendar.set(Calendar.MONTH, selectedMonth);
                Log.d("CalendarFragment", "Set calendar to: " + selectedYear + "-" + (selectedMonth + 1));
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateMonthLabelAndCalendar();
    }

    private void openDayDetailFragment(CalendarDay day) {
        try {
            DayDetailFragment fragment = DayDetailFragment.newInstance(day.getDay(), day.getMonth(), day.getYear());
            if (getParentFragmentManager() != null) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("day_detail")
                        .commit();
            }
        } catch (Exception e) {
            Log.e("CalendarFragment", "Error opening day detail: " + e.getMessage());
        }
    }

    private void openMoodDetailForEdit(MoodEntry moodEntry) {
        try {
            MoodDetailFragment fragment = MoodDetailFragment.newInstanceForEdit(
                    moodEntry.getId(), moodEntry.getDay(), moodEntry.getMonth(),
                    moodEntry.getYear(), moodEntry.getMoodType(), "calendar");
            if (getParentFragmentManager() != null) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("edit_mood_detail")
                        .commit();
            }
        } catch (Exception e) {
            Log.e("CalendarFragment", "Error opening mood detail for edit: " + e.getMessage());
        }
    }

    private void deleteMoodEntry(MoodEntry moodEntry) {
        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();
                app.getRepository().deleteMoodByDate(moodEntry.getDay(), moodEntry.getMonth(), moodEntry.getYear());
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Запись настроения удалена", Toast.LENGTH_SHORT).show();
                        updateMonthLabelAndCalendar();
                    });
                }
            } catch (Exception e) {
                Log.e("CalendarFragment", "Error deleting mood entry: " + e.getMessage());
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private void updateMonthLabelAndCalendar() {
        String[] months = {"Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
                "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"};
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        monthLabel.setText(months[month] + " " + year);
        List<CalendarDay> newDays = generateDaysForMonth(year, month);
        calendarAdapter.setDays(newDays);
        updateMoodEntriesList();
    }

    private void updateMoodEntriesList() {
        if (getContext() == null) return;
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        Log.d("CalendarFragment", "Loading entries for: " + year + "-" + (month + 1));

        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) getContext().getApplicationContext();
                List<MoodEntry> entries = app.getRepository().getMoodsByMonth(year, month);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        moodEntries.clear();
                        if (entries != null) moodEntries.addAll(entries);
                        entriesAdapter.notifyDataSetChanged();

                        String[] months = {"январь", "февраль", "март", "апрель", "май", "июнь",
                                "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь"};
                        if (entriesTitle != null) entriesTitle.setText("Записи за " + months[month] + " " + year);
                        boolean hasEntries = entries != null && !entries.isEmpty();
                        if (emptyStateText != null) emptyStateText.setVisibility(hasEntries ? View.GONE : View.VISIBLE);
                        if (entriesRecycler != null) entriesRecycler.setVisibility(hasEntries ? View.VISIBLE : View.GONE);
                        calendarAdapter.notifyDataSetChanged();
                    });
                }
            } catch (Exception e) {
                Log.e("CalendarFragment", "Error loading mood entries: " + e.getMessage(), e);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        moodEntries.clear();
                        entriesAdapter.notifyDataSetChanged();
                        if (emptyStateText != null) emptyStateText.setVisibility(View.VISIBLE);
                        if (entriesRecycler != null) entriesRecycler.setVisibility(View.GONE);
                    });
                }
            }
        }).start();
    }

    private List<CalendarDay> generateDaysForMonth(int year, int month) {
        List<CalendarDay> days = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int dayOfWeekOffset = (firstDayOfWeek + 5) % 7;

        Calendar prevMonthCal = (Calendar) cal.clone();
        prevMonthCal.add(Calendar.MONTH, -1);
        int prevMonthDays = prevMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = dayOfWeekOffset - 1; i >= 0; i--) {
            int day = prevMonthDays - i;
            days.add(new CalendarDay(day, prevMonthCal.get(Calendar.MONTH), prevMonthCal.get(Calendar.YEAR), false));
        }

        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int day = 1; day <= maxDay; day++) {
            days.add(new CalendarDay(day, month, year, true));
        }

        int totalCells = days.size();
        int remainingCells = (totalCells % 7 == 0) ? 0 : 7 - (totalCells % 7);
        Calendar nextMonthCal = (Calendar) cal.clone();
        nextMonthCal.add(Calendar.MONTH, 1);
        for (int day = 1; day <= remainingCells; day++) {
            days.add(new CalendarDay(day, nextMonthCal.get(Calendar.MONTH), nextMonthCal.get(Calendar.YEAR), false));
        }
        return days;
    }

    public static class CalendarDay {
        private int day, month, year;
        private boolean isCurrentMonth;
        public CalendarDay(int day, int month, int year, boolean isCurrentMonth) {
            this.day = day; this.month = month; this.year = year; this.isCurrentMonth = isCurrentMonth;
        }
        public int getDay() { return day; }
        public int getMonth() { return month; }
        public int getYear() { return year; }
        public boolean isCurrentMonth() { return isCurrentMonth; }
        @Override public String toString() { return String.valueOf(day); }
    }
}