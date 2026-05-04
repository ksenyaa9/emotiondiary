package com.example.emotiondiary;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.textfield.TextInputEditText;
import java.util.Calendar;
import java.util.Date;
import android.util.Log;

import com.example.emotiondiary.entities.GratitudeEntry;

public class GratitudeDetailFragment extends Fragment {

    private static final String TAG = "GratitudeDetailFragment";

    private TextInputEditText etQuestion1, etQuestion2, etQuestion3, etQuestion4, etQuestion5, etQuestion6;
    private Button btnSave, btnDelete;
    private ImageButton btnBack;
    private TextView tvDate;

    private int selectedDay, selectedMonth, selectedYear;
    private Calendar selectedDate;
    private GratitudeEntry existingEntry;
    private int existingGratitudeId = -1;

    // Константы для аргументов
    private static final String ARG_GRATITUDE_ID = "gratitude_id";
    private static final String ARG_DAY = "day";
    private static final String ARG_MONTH = "month";
    private static final String ARG_YEAR = "year";

    // Фабричный метод для создания нового фрагмента
    public static GratitudeDetailFragment newInstance() {
        return new GratitudeDetailFragment();
    }

    // Фабричный метод для редактирования существующей записи
    public static GratitudeDetailFragment newInstance(int gratitudeId) {
        GratitudeDetailFragment fragment = new GratitudeDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_GRATITUDE_ID, gratitudeId);
        fragment.setArguments(args);
        return fragment;
    }

    // Фабричный метод для создания записи на определенную дату
    public static GratitudeDetailFragment newInstance(int day, int month, int year) {
        GratitudeDetailFragment fragment = new GratitudeDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_DAY, day);
        args.putInt(ARG_MONTH, month);
        args.putInt(ARG_YEAR, year);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_gratitude_detail, container, false);

        initViews(view);
        processArguments();
        setupDateSelection();
        loadExistingEntry();
        setupClickListeners();

        return view;
    }

    private void initViews(View view) {
        etQuestion1 = view.findViewById(R.id.et_question1);
        etQuestion2 = view.findViewById(R.id.et_question2);
        etQuestion3 = view.findViewById(R.id.et_question3);
        etQuestion4 = view.findViewById(R.id.et_question4);
        etQuestion5 = view.findViewById(R.id.et_question5);
        etQuestion6 = view.findViewById(R.id.et_question6);
        btnSave = view.findViewById(R.id.btn_save);
        btnDelete = view.findViewById(R.id.btn_delete);
        btnBack = view.findViewById(R.id.btn_back);
        tvDate = view.findViewById(R.id.tv_date);

        // Устанавливаем текущую дату по умолчанию
        selectedDate = Calendar.getInstance();
        selectedDay = selectedDate.get(Calendar.DAY_OF_MONTH);
        selectedMonth = selectedDate.get(Calendar.MONTH);
        selectedYear = selectedDate.get(Calendar.YEAR);
    }

    private void processArguments() {
        Bundle args = getArguments();
        if (args != null) {
            // Проверяем, передан ли ID существующей записи
            existingGratitudeId = args.getInt(ARG_GRATITUDE_ID, -1);

            // Проверяем, передана ли конкретная дата
            if (args.containsKey(ARG_DAY)) {
                selectedDay = args.getInt(ARG_DAY);
                selectedMonth = args.getInt(ARG_MONTH);
                selectedYear = args.getInt(ARG_YEAR);
                selectedDate.set(selectedYear, selectedMonth, selectedDay);
            }
        }
        updateDateText();
    }

    private void setupDateSelection() {
        tvDate.setOnClickListener(v -> showDatePicker());
    }

    private void loadExistingEntry() {
        if (existingGratitudeId != -1) {
            new Thread(() -> {
                try {
                    MainApplication app = (MainApplication) requireContext().getApplicationContext();
                    existingEntry = app.getRepository().getGratitudeById(existingGratitudeId);

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (existingEntry != null) {
                                fillFormWithExistingData();
                                // Показываем кнопку удаления для существующих записей
                                btnDelete.setVisibility(View.VISIBLE);
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading existing entry: " + e.getMessage());
                }
            }).start();
        }
    }

    private void fillFormWithExistingData() {
        if (existingEntry != null) {
            // Устанавливаем дату из существующей записи
            selectedDate.set(existingEntry.getYear(), existingEntry.getMonth(), existingEntry.getDay());
            updateDateText();

            // Заполняем поля данными
            etQuestion1.setText(existingEntry.getQuestion1());
            etQuestion2.setText(existingEntry.getQuestion2());
            etQuestion3.setText(existingEntry.getQuestion3());
            etQuestion4.setText(existingEntry.getQuestion4());
            etQuestion5.setText(existingEntry.getQuestion5());
            etQuestion6.setText(existingEntry.getQuestion6());
        }
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> {
            if (getParentFragmentManager() != null) {
                getParentFragmentManager().popBackStack();
            }
        });

        btnSave.setOnClickListener(v -> saveGratitudeEntry());

        btnDelete.setOnClickListener(v -> deleteGratitudeEntry());
    }

    private void showDatePicker() {
        DatePickerDialog datePicker = new DatePickerDialog(
                requireContext(),
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        selectedDate.set(year, month, dayOfMonth);
                        selectedDay = dayOfMonth;
                        selectedMonth = month;
                        selectedYear = year;
                        updateDateText();
                    }
                },
                selectedYear,
                selectedMonth,
                selectedDay
        );
        datePicker.show();
    }

    private void updateDateText() {
        String[] months = {"Января", "Февраля", "Марта", "Апреля", "Мая", "Июня",
                "Июля", "Августа", "Сентября", "Октября", "Ноября", "Декабря"};
        String dateStr = selectedDay + " " + months[selectedMonth] + " " + selectedYear;
        tvDate.setText(dateStr);
    }

    private void saveGratitudeEntry() {
        String question1 = etQuestion1.getText().toString().trim();
        String question2 = etQuestion2.getText().toString().trim();
        String question3 = etQuestion3.getText().toString().trim();
        String question4 = etQuestion4.getText().toString().trim();
        String question5 = etQuestion5.getText().toString().trim();
        String question6 = etQuestion6.getText().toString().trim();

        // Проверяем, что хотя бы один вопрос заполнен
        if (question1.isEmpty() && question2.isEmpty() && question3.isEmpty() &&
                question4.isEmpty() && question5.isEmpty() && question6.isEmpty()) {
            Toast.makeText(getContext(), "Заполните хотя бы один вопрос", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();

                if (existingGratitudeId != -1 && existingEntry != null) {
                    // Обновляем существующую запись
                    existingEntry.setQuestion1(question1);
                    existingEntry.setQuestion2(question2);
                    existingEntry.setQuestion3(question3);
                    existingEntry.setQuestion4(question4);
                    existingEntry.setQuestion5(question5);
                    existingEntry.setQuestion6(question6);
                    existingEntry.setDay(selectedDay);
                    existingEntry.setMonth(selectedMonth);
                    existingEntry.setYear(selectedYear);
                    app.getRepository().updateGratitude(existingEntry);
                } else {
                    // Создаем новую запись
                    GratitudeEntry newEntry = new GratitudeEntry(
                            selectedDay, selectedMonth, selectedYear,
                            question1, question2, question3, question4, question5, question6
                    );
                    app.getRepository().insertGratitude(newEntry);
                }

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Благодарность сохранена!", Toast.LENGTH_SHORT).show();
                        getParentFragmentManager().popBackStack();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error saving gratitude: " + e.getMessage());
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() ->
                            Toast.makeText(getContext(), "Ошибка сохранения", Toast.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private void deleteGratitudeEntry() {
        if (existingGratitudeId == -1) {
            return;
        }

        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();
                app.getRepository().deleteGratitudeById(existingGratitudeId);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Благодарность удалена", Toast.LENGTH_SHORT).show();
                        getParentFragmentManager().popBackStack();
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
}