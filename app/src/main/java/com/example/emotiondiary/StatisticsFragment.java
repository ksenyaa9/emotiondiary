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
import java.util.Random;
import android.util.Log;
import java.util.HashSet;
import java.util.Set;
import android.graphics.drawable.GradientDrawable;

import com.example.emotiondiary.entities.MoodEntry;

public class StatisticsFragment extends Fragment {

    private static final String TAG = "StatisticsFragment";
    private static final Random random = new Random();

    private LinearLayout periodSelector;
    private TextView periodTitle;
    private LineChartView lineChart;
    private LinearLayout moodPercentageLayout;
    private TextView emptyState;
    private ImageView arrowLeft, arrowRight;
    private TextView tvAdvice;

    private String currentPeriod = "week";
    private Calendar displayDate;
    private MainApplication app;

    private int[] moodIconResources = {
            R.drawable.mood_great, R.drawable.mood_good, R.drawable.mood_normal,
            R.drawable.mood_bad, R.drawable.mood_terribly
    };

    private final int[] moodColors = {
            Color.parseColor("#9DCD99"), Color.parseColor("#F9C74A"),
            Color.parseColor("#FFB19A"), Color.parseColor("#FF7B80"),
            Color.parseColor("#498EBC")
    };

    private final String[] moodTypes = {"excellent", "good", "normal", "bad", "terrible"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);
        initViews(view);
        displayDate = Calendar.getInstance();
        app = (MainApplication) requireContext().getApplicationContext();
        setupPeriodSelector();
        setupArrowListeners();
        updatePeriodTitle();
        loadStatisticsData();
        return view;
    }

    private void initViews(View view) {
        periodSelector = view.findViewById(R.id.period_selector);
        periodTitle = view.findViewById(R.id.period_title);
        lineChart = view.findViewById(R.id.line_chart);
        moodPercentageLayout = view.findViewById(R.id.mood_percentage_layout);
        emptyState = view.findViewById(R.id.empty_state);
        arrowLeft = view.findViewById(R.id.arrow_left);
        arrowRight = view.findViewById(R.id.arrow_right);
        tvAdvice = view.findViewById(R.id.tv_advice);
    }

    private void setupArrowListeners() {
        arrowLeft.setOnClickListener(v -> navigatePeriod(-1));
        arrowRight.setOnClickListener(v -> navigatePeriod(1));
    }

    private void navigatePeriod(int direction) {
        switch (currentPeriod) {
            case "week": displayDate.add(Calendar.WEEK_OF_YEAR, direction); break;
            case "month": displayDate.add(Calendar.MONTH, direction); break;
            case "year": displayDate.add(Calendar.YEAR, direction); break;
        }
        updatePeriodTitle();
        loadStatisticsData();
    }

    private void setupPeriodSelector() {
        for (int i = 0; i < periodSelector.getChildCount(); i++) {
            TextView periodView = (TextView) periodSelector.getChildAt(i);
            String period = (String) periodView.getTag();
            periodView.setOnClickListener(v -> {
                currentPeriod = period;
                displayDate = Calendar.getInstance();
                updatePeriodSelection();
                updatePeriodTitle();
                loadStatisticsData();
            });
        }
        updatePeriodSelection();
    }

    private void updatePeriodSelection() {
        for (int i = 0; i < periodSelector.getChildCount(); i++) {
            TextView periodView = (TextView) periodSelector.getChildAt(i);
            boolean isSelected = periodView.getTag().equals(currentPeriod);
            periodView.setBackgroundResource(isSelected ?
                    R.drawable.period_selected_bg : R.drawable.period_unselected_bg);
            periodView.setTextColor(isSelected ? Color.WHITE : Color.parseColor("#666666"));
        }
    }

    private void updatePeriodTitle() {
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
    }

    private String formatWeekTitle(Calendar start, Calendar end) {
        if (start.get(Calendar.MONTH) == end.get(Calendar.MONTH)) {
            return start.get(Calendar.DAY_OF_MONTH) + " - " + end.get(Calendar.DAY_OF_MONTH) +
                    " " + getMonthName(start.get(Calendar.MONTH)) + " " + start.get(Calendar.YEAR);
        } else {
            return start.get(Calendar.DAY_OF_MONTH) + " " + getMonthName(start.get(Calendar.MONTH)) + " - " +
                    end.get(Calendar.DAY_OF_MONTH) + " " + getMonthName(end.get(Calendar.MONTH)) + " " +
                    end.get(Calendar.YEAR);
        }
    }

    private String getMonthName(int month) {
        String[] months = {"января", "февраля", "марта", "апреля", "мая", "июня",
                "июля", "августа", "сентября", "октября", "ноября", "декабря"};
        return months[month];
    }

    private void loadStatisticsData() {
        if (getContext() == null || app == null || app.getRepository() == null) {
            showEmptyState();
            return;
        }
        new Thread(() -> {
            List<MoodEntry> entries = getMoodEntriesForPeriod();
            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    updateStatisticsViews(entries);
                    generateAdviceByDistribution(entries);
                });
            }
        }).start();
    }

    // ========== ГЕНЕРАЦИЯ СОВЕТА С ПУЛАМИ ВАРИАНТОВ ==========
    private void generateAdviceByDistribution(List<MoodEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            tvAdvice.setText(getRandomFromList(emptyDataAdviceList()));
            return;
        }

        int[] counts = new int[5];
        for (MoodEntry entry : entries) {
            String mood = entry.getMoodType();
            for (int i = 0; i < moodTypes.length; i++) {
                if (moodTypes[i].equals(mood)) {
                    counts[i]++;
                    break;
                }
            }
        }

        int total = entries.size();
        int excellent = counts[0];
        int good = counts[1];
        int normal = counts[2];
        int bad = counts[3];
        int terrible = counts[4];

        String advice = "";

        // Сценарий 1: 80%+ отлично
        if (excellent >= total * 0.8f) {
            advice = getRandomFromList(excellentDominantAdviceList());
        }
        // Сценарий 2: отлично+хорошо >= 70%
        else if (excellent + good >= total * 0.7f) {
            advice = getRandomFromList(positiveDominantAdviceList());
        }
        // Сценарий 3: нормально >= 50% и нет плохих/ужасных
        else if (normal >= total * 0.5f && bad + terrible == 0) {
            advice = getRandomFromList(neutralDominantAdviceList());
        }
        // Сценарий 4: плохо+ужасно >= 50%
        else if (bad + terrible >= total * 0.5f) {
            advice = getRandomFromList(negativeDominantAdviceList());
        }
        // Сценарий 5: все 5 эмоций присутствуют
        else if (excellent > 0 && good > 0 && normal > 0 && bad > 0 && terrible > 0) {
            advice = getRandomFromList(allEmotionsPresentAdviceList());
        }
        // Сценарий 6: есть и отлично, и ужасно
        else if (excellent > 0 && terrible > 0) {
            advice = getRandomFromList(mixedExtremesAdviceList());
        }
        // Сценарий 7: нормально + негатив, но мало позитива
        else if (normal > 0 && bad + terrible > 0 && excellent + good < total * 0.3f) {
            advice = getRandomFromList(neutralNegativeAdviceList());
        }
        // Сценарий 8: очень мало записей (1-2 дня)
        else if (total <= 2) {
            advice = getRandomFromList(fewEntriesAdviceList());
        }
        // Сценарий 9: универсальный
        else {
            advice = getRandomFromList(defaultAdviceList());
        }

        tvAdvice.setText(advice);
    }

    // ========== ПУЛЫ СОВЕТОВ (каждый сценарий имеет несколько вариантов) ==========

    private List<String> emptyDataAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("📝 Нет записей за этот период. Заполните дневник, чтобы получать персональные советы!");
        list.add("🌱 Пока здесь пусто. Добавьте свои эмоции – и я расскажу, как улучшить настроение!");
        list.add("📖 Статистика ждёт ваших записей. Каждый день – новая возможность понять себя.");
        list.add("💭 Тишина... Но вы можете изменить это, записав своё настроение прямо сейчас!");
        return list;
    }

    private List<String> excellentDominantAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("🌟 Вы на пике позитива! Ваше настроение заразительно. Поделитесь улыбкой с миром – сделайте комплимент незнакомцу!");
        list.add("🌈 Сплошная радость! Вы – магнит для счастья. Попробуйте написать письмо благодарности себе за прошлую неделю.");
        list.add("🎉 Ваш уровень счастья зашкаливает! Устройте мини-праздник – купите цветы или приготовьте любимое блюдо.");
        list.add("✨ Вы сияете! Используйте эту энергию, чтобы помочь кому-то – маленький добрый поступок вернётся сторицей.");
        list.add("💪 Вы – пример для подражания! Поделитесь своим секретом позитива в соцсетях – возможно, вы кого-то вдохновите.");
        return list;
    }

    private List<String> positiveDominantAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("😊 У вас отличный баланс! Чтобы закрепить успех, начните вести «дневник трёх радостей» каждый вечер.");
        list.add("🌸 Ваше настроение стабильно хорошо. Попробуйте новое хобби – рисование или танцы поднимут его ещё выше!");
        list.add("🌞 Вы на правильном пути! Сделайте доброе дело – покормите птиц или улыбнитесь прохожему.");
        list.add("🍀 Позитив преобладает. Запишите 5 вещей, за которые вы благодарны сегодня – это укрепит ваше счастье.");
        list.add("🎈 У вас всё отлично! Устройте себе «день без стресса» – выключите уведомления и займитесь любимым делом.");
        return list;
    }

    private List<String> neutralDominantAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("🌤 У вас ровное, спокойное состояние. Добавьте ярких красок – сходите на выставку или послушайте новую музыку.");
        list.add("🍃 Стабильность – это хорошо. Попробуйте практику «осознанного чаепития»: почувствуйте вкус и аромат, без спешки.");
        list.add("📚 Ваше настроение стабильно. Отличное время, чтобы начать читать вдохновляющую книгу или посмотреть мотивирующий фильм.");
        list.add("🧘 Спокойствие – ваша суперсила. Добавьте 10 минут медитации в день – это углубит гармонию.");
        list.add("🌿 У вас всё под контролем. Побалуйте себя спа-вечером дома – расслабляющая ванна и любимый сериал.");
        return list;
    }

    private List<String> negativeDominantAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("💔 Вы переживаете непростой период. Помните: эмоции временны. Позвоните другу или поиграйте в «Лопни шарик» – отвлекитесь.");
        list.add("🌧 Трудные дни бывают у всех. Попробуйте дыхательное упражнение: 4 секунды вдох – 4 задержка – 6 выдох. Это успокоит.");
        list.add("🕯 Важно не оставаться одному. Напишите письмо себе будущему – вы преодолеете это!");
        list.add("🤗 Если тяжело – разрешите себе отдохнуть. Посмотрите добрый фильм или послушайте подкаст о самооценке.");
        list.add("💪 Вы сильнее, чем вам кажется. Маленькая победа: заправьте постель или выпейте стакан воды – это уже шаг вперёд.");
        return list;
    }

    private List<String> allEmotionsPresentAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("🎭 Жизнь играет красками! Чтобы понять, что влияет на ваш настрой, начните вести эмоциональный дневник с причинами.");
        list.add("🌈 Вы испытываете весь спектр чувств – это признак глубокой личности. Попробуйте арт-терапию: нарисуйте свои эмоции.");
        list.add("🌊 Эмоции как волны – они приходят и уходят. Сходите на прогулку и понаблюдайте за природой: она тоже меняется.");
        list.add("🎨 Разнообразие эмоций – это нормально. Займитесь творчеством: слепите из пластилина своё настроение.");
        list.add("🔄 Ваш внутренний мир богат. Читайте стихи – они помогают выразить то, что словами не передать.");
        return list;
    }

    private List<String> mixedExtremesAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("🎢 У вас бывают и взлёты, и падения. Практикуйте «благодарность за контрасты» – даже плохой день даёт опыт.");
        list.add("⚡ Вы энергичны и эмоциональны. Отличный момент, чтобы заняться спортом – выплесните перепады в движение.");
        list.add("🌪 Ваша жизнь похожа на американские горки. Попробуйте вечером записывать 1 хорошее событие и 1 урок из плохого.");
        list.add("🔥 Вы чувствуете всё остро – это дар. Направьте энергию в творчество: напишите короткий рассказ о сегодняшнем дне.");
        list.add("💫 Перепады настроения – не недостаток. Составьте плейлист: песни для подъёма и для спокойствия – и переключайтесь.");
        return list;
    }

    private List<String> neutralNegativeAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("🌧 У вас часто нейтральное или пониженное настроение. Не забывайте хвалить себя за маленькие победы. Вы справляетесь!");
        list.add("🍂 Если дни кажутся серыми, добавьте ритуал: каждое утро улыбайтесь себе в зеркало и говорите «Я справлюсь».");
        list.add("🌫 Возможно, вы устали. Сделайте перерыв: 15 минут без гаджетов, с чашкой травяного чая.");
        list.add("📉 Низкий фон настроения – сигнал отдохнуть. Запланируйте выходной без дел – просто побудьте с собой.");
        list.add("🧸 Побалуйте себя как ребёнка: мультик, вкусняшка, тёплый плед. Маленькие радости лечат.");
        return list;
    }

    private List<String> fewEntriesAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("📖 Вы только начинаете. Каждая запись приближает вас к пониманию себя. Продолжайте – и я дам точные советы!");
        list.add("🌱 Первые шаги в дневнике – это важно. Попробуйте записывать эмоции каждый вечер, это займёт всего минуту.");
        list.add("🌟 Даже 1-2 дня уже дают пищу для размышлений. Наградите себя за регулярность – вы молодец!");
        list.add("📝 Мало данных, но вы на верном пути. Добавьте ещё несколько дней, и статистика станет интересной.");
        list.add("🎯 Продолжайте наблюдать за собой. Вы уже делаете больше, чем многие!");
        return list;
    }

    private List<String> defaultAdviceList() {
        List<String> list = new ArrayList<>();
        list.add("✨ Вы уникальны. Отслеживайте эмоции дальше – скоро увидите закономерности. А пока: улыбнитесь и выпейте воды!");
        list.add("🌟 Ваше эмоциональное состояние ценно. Продолжайте вести дневник, и вы станете лучше понимать свои потребности.");
        list.add("📊 Прогресс уже есть! Совет дня: сделайте три глубоких вдоха и вспомните одно приятное событие.");
        list.add("🌸 Каждый день – это возможность. Добавьте в рутину короткую прогулку – она освежает мысли и поднимает настроение.");
        list.add("💪 Вы справляетесь отлично. Не сравнивайте себя с другими – ваш путь уникален. Похвалите себя сейчас!");
        return list;
    }

    private String getRandomFromList(List<String> list) {
        if (list == null || list.isEmpty()) return "😊 Продолжайте следить за настроением!";
        return list.get(random.nextInt(list.size()));
    }

    // ========== ОСТАЛЬНЫЕ МЕТОДЫ (без изменений) ==========

    private List<MoodEntry> getMoodEntriesForPeriod() {
        List<MoodEntry> allEntries = app.getRepository().getAllMoodEntries();
        List<MoodEntry> periodEntries = new ArrayList<>();
        Calendar startPeriod = getStartOfPeriod();
        Calendar endPeriod = getEndOfPeriod();
        for (MoodEntry entry : allEntries) {
            Calendar entryDate = Calendar.getInstance();
            entryDate.set(entry.getYear(), entry.getMonth(), entry.getDay());
            resetCalendarToStartOfDay(entryDate);
            if (!entryDate.before(startPeriod) && !entryDate.after(endPeriod)) {
                periodEntries.add(entry);
            }
        }
        return periodEntries;
    }

    private Calendar getStartOfPeriod() {
        Calendar start = (Calendar) displayDate.clone();
        resetCalendarToStartOfDay(start);
        switch (currentPeriod) {
            case "week": return getStartOfWeek();
            case "month": start.set(Calendar.DAY_OF_MONTH, 1); return start;
            case "year": start.set(Calendar.DAY_OF_YEAR, 1); return start;
            default: return start;
        }
    }

    private Calendar getEndOfPeriod() {
        Calendar end = (Calendar) displayDate.clone();
        resetCalendarToEndOfDay(end);
        switch (currentPeriod) {
            case "week": return getEndOfWeek();
            case "month": end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH)); return end;
            case "year": end.set(Calendar.DAY_OF_YEAR, end.getActualMaximum(Calendar.DAY_OF_YEAR)); return end;
            default: return end;
        }
    }

    private Calendar getStartOfWeek() {
        Calendar start = (Calendar) displayDate.clone();
        resetCalendarToStartOfDay(start);
        int dayOfWeek = start.get(Calendar.DAY_OF_WEEK);
        int daysFromMonday = (dayOfWeek == Calendar.SUNDAY) ? 6 : dayOfWeek - Calendar.MONDAY;
        start.add(Calendar.DAY_OF_MONTH, -daysFromMonday);
        return start;
    }

    private Calendar getEndOfWeek() {
        Calendar end = getStartOfWeek();
        end.add(Calendar.DAY_OF_MONTH, 6);
        resetCalendarToEndOfDay(end);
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
        if (entries.isEmpty()) {
            showEmptyState();
            return;
        }
        if (countUniqueDaysWithEntries(entries) < 2) {
            showEmptyStateWithMessage("Недостаточно данных для графика (нужно минимум 2 дня)");
            return;
        }
        emptyState.setVisibility(View.GONE);
        lineChart.setVisibility(View.VISIBLE);
        moodPercentageLayout.setVisibility(View.VISIBLE);
        setupLineChart(entries);
        createAverageMoodView(entries);
    }

    private int countUniqueDaysWithEntries(List<MoodEntry> entries) {
        Set<String> uniqueDays = new HashSet<>();
        for (MoodEntry entry : entries) {
            uniqueDays.add(entry.getYear() + "-" + entry.getMonth() + "-" + entry.getDay());
        }
        return uniqueDays.size();
    }

    private void showEmptyStateWithMessage(String message) {
        emptyState.setVisibility(View.VISIBLE);
        emptyState.setText(message);
        lineChart.setVisibility(View.GONE);
        moodPercentageLayout.setVisibility(View.GONE);
        tvAdvice.setText(getRandomFromList(emptyDataAdviceList()));
    }

    private void setupLineChart(List<MoodEntry> entries) {
        if (currentPeriod.equals("week")) setupWeekLineChart(entries);
        else if (currentPeriod.equals("month")) setupMonthLineChart(entries);
        else setupYearLineChart(entries);
    }

    private void setupWeekLineChart(List<MoodEntry> entries) {
        List<Float> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Calendar current = (Calendar) getStartOfWeek().clone();
        String[] dayNames = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
        for (int i = 0; i < 7; i++) {
            MoodEntry entry = findMoodEntryForDate(entries,
                    current.get(Calendar.DAY_OF_MONTH), current.get(Calendar.MONTH), current.get(Calendar.YEAR));
            values.add(entry != null ? moodToValue(entry.getMoodType()) : 0f);
            labels.add(dayNames[i]);
            current.add(Calendar.DAY_OF_MONTH, 1);
        }
        lineChart.setData(values, labels);
    }

    private void setupMonthLineChart(List<MoodEntry> entries) {
        List<Float> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int year = displayDate.get(Calendar.YEAR);
        int month = displayDate.get(Calendar.MONTH);
        int maxDay = displayDate.getActualMaximum(Calendar.DAY_OF_MONTH);
        int weeks = (int) Math.ceil(maxDay / 7.0);
        for (int week = 0; week < weeks; week++) {
            int startDay = week * 7 + 1;
            int endDay = Math.min((week + 1) * 7, maxDay);
            float sum = 0;
            int count = 0;
            for (int day = startDay; day <= endDay; day++) {
                MoodEntry entry = findMoodEntryForDate(entries, day, month, year);
                if (entry != null) {
                    sum += moodToValue(entry.getMoodType());
                    count++;
                }
            }
            values.add(count > 0 ? sum / count : 0f);
            labels.add(startDay + "-" + endDay);
        }
        lineChart.setData(values, labels);
    }

    private void setupYearLineChart(List<MoodEntry> entries) {
        List<Float> values = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int year = displayDate.get(Calendar.YEAR);
        String[] monthNames = {"Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"};
        for (int month = 0; month < 12; month++) {
            float sum = 0;
            int count = 0;
            for (MoodEntry entry : entries) {
                if (entry.getMonth() == month && entry.getYear() == year) {
                    sum += moodToValue(entry.getMoodType());
                    count++;
                }
            }
            if (count > 0) {
                values.add(sum / count);
                labels.add(monthNames[month]);
            }
        }
        if (!values.isEmpty()) lineChart.setData(values, labels);
        else showEmptyState();
    }

    private MoodEntry findMoodEntryForDate(List<MoodEntry> entries, int day, int month, int year) {
        for (MoodEntry e : entries) {
            if (e.getDay() == day && e.getMonth() == month && e.getYear() == year) return e;
        }
        return null;
    }

    private float moodToValue(String moodType) {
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
        int[] counts = new int[5];
        int total = 0;
        for (MoodEntry entry : entries) {
            for (int i = 0; i < moodTypes.length; i++) {
                if (moodTypes[i].equals(entry.getMoodType())) {
                    counts[i]++;
                    total++;
                    break;
                }
            }
        }
        View container = createMoodChartWithIcons(counts, total);
        if (container != null) moodPercentageLayout.addView(container);
    }

    private View createMoodChartWithIcons(int[] counts, int total) {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View view = inflater.inflate(R.layout.item_mood_chart_with_icons, moodPercentageLayout, false);
        LinearLayout chartLayout = view.findViewById(R.id.chart_layout);
        for (int i = 0; i < moodTypes.length; i++) {
            int percent = total > 0 ? (counts[i] * 100) / total : 0;
            View row = createEmotionRowWithIcon(percent, moodColors[i], moodIconResources[i]);
            if (row != null) chartLayout.addView(row);
        }
        return view;
    }

    private View createEmotionRowWithIcon(int percentage, int color, int iconRes) {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View row = inflater.inflate(R.layout.item_emotion_row_with_icon, null);
        ImageView icon = row.findViewById(R.id.emotion_icon);
        View colorLine = row.findViewById(R.id.color_line);
        TextView percentText = row.findViewById(R.id.percentage_text);
        icon.setImageResource(iconRes);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dpToPx(20));
        drawable.setColor(color);
        colorLine.setBackground(drawable);
        ViewGroup.LayoutParams params = colorLine.getLayoutParams();
        params.width = Math.max(dpToPx(20), dpToPx(percentage * 2));
        colorLine.setLayoutParams(params);
        percentText.setText(percentage + "%");
        return row;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void showEmptyState() {
        emptyState.setVisibility(View.VISIBLE);
        emptyState.setText("За этот период пока нет записей настроения");
        lineChart.setVisibility(View.GONE);
        moodPercentageLayout.setVisibility(View.GONE);
        tvAdvice.setText(getRandomFromList(emptyDataAdviceList()));
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePeriodTitle();
        loadStatisticsData();
    }
}