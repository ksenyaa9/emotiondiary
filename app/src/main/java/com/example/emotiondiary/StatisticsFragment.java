package com.example.emotiondiary;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import android.util.Log;
import java.util.HashSet;
import java.util.Set;
import android.graphics.drawable.GradientDrawable;

import com.example.emotiondiary.entities.MoodEntry;

public class StatisticsFragment extends Fragment {

    private static final String TAG = "StatisticsFragment";

    private LinearLayout periodSelector;
    private TextView periodTitle;
    private LineChartView lineChart;
    private LinearLayout moodPercentageLayout;
    private TextView emptyState;
    private ImageView arrowLeft, arrowRight;

    private String currentPeriod = "week";
    private Calendar displayDate;
    private MainApplication app;

    // Ресурсы смайликов для среднего настроения
    private int[] moodIconResources = {
            R.drawable.mood_great,     // отлично
            R.drawable.mood_good,      // хорошо
            R.drawable.mood_normal,    // нормально
            R.drawable.mood_bad,       // плохо
            R.drawable.mood_terribly   // ужасно
    };

    // Цвета согласно PDF
    private final int[] moodColors = {
            Color.parseColor("#9DCD99"), // отлично
            Color.parseColor("#F9C74A"), // хорошо
            Color.parseColor("#FFB19A"), // нормально
            Color.parseColor("#FF7B80"), // плохо
            Color.parseColor("#498EBC")  // ужасно
    };

    private final String[] moodTypes = {"excellent", "good", "normal", "bad", "terrible"};
    private final String[] moodLabels = {"Отлично", "Хорошо", "Нормально", "Плохо", "Ужасно"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "onCreateView started");

        try {
            View view = inflater.inflate(R.layout.fragment_statistics, container, false);
            Log.d(TAG, "View inflated successfully");

            initViews(view);

            displayDate = Calendar.getInstance();
            app = (MainApplication) requireContext().getApplicationContext();

            setupPeriodSelector();
            setupArrowListeners();

            updatePeriodTitle();
            loadStatisticsData();

            Log.d(TAG, "onCreateView completed successfully");
            return view;

        } catch (Exception e) {
            Log.e(TAG, "CRITICAL ERROR in onCreateView: " + e.getMessage(), e);
            return createErrorView();
        }
    }

    private void initViews(View view) {
        try {
            periodSelector = view.findViewById(R.id.period_selector);
            periodTitle = view.findViewById(R.id.period_title);
            lineChart = view.findViewById(R.id.line_chart);
            moodPercentageLayout = view.findViewById(R.id.mood_percentage_layout);
            emptyState = view.findViewById(R.id.empty_state);
            arrowLeft = view.findViewById(R.id.arrow_left);
            arrowRight = view.findViewById(R.id.arrow_right);

            Log.d(TAG, "Views initialized successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error initializing views: " + e.getMessage(), e);
        }
    }

    private void setupArrowListeners() {
        arrowLeft.setOnClickListener(v -> navigatePeriod(-1));
        arrowRight.setOnClickListener(v -> navigatePeriod(1));
    }

    private void navigatePeriod(int direction) {
        switch (currentPeriod) {
            case "week":
                displayDate.add(Calendar.WEEK_OF_YEAR, direction);
                break;
            case "month":
                displayDate.add(Calendar.MONTH, direction);
                break;
            case "year":
                displayDate.add(Calendar.YEAR, direction);
                break;
        }
        updatePeriodTitle();
        loadStatisticsData();
    }

    private View createErrorView() {
        TextView errorView = new TextView(getContext());
        errorView.setText("Statistics will be available soon");
        errorView.setTextSize(16f);
        errorView.setTextColor(Color.BLACK);
        errorView.setPadding(50, 50, 50, 50);
        return errorView;
    }

    private void setupPeriodSelector() {
        if (periodSelector == null) {
            Log.e(TAG, "periodSelector is null");
            return;
        }

        try {
            for (int i = 0; i < periodSelector.getChildCount(); i++) {
                final TextView periodView = (TextView) periodSelector.getChildAt(i);
                final String period = (String) periodView.getTag();

                periodView.setOnClickListener(v -> {
                    currentPeriod = period;
                    displayDate = Calendar.getInstance();
                    updatePeriodSelection();
                    updatePeriodTitle();
                    loadStatisticsData();
                });
            }
            updatePeriodSelection();
        } catch (Exception e) {
            Log.e(TAG, "Error in setupPeriodSelector: " + e.getMessage(), e);
        }
    }

    private void updatePeriodSelection() {
        if (periodSelector == null) return;

        try {
            for (int i = 0; i < periodSelector.getChildCount(); i++) {
                TextView periodView = (TextView) periodSelector.getChildAt(i);
                boolean isSelected = periodView.getTag().equals(currentPeriod);

                periodView.setBackgroundResource(isSelected ?
                        R.drawable.period_selected_bg : R.drawable.period_unselected_bg);
                periodView.setTextColor(isSelected ?
                        Color.WHITE : Color.parseColor("#666666"));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in updatePeriodSelection: " + e.getMessage(), e);
        }
    }

    private void updatePeriodTitle() {
        if (periodTitle == null) {
            Log.e(TAG, "periodTitle is null in updatePeriodTitle");
            return;
        }

        try {
            String title = "";
            switch (currentPeriod) {
                case "week":
                    Calendar weekStart = getStartOfWeek();
                    Calendar weekEnd = getEndOfWeek();
                    title = formatWeekTitle(weekStart, weekEnd);
                    break;
                case "month":
                    title = getMonthName(displayDate.get(Calendar.MONTH)) + " " + displayDate.get(Calendar.YEAR);
                    break;
                case "year":
                    title = String.valueOf(displayDate.get(Calendar.YEAR));
                    break;
            }
            periodTitle.setText(title);
        } catch (Exception e) {
            Log.e(TAG, "Error in updatePeriodTitle: " + e.getMessage(), e);
            periodTitle.setText("Текущий период");
        }
    }

    private String formatWeekTitle(Calendar start, Calendar end) {
        if (start.get(Calendar.MONTH) == end.get(Calendar.MONTH)) {
            return start.get(Calendar.DAY_OF_MONTH) + " - " +
                    end.get(Calendar.DAY_OF_MONTH) + " " +
                    getMonthName(start.get(Calendar.MONTH)) + " " +
                    start.get(Calendar.YEAR);
        } else {
            return start.get(Calendar.DAY_OF_MONTH) + " " + getMonthName(start.get(Calendar.MONTH)) + " - " +
                    end.get(Calendar.DAY_OF_MONTH) + " " + getMonthName(end.get(Calendar.MONTH)) + " " +
                    end.get(Calendar.YEAR);
        }
    }

    private String getMonthName(int month) {
        try {
            String[] months = {"января", "февраля", "марта", "апреля", "мая", "июня",
                    "июля", "августа", "сентября", "октября", "ноября", "декабря"};
            return months[month];
        } catch (Exception e) {
            Log.e(TAG, "Error in getMonthName: " + e.getMessage(), e);
            return "месяца";
        }
    }

    private void loadStatisticsData() {
        Log.d(TAG, "loadStatisticsData called for period: " + currentPeriod);

        if (getContext() == null || app == null || app.getRepository() == null) {
            Log.e(TAG, "Context, MainApplication or Repository is null");
            showEmptyState();
            return;
        }

        try {
            new Thread(() -> {
                try {
                    Log.d(TAG, "Background thread started for loading statistics");
                    List<MoodEntry> moodEntries = getMoodEntriesForPeriod();

                    if (getActivity() != null && isAdded()) {
                        getActivity().runOnUiThread(() -> {
                            if (isAdded()) {
                                updateStatisticsViews(moodEntries);
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading statistics in background thread: " + e.getMessage(), e);
                    if (getActivity() != null && isAdded()) {
                        getActivity().runOnUiThread(this::showEmptyState);
                    }
                }
            }).start();
        } catch (Exception e) {
            Log.e(TAG, "Error in loadStatisticsData: " + e.getMessage(), e);
            showEmptyState();
        }
    }

    private List<MoodEntry> getMoodEntriesForPeriod() {
        if (app == null || app.getRepository() == null) {
            Log.e(TAG, "App or Repository is null in getMoodEntriesForPeriod");
            return new ArrayList<>();
        }

        try {
            List<MoodEntry> allEntries = app.getRepository().getAllMoodEntries();
            List<MoodEntry> periodEntries = new ArrayList<>();

            Calendar startPeriod = getStartOfPeriod();
            Calendar endPeriod = getEndOfPeriod();

            Log.d(TAG, "Filtering entries for period: " + currentPeriod);
            Log.d(TAG, "Period range: " + startPeriod.getTime() + " to " + endPeriod.getTime());

            for (MoodEntry entry : allEntries) {
                Calendar entryDate = Calendar.getInstance();
                entryDate.set(entry.getYear(), entry.getMonth(), entry.getDay());
                resetCalendarToStartOfDay(entryDate);

                if (!entryDate.before(startPeriod) && !entryDate.after(endPeriod)) {
                    periodEntries.add(entry);
                }
            }

            Log.d(TAG, "Total entries for period " + currentPeriod + ": " + periodEntries.size());
            return periodEntries;
        } catch (Exception e) {
            Log.e(TAG, "Error getting mood entries: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    private Calendar getStartOfPeriod() {
        Calendar start = (Calendar) displayDate.clone();
        resetCalendarToStartOfDay(start);

        switch (currentPeriod) {
            case "week":
                return getStartOfWeek();
            case "month":
                start.set(Calendar.DAY_OF_MONTH, 1);
                return start;
            case "year":
                start.set(Calendar.DAY_OF_YEAR, 1);
                return start;
            default:
                return start;
        }
    }

    private Calendar getEndOfPeriod() {
        Calendar end = (Calendar) displayDate.clone();
        resetCalendarToEndOfDay(end);

        switch (currentPeriod) {
            case "week":
                return getEndOfWeek();
            case "month":
                end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
                return end;
            case "year":
                end.set(Calendar.DAY_OF_YEAR, end.getActualMaximum(Calendar.DAY_OF_YEAR));
                return end;
            default:
                return end;
        }
    }

    private Calendar getStartOfWeek() {
        Calendar start = (Calendar) displayDate.clone();
        resetCalendarToStartOfDay(start);

        int dayOfWeek = start.get(Calendar.DAY_OF_WEEK);
        int daysFromMonday = (dayOfWeek == Calendar.SUNDAY) ? 6 : dayOfWeek - Calendar.MONDAY;
        start.add(Calendar.DAY_OF_MONTH, -daysFromMonday);

        Log.d(TAG, "Start of week: " + start.getTime());
        return start;
    }

    private Calendar getEndOfWeek() {
        Calendar end = getStartOfWeek();
        end.add(Calendar.DAY_OF_MONTH, 6);
        resetCalendarToEndOfDay(end);
        Log.d(TAG, "End of week: " + end.getTime());
        return end;
    }

    private void resetCalendarToStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private void resetCalendarToEndOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
    }

    private void updateStatisticsViews(List<MoodEntry> entries) {
        Log.d(TAG, "updateStatisticsViews called with " + entries.size() + " entries");

        if (lineChart == null || moodPercentageLayout == null || emptyState == null) {
            Log.e(TAG, "Views are not initialized in updateStatisticsViews");
            return;
        }

        lineChart.setVisibility(View.GONE);
        moodPercentageLayout.removeAllViews();

        if (entries.isEmpty()) {
            Log.d(TAG, "No entries to display");
            showEmptyState();
            return;
        }

        int uniqueDaysWithEntries = countUniqueDaysWithEntries(entries);

        if (uniqueDaysWithEntries < 2) {
            Log.d(TAG, "Not enough data points for chart: " + uniqueDaysWithEntries);
            showEmptyStateWithMessage("Недостаточно данных для построения графика\n(нужно как минимум 2 записи)");
            return;
        }

        emptyState.setVisibility(View.GONE);
        lineChart.setVisibility(View.VISIBLE);
        moodPercentageLayout.setVisibility(View.VISIBLE);

        try {
            setupLineChart(entries);
            createAverageMoodView(entries);
        } catch (Exception e) {
            Log.e(TAG, "Error updating statistics views: " + e.getMessage(), e);
            showEmptyState();
        }
    }

    private int countUniqueDaysWithEntries(List<MoodEntry> entries) {
        Set<String> uniqueDays = new HashSet<>();
        for (MoodEntry entry : entries) {
            String dayKey = entry.getYear() + "-" + entry.getMonth() + "-" + entry.getDay();
            uniqueDays.add(dayKey);
        }
        return uniqueDays.size();
    }

    private void showEmptyStateWithMessage(String message) {
        if (emptyState != null) {
            emptyState.setVisibility(View.VISIBLE);
            emptyState.setText(message);
        }
        if (lineChart != null) {
            lineChart.setVisibility(View.GONE);
        }
        if (moodPercentageLayout != null) {
            moodPercentageLayout.setVisibility(View.GONE);
        }
    }

    private void setupLineChart(List<MoodEntry> entries) {
        if (currentPeriod.equals("week")) {
            setupWeekLineChart(entries);
        } else if (currentPeriod.equals("month")) {
            setupMonthLineChart(entries);
        } else {
            setupYearLineChart(entries);
        }
    }

    private void setupWeekLineChart(List<MoodEntry> entries) {
        List<Float> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        Calendar start = getStartOfWeek();
        Calendar current = (Calendar) start.clone();

        String[] dayNames = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};

        Log.d(TAG, "Setting up week chart from " + start.getTime());

        List<MoodEntry> weekEntries = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            int day = current.get(Calendar.DAY_OF_MONTH);
            int month = current.get(Calendar.MONTH);
            int year = current.get(Calendar.YEAR);

            MoodEntry dayEntry = findMoodEntryForDate(entries, day, month, year);
            if (dayEntry != null) {
                weekEntries.add(dayEntry);
                float moodValue = moodToValue(dayEntry.getMoodType());
                values.add(moodValue);
                Log.d(TAG, "Week chart - Day " + day + "." + (month + 1) + "." + year + ": " + moodValue);
            } else {
                values.add(0f);
                Log.d(TAG, "Week chart - Day " + day + "." + (month + 1) + "." + year + ": no data (0)");
            }

            labels.add(dayNames[i]);
            current.add(Calendar.DAY_OF_MONTH, 1);
        }

        Log.d(TAG, "Week chart values: " + values);
        Log.d(TAG, "Week chart labels: " + labels);
        Log.d(TAG, "Week entries found: " + weekEntries.size());

        lineChart.setData(values, labels);
    }

    private MoodEntry findMoodEntryForDate(List<MoodEntry> entries, int day, int month, int year) {
        for (MoodEntry entry : entries) {
            if (entry.getDay() == day && entry.getMonth() == month && entry.getYear() == year) {
                return entry;
            }
        }
        return null;
    }

    private void setupMonthLineChart(List<MoodEntry> entries) {
        List<Float> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        int year = displayDate.get(Calendar.YEAR);
        int month = displayDate.get(Calendar.MONTH);

        Log.d(TAG, "Setting up month chart for month: " + month + " year: " + year);

        List<MoodEntry> monthEntries = new ArrayList<>();
        for (MoodEntry entry : entries) {
            if (entry.getMonth() == month && entry.getYear() == year) {
                monthEntries.add(entry);
            }
        }

        if (monthEntries.isEmpty()) {
            showEmptyState();
            return;
        }

        int maxDay = displayDate.getActualMaximum(Calendar.DAY_OF_MONTH);
        int weeks = (int) Math.ceil(maxDay / 7.0);

        for (int week = 0; week < weeks; week++) {
            int startDay = week * 7 + 1;
            int endDay = Math.min((week + 1) * 7, maxDay);

            float weekSum = 0;
            int dayCount = 0;

            for (int day = startDay; day <= endDay; day++) {
                MoodEntry entry = findMoodEntryForDate(monthEntries, day, month, year);
                if (entry != null) {
                    weekSum += moodToValue(entry.getMoodType());
                    dayCount++;
                }
            }

            if (dayCount > 0) {
                values.add(weekSum / dayCount);
            } else {
                values.add(0f);
            }

            labels.add(startDay + "-" + endDay);
        }

        lineChart.setData(values, labels);
    }

    private void setupYearLineChart(List<MoodEntry> entries) {
        List<Float> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        int year = displayDate.get(Calendar.YEAR);
        String[] monthNames = {"Янв", "Фев", "Мар", "Апр", "Май", "Июн",
                "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"};

        Log.d(TAG, "Setting up year chart for " + year);

        for (int month = 0; month < 12; month++) {
            float monthSum = 0;
            int dayCount = 0;

            for (MoodEntry entry : entries) {
                if (entry.getMonth() == month && entry.getYear() == year) {
                    monthSum += moodToValue(entry.getMoodType());
                    dayCount++;
                }
            }

            if (dayCount > 0) {
                values.add(monthSum / dayCount);
                labels.add(monthNames[month]);
            }
        }

        if (values.isEmpty()) {
            showEmptyState();
            return;
        }

        lineChart.setData(values, labels);
    }

    private float moodToValue(String moodType) {
        if (moodType == null) return 0f;

        switch (moodType) {
            case "excellent": return 5f;
            case "good": return 4f;
            case "normal": return 3f;
            case "bad": return 2f;
            case "terrible": return 1f;
            default: return 0f;
        }
    }

    private void createAverageMoodView(List<MoodEntry> entries) {
        moodPercentageLayout.removeAllViews();

        if (entries.isEmpty()) {
            return;
        }

        int[] moodCounts = new int[moodTypes.length];
        int total = 0;

        for (MoodEntry entry : entries) {
            String moodType = entry.getMoodType();
            for (int i = 0; i < moodTypes.length; i++) {
                if (moodTypes[i].equals(moodType)) {
                    moodCounts[i]++;
                    total++;
                    break;
                }
            }
        }

        View chartContainer = createMoodChartWithIcons(moodCounts, total);
        if (chartContainer != null) {
            moodPercentageLayout.addView(chartContainer);
        }
    }

    private View createMoodChartWithIcons(int[] moodCounts, int total) {
        if (getContext() == null) {
            Log.e(TAG, "Context is null in createMoodChartWithIcons");
            return null;
        }

        try {
            LayoutInflater inflater = LayoutInflater.from(getContext());
            View view = inflater.inflate(R.layout.item_mood_chart_with_icons, moodPercentageLayout, false);

            LinearLayout chartLayout = view.findViewById(R.id.chart_layout);

            for (int i = 0; i < moodTypes.length; i++) {
                int percentage = total > 0 ? (moodCounts[i] * 100) / total : 0;
                View emotionRow = createEmotionRowWithIcon(percentage, moodColors[i], moodIconResources[i]);
                if (emotionRow != null) {
                    chartLayout.addView(emotionRow);
                }
            }

            return view;
        } catch (Exception e) {
            Log.e(TAG, "Error creating mood chart with icons: " + e.getMessage(), e);
            return null;
        }
    }

    private View createEmotionRowWithIcon(int percentage, int color, int iconResource) {
        if (getContext() == null) {
            return null;
        }

        try {
            LayoutInflater inflater = LayoutInflater.from(getContext());
            // Используйте правильное имя файла макета
            View view = inflater.inflate(R.layout.item_emotion_row_with_icon, null);

            ImageView emotionIcon = view.findViewById(R.id.emotion_icon);
            View colorLine = view.findViewById(R.id.color_line);
            TextView percentageText = view.findViewById(R.id.percentage_text);

            // Устанавливаем иконку эмоции
            emotionIcon.setImageResource(iconResource);

            // Устанавливаем цвет линии с закругленными концами
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.RECTANGLE);
            drawable.setCornerRadius(dpToPx(20)); // Уменьшил радиус для тонкой линии
            drawable.setColor(color);
            colorLine.setBackground(drawable);

            // Устанавливаем длину линии пропорционально проценту
            ViewGroup.LayoutParams params = colorLine.getLayoutParams();
            int minWidth = dpToPx(20);
            int calculatedWidth = dpToPx(percentage * 2);
            params.width = Math.max(minWidth, calculatedWidth);
            colorLine.setLayoutParams(params);

            percentageText.setText(percentage + "%");

            return view;
        } catch (Exception e) {
            Log.e(TAG, "Error creating emotion row with icon: " + e.getMessage(), e);
            return null;
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void showEmptyState() {
        if (emptyState != null) {
            emptyState.setVisibility(View.VISIBLE);
            emptyState.setText("За этот период пока нет записей настроения");
        }
        if (lineChart != null) {
            lineChart.setVisibility(View.GONE);
        }
        if (moodPercentageLayout != null) {
            moodPercentageLayout.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "onResume called");
        if (getView() != null) {
            updatePeriodTitle();
            getView().postDelayed(this::loadStatisticsData, 100);
        }
    }
}