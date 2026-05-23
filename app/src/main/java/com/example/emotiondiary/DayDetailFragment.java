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
import java.util.Calendar;

public class DayDetailFragment extends Fragment {

    private static final String ARG_DAY = "day";
    private static final String ARG_MONTH = "month";
    private static final String ARG_YEAR = "year";
    private static final String TAG = "DayDetailFragment";

    private String selectedMoodType;
    private int day, month, year;
    private Button btnContinue;
    private int existingMoodEntryId = -1;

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
            TextView tvFullDate = view.findViewById(R.id.tv_full_date);
            String[] months = {"Января", "Февраля", "Марта", "Апреля", "Мая", "Июня",
                    "Июля", "Августа", "Сентября", "Октября", "Ноября", "Декабря"};
            String fullDateStr = day + " " + months[month];
            tvFullDate.setText(fullDateStr);

            // ★ ЗАПРЕТ НА БУДУЩИЕ ДАТЫ
            if (isFutureDate(day, month, year)) {
                disableMoodSelection(view);
                btnContinue = view.findViewById(R.id.btn_continue);
                if (btnContinue != null) btnContinue.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Нельзя создавать записи на будущие даты", Toast.LENGTH_LONG).show();
                return view;
            }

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

            setupMoodSelection(view);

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

            checkExistingMoodEntry();

        } catch (Exception e) {
            Log.e(TAG, "Error in onCreateView: " + e.getMessage());
            e.printStackTrace();
        }

        return view;
    }

    // ★ Проверка, является ли дата будущей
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

    // ★ Блокировка всех элементов выбора эмоций
    private void disableMoodSelection(View view) {
        int[] moodIds = {R.id.mood_excellent, R.id.mood_good, R.id.mood_normal,
                R.id.mood_bad, R.id.mood_terrible};
        for (int id : moodIds) {
            View moodView = view.findViewById(id);
            if (moodView != null) moodView.setEnabled(false);
        }
    }

    private void checkExistingMoodEntry() {
        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();
                com.example.emotiondiary.entities.MoodEntry existingEntry = app.getRepository().getMoodByDate(day, month, year);

                if (getActivity() != null && existingEntry != null) {
                    getActivity().runOnUiThread(() -> {
                        existingMoodEntryId = existingEntry.getId();
                        selectedMoodType = existingEntry.getMoodType();
                        highlightSelectedMood(selectedMoodType);
                        if (btnContinue != null) btnContinue.setVisibility(View.VISIBLE);
                        Toast.makeText(getContext(), "Редактирование существующей записи", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error checking existing mood entry: " + e.getMessage());
            }
        }).start();
    }

    private void setupMoodSelection(View view) {
        int[] moodIds = {R.id.mood_excellent, R.id.mood_good, R.id.mood_normal,
                R.id.mood_bad, R.id.mood_terrible};

        for (int moodId : moodIds) {
            View moodLayout = view.findViewById(moodId);
            if (moodLayout != null) {
                moodLayout.setOnClickListener(v -> {
                    try {
                        for (int id : moodIds) {
                            View otherMood = view.findViewById(id);
                            if (otherMood != null) {
                                otherMood.setBackgroundResource(android.R.color.transparent);
                            }
                        }
                        v.setBackgroundResource(R.drawable.mood_selected_bg);
                        selectedMoodType = getMoodTypeFromId(moodId);
                        Log.d(TAG, "Selected mood: " + selectedMoodType);
                        if (btnContinue != null) btnContinue.setVisibility(View.VISIBLE);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in mood selection: " + e.getMessage());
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
        if (moodId == R.id.mood_excellent) return "excellent";
        if (moodId == R.id.mood_good) return "good";
        if (moodId == R.id.mood_normal) return "normal";
        if (moodId == R.id.mood_bad) return "bad";
        if (moodId == R.id.mood_terrible) return "terrible";
        return null;
    }

    private void openMoodDetailFragment() {
        try {
            if (selectedMoodType == null || selectedMoodType.isEmpty()) {
                Toast.makeText(getContext(), "Пожалуйста, выберите эмоцию", Toast.LENGTH_SHORT).show();
                return;
            }

            MoodDetailFragment fragment;
            if (existingMoodEntryId != -1) {
                fragment = MoodDetailFragment.newInstanceForEdit(
                        existingMoodEntryId, day, month, year, selectedMoodType, "calendar");
            } else {
                fragment = MoodDetailFragment.newInstance(day, month, year, selectedMoodType, "calendar");
            }

            if (getActivity() != null && getActivity().getSupportFragmentManager() != null) {
                getActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, fragment)
                        .addToBackStack("mood_detail")
                        .commit();
            } else {
                Toast.makeText(getContext(), "Ошибка: нельзя открыть экран", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error opening mood detail: " + e.getMessage());
            Toast.makeText(getContext(), "Ошибка открытия экрана: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}