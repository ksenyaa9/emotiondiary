package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.util.Log;
import java.util.Calendar;
import java.util.ArrayList;
import java.util.List;

import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.entities.GratitudeEntry;

public class DiaryFragment extends Fragment {

    private static final String TAG = "DiaryFragment";
    private LinearLayout moodSelectionLayout;
    private String selectedMoodType;
    private int currentDay, currentMonth, currentYear;

    // Поля для функционала благодарностей
    private RecyclerView gratitudeRecycler;
    private GratitudeEntriesAdapter gratitudeAdapter;
    private List<GratitudeEntry> gratitudeEntries = new ArrayList<>();
    private TextView emptyGratitudeText;
    private TextView gratitudeEntriesTitle;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_diary, container, false);

        // Получаем текущую дату
        Calendar calendar = Calendar.getInstance();
        currentDay = calendar.get(Calendar.DAY_OF_MONTH);
        currentMonth = calendar.get(Calendar.MONTH);
        currentYear = calendar.get(Calendar.YEAR);

        Log.d(TAG, "Current date: " + currentDay + "/" + currentMonth + "/" + currentYear);

        // Инициализация RecyclerView для благодарностей
        gratitudeRecycler = view.findViewById(R.id.gratitude_entries_recycler);
        emptyGratitudeText = view.findViewById(R.id.empty_gratitude_text);
        gratitudeEntriesTitle = view.findViewById(R.id.gratitude_entries_title);

        gratitudeRecycler.setLayoutManager(new LinearLayoutManager(getContext()));

        // Инициализация адаптера с обработчиками кликов
        gratitudeAdapter = new GratitudeEntriesAdapter(gratitudeEntries, new GratitudeEntriesAdapter.OnGratitudeEntryClickListener() {
            @Override
            public void onGratitudeEntryClick(int gratitudeId) {
                // Открываем существующую запись для редактирования
                openGratitudeDetailFragment(gratitudeId);
            }

            @Override
            public void onGratitudeEntryDelete(int gratitudeId) {
                // Удаляем запись
                deleteGratitudeEntry(gratitudeId);
            }
        });

        gratitudeRecycler.setAdapter(gratitudeAdapter);

        setupMoodSelection(view);
        setupGratitudeSection(view);
        setupGameSection(view);

        return view;
    }

    private void setupGameSection(View view) {
        Button btnPlayGame = view.findViewById(R.id.btn_play_game);

        btnPlayGame.setOnClickListener(v -> openGamesFragment());
    }

    private void openGamesFragment() {
        try {
            GamesFragment fragment = new GamesFragment();
            if (getParentFragmentManager() != null) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("diary_to_games")
                        .commit();
                Log.d(TAG, "Opened GamesFragment");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening games fragment: " + e.getMessage());
            Toast.makeText(getContext(), "Ошибка открытия игр", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // При возвращении на фрагмент проверяем, не заполнено ли уже настроение на сегодня
        checkIfMoodAlreadySet();
        // И загружаем список благодарностей
        loadGratitudeEntries();
    }

    private void setupMoodSelection(View view) {
        // Находим контейнер выбора настроения
        moodSelectionLayout = view.findViewById(R.id.mood_selection_container);

        LinearLayout moodExcellent = view.findViewById(R.id.mood_excellent);
        LinearLayout moodGood = view.findViewById(R.id.mood_good);
        LinearLayout moodNormal = view.findViewById(R.id.mood_normal);
        LinearLayout moodBad = view.findViewById(R.id.mood_bad);
        LinearLayout moodTerrible = view.findViewById(R.id.mood_terrible);

        moodExcellent.setOnClickListener(v -> selectMood("excellent", "Отлично"));
        moodGood.setOnClickListener(v -> selectMood("good", "Хорошо"));
        moodNormal.setOnClickListener(v -> selectMood("normal", "Так себе"));
        moodBad.setOnClickListener(v -> selectMood("bad", "Плохо"));
        moodTerrible.setOnClickListener(v -> selectMood("terrible", "Ужасно"));

        // Проверяем, не заполнено ли уже настроение на сегодня
        checkIfMoodAlreadySet();
    }

    private void checkIfMoodAlreadySet() {
        if (getContext() != null && moodSelectionLayout != null) {
            new Thread(() -> {
                try {
                    MainApplication app = (MainApplication) getContext().getApplicationContext();
                    MoodEntry existingEntry = app.getRepository().getMoodByDate(currentDay, currentMonth, currentYear);

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (existingEntry != null) {
                                // Настроение уже установлено - скрываем блок выбора
                                moodSelectionLayout.setVisibility(View.GONE);
                                Log.d(TAG, "Mood already set for today, hiding selection");
                            } else {
                                // Настроение не установлено - показываем блок выбора
                                moodSelectionLayout.setVisibility(View.VISIBLE);
                                Log.d(TAG, "No mood set for today, showing selection");
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error checking mood: " + e.getMessage());
                }
            }).start();
        }
    }

    private void selectMood(String moodKey, String moodText) {
        selectedMoodType = moodKey;
        Toast.makeText(getContext(), "Настроение: " + moodText, Toast.LENGTH_SHORT).show();
        highlightSelectedMood(moodKey);

        // Открываем фрагмент для детального описания
        openMoodDetailFragment();
    }

    private void highlightSelectedMood(String selectedMood) {
        // Сбрасываем выделение у всех
        int[] moodIds = {
                R.id.mood_excellent,
                R.id.mood_good,
                R.id.mood_normal,
                R.id.mood_bad,
                R.id.mood_terrible
        };

        for (int moodId : moodIds) {
            View moodLayout = getView().findViewById(moodId);
            if (moodLayout != null) {
                moodLayout.setBackgroundResource(android.R.color.transparent);
            }
        }

        // Выделяем выбранную эмоцию
        int selectedViewId = getMoodViewId(selectedMood);
        View selectedMoodLayout = getView().findViewById(selectedViewId);
        if (selectedMoodLayout != null) {
            selectedMoodLayout.setBackgroundResource(R.drawable.mood_selected_bg);
        }
    }

    private int getMoodViewId(String moodType) {
        switch (moodType) {
            case "excellent": return R.id.mood_excellent;
            case "good": return R.id.mood_good;
            case "normal": return R.id.mood_normal;
            case "bad": return R.id.mood_bad;
            case "terrible": return R.id.mood_terrible;
            default: return 0;
        }
    }

    private void openMoodDetailFragment() {
        try {
            if (selectedMoodType == null || selectedMoodType.isEmpty()) {
                Toast.makeText(getContext(), "Пожалуйста, выберите эмоцию", Toast.LENGTH_SHORT).show();
                return;
            }

            // ★ ПЕРЕДАЕМ "diary" КАК ИСТОЧНИК ★
            MoodDetailFragment fragment = MoodDetailFragment.newInstance(
                    currentDay, currentMonth, currentYear, selectedMoodType, "diary"
            );

            if (getParentFragmentManager() != null) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("diary_to_mood_detail")
                        .commit();
                Log.d(TAG, "Opened MoodDetailFragment from Diary");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening mood detail: " + e.getMessage());
            Toast.makeText(getContext(), "Ошибка открытия экрана", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupGratitudeSection(View view) {
        Button addButton = view.findViewById(R.id.btn_add_gratitude);
        addButton.setOnClickListener(v -> {
            openGratitudeDetailFragment();
        });
    }

    private void openGratitudeDetailFragment() {
        try {
            // Создаем новую запись с текущей датой
            GratitudeDetailFragment fragment = GratitudeDetailFragment.newInstance(currentDay, currentMonth, currentYear);
            if (getParentFragmentManager() != null) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("diary_to_gratitude_detail")
                        .commit();
                Log.d(TAG, "Opened GratitudeDetailFragment for new entry");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening gratitude detail: " + e.getMessage());
            Toast.makeText(getContext(), "Ошибка открытия экрана", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGratitudeDetailFragment(int gratitudeId) {
        try {
            // Открываем существующую запись для редактирования
            GratitudeDetailFragment fragment = GratitudeDetailFragment.newInstance(gratitudeId);
            if (getParentFragmentManager() != null) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("diary_to_gratitude_detail")
                        .commit();
                Log.d(TAG, "Opened GratitudeDetailFragment for editing entry ID: " + gratitudeId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening gratitude detail: " + e.getMessage());
            Toast.makeText(getContext(), "Ошибка открытия экрана", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteGratitudeEntry(int gratitudeId) {
        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) getContext().getApplicationContext();
                app.getRepository().deleteGratitudeById(gratitudeId);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Благодарность удалена", Toast.LENGTH_SHORT).show();
                        // Обновляем список
                        loadGratitudeEntries();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error deleting gratitude: " + e.getMessage());
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Ошибка удаления", Toast.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private void loadGratitudeEntries() {
        if (getContext() != null) {
            new Thread(() -> {
                try {
                    MainApplication app = (MainApplication) getContext().getApplicationContext();
                    List<GratitudeEntry> entries = app.getRepository().getRecentGratitudes(20); // Увеличили лимит до 20

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            gratitudeEntries.clear();
                            if (entries != null) {
                                gratitudeEntries.addAll(entries);
                            }
                            gratitudeAdapter.notifyDataSetChanged();

                            // Показываем/скрываем пустое состояние
                            boolean hasEntries = entries != null && !entries.isEmpty();
                            if (emptyGratitudeText != null) {
                                emptyGratitudeText.setVisibility(hasEntries ? View.GONE : View.VISIBLE);
                            }
                            if (gratitudeRecycler != null) {
                                gratitudeRecycler.setVisibility(hasEntries ? View.VISIBLE : View.GONE);
                            }
                            if (gratitudeEntriesTitle != null) {
                                gratitudeEntriesTitle.setVisibility(hasEntries ? View.VISIBLE : View.GONE);
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading gratitude entries: " + e.getMessage());
                }
            }).start();
        }
    }
}