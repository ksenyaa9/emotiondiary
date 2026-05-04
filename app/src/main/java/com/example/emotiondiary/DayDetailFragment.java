package com.example.emotiondiary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.util.Log;

public class DayDetailFragment extends Fragment {

    private static final String ARG_DAY = "day";
    private static final String ARG_MONTH = "month";
    private static final String ARG_YEAR = "year";
    private static final String TAG = "DayDetailFragment";

    private String selectedMoodType;
    private int day, month, year;
    private Button btnContinue;
    private int existingMoodEntryId = -1; // ★ ДОБАВЛЕНО ПОЛЕ ДЛЯ ID СУЩЕСТВУЮЩЕЙ ЗАПИСИ

    public static DayDetailFragment newInstance(int day, int month, int year) {
        DayDetailFragment fragment = new DayDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_DAY, day);
        args.putInt(ARG_MONTH, month);
        args.putInt(ARG_YEAR, year);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            day = args.getInt(ARG_DAY);
            month = args.getInt(ARG_MONTH);
            year = args.getInt(ARG_YEAR);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_day_detail, container, false);

        try {
            // Устанавливаем дату
            TextView tvFullDate = view.findViewById(R.id.tv_full_date);
            String[] months = {"Января", "Февраля", "Марта", "Апреля", "Мая", "Июня",
                    "Июля", "Августа", "Сентября", "Октября", "Ноября", "Декабря"};
            String fullDateStr = day + " " + months[month];
            tvFullDate.setText(fullDateStr);

            // Обработка кнопки назад
            ImageButton btnBack = view.findViewById(R.id.btn_back);
            if (btnBack != null) {
                btnBack.setOnClickListener(v -> {
                    try {
                        if (getParentFragmentManager() != null) {
                            getParentFragmentManager().popBackStack();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error in back button: " + e.getMessage());
                    }
                });
            }

            // Обработка выбора эмоций
            setupMoodSelection(view);

            // Обработка кнопки продолжить
            btnContinue = view.findViewById(R.id.btn_continue);
            if (btnContinue != null) {
                btnContinue.setOnClickListener(v -> {
                    if (selectedMoodType != null && !selectedMoodType.isEmpty()) {
                        openMoodDetailFragment();
                    } else {
                        Toast.makeText(getContext(), "Сначала выберите эмоцию", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            // Проверяем существующую запись
            checkExistingMoodEntry();

        } catch (Exception e) {
            Log.e(TAG, "Error in onCreateView: " + e.getMessage());
            e.printStackTrace();
        }

        return view;
    }

    private void checkExistingMoodEntry() {
        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();
                com.example.emotiondiary.entities.MoodEntry existingEntry = app.getRepository().getMoodByDate(day, month, year);

                if (getActivity() != null && existingEntry != null) {
                    getActivity().runOnUiThread(() -> {
                        // ★ СОХРАНЯЕМ ID СУЩЕСТВУЮЩЕЙ ЗАПИСИ
                        existingMoodEntryId = existingEntry.getId();

                        // Если запись существует, автоматически выбираем соответствующую эмоцию
                        selectedMoodType = existingEntry.getMoodType();
                        highlightSelectedMood(selectedMoodType);
                        btnContinue.setVisibility(View.VISIBLE);

                        // Показываем сообщение, что запись будет редактироваться
                        Toast.makeText(getContext(), "Редактирование существующей записи", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error checking existing mood entry: " + e.getMessage());
            }
        }).start();
    }

    private void setupMoodSelection(View view) {
        int[] moodIds = {
                R.id.mood_excellent,
                R.id.mood_good,
                R.id.mood_normal,
                R.id.mood_bad,
                R.id.mood_terrible
        };

        for (int moodId : moodIds) {
            View moodLayout = view.findViewById(moodId);
            if (moodLayout != null) {
                moodLayout.setOnClickListener(v -> {
                    try {
                        // Сбрасываем выделение у всех
                        for (int id : moodIds) {
                            View otherMood = view.findViewById(id);
                            if (otherMood != null) {
                                otherMood.setBackgroundResource(android.R.color.transparent);
                            }
                        }

                        // Выделяем выбранную эмоцию
                        v.setBackgroundResource(R.drawable.mood_selected_bg);

                        // Сохраняем выбранную эмоцию
                        selectedMoodType = getMoodTypeFromId(moodId);
                        Log.d(TAG, "Selected mood: " + selectedMoodType);

                        // Показываем кнопку продолжить
                        if (btnContinue != null) {
                            btnContinue.setVisibility(View.VISIBLE);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error in mood selection: " + e.getMessage());
                        e.printStackTrace();
                    }
                });
            }
        }
    }

    private void highlightSelectedMood(String selectedMood) {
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

    private String getMoodTypeFromId(int moodId) {
        if (moodId == R.id.mood_excellent) {
            return "excellent";
        } else if (moodId == R.id.mood_good) {
            return "good";
        } else if (moodId == R.id.mood_normal) {
            return "normal";
        } else if (moodId == R.id.mood_bad) {
            return "bad";
        } else if (moodId == R.id.mood_terrible) {
            return "terrible";
        }
        return null;
    }

    private void openMoodDetailFragment() {
        try {
            if (selectedMoodType == null || selectedMoodType.isEmpty()) {
                Log.e(TAG, "selectedMoodType is null or empty");
                Toast.makeText(getContext(), "Пожалуйста, выберите эмоцию", Toast.LENGTH_SHORT).show();
                return;
            }

            // ★ ВАЖНО: Если есть ID существующей записи, используем метод для редактирования
            com.example.emotiondiary.MoodDetailFragment fragment;

            if (existingMoodEntryId != -1) {
                fragment = com.example.emotiondiary.MoodDetailFragment.newInstanceForEdit(
                        existingMoodEntryId, // ★ ПЕРЕДАЕМ ID СУЩЕСТВУЮЩЕЙ ЗАПИСИ
                        day, month, year,
                        selectedMoodType,
                        "calendar"
                );
            } else {
                // Для новой записи
                fragment = com.example.emotiondiary.MoodDetailFragment.newInstance(
                        day, month, year,
                        selectedMoodType,
                        "calendar"
                );
            }

            if (getActivity() != null && getActivity().getSupportFragmentManager() != null) {
                getActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("mood_detail")
                        .commit();
                Log.d(TAG, "Fragment transaction completed successfully");
            } else {
                Log.e(TAG, "Activity or FragmentManager is null");
                Toast.makeText(getContext(), "Ошибка: нельзя открыть экран", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening mood detail: " + e.getMessage());
            e.printStackTrace();
            Toast.makeText(getContext(), "Ошибка открытия экрана: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}