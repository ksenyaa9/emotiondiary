package com.example.emotiondiary;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ColorShiftFragment extends Fragment {

    private static final String PREFS_NAME = "colorshift_prefs";
    private static final String KEY_LEVEL = "current_level";

    private GridLayout gridLayout;
    private TextView tvMoves, tvLevel, tvMessage;
    private Button btnNewGame, btnNextLevel, btnShowHint;
    private ImageButton btnBack;

    private int currentLevel = 1;
    private int rows = 5;
    private int cols = 3;
    private int totalTiles;
    private int[] currentColors;
    private int[] solvedColors;
    private boolean[] fixed;
    private View[] tileViews;
    private int moves = 0;
    private boolean levelCompleted = false;
    private boolean hintMode = false;

    private final Random random = new Random();
    private int draggedFrom = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_color_shift, container, false);

        gridLayout = view.findViewById(R.id.grid_layout);
        tvMoves = view.findViewById(R.id.tv_moves);
        tvLevel = view.findViewById(R.id.tv_level);
        tvMessage = view.findViewById(R.id.tv_message);
        btnNewGame = view.findViewById(R.id.btn_new_game);
        btnNextLevel = view.findViewById(R.id.btn_next_level);
        btnShowHint = view.findViewById(R.id.btn_show_hint);
        btnBack = view.findViewById(R.id.btn_back);

        loadLevelProgress();
        initLevel();

        btnNewGame.setOnClickListener(v -> resetCurrentLevel());
        btnNextLevel.setOnClickListener(v -> goToNextLevel());
        btnShowHint.setOnClickListener(v -> showHint());
        btnBack.setOnClickListener(v -> requireActivity().onBackPressed());

        return view;
    }

    private void loadLevelProgress() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, 0);
        currentLevel = prefs.getInt(KEY_LEVEL, 1);
    }

    private void saveLevelProgress() {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, 0);
        prefs.edit().putInt(KEY_LEVEL, currentLevel).apply();
    }

    private void initLevel() {
        generateLevelData();
        totalTiles = rows * cols;
        solvedColors = generateGradient(totalTiles);
        currentColors = solvedColors.clone();
        shuffleUnfixed();

        moves = 0;
        levelCompleted = false;
        updateUI();
        createGrid();
        tvMessage.setVisibility(View.GONE);
        btnNextLevel.setVisibility(View.GONE);
        hintMode = false;
    }

    private void generateLevelData() {
        if (currentLevel == 1) {
            rows = 5;
            cols = 3;
            fixed = new boolean[rows * cols];
            // Фиксированные позиции: средний столбец
            int[] fixedPositions = {1, 4, 7, 10, 13};
            for (int pos : fixedPositions) {
                if (pos < fixed.length) fixed[pos] = true;
            }
        } else {
            rows = Math.min(5 + (currentLevel - 1) * 2, 12);
            cols = 3;
            fixed = new boolean[rows * cols];
            for (int i = 0; i < fixed.length; i++) {
                fixed[i] = (i % 3 == 0);
            }
        }
    }

    private int[] generateGradient(int count) {
        int startColor = Color.parseColor("#FFE93B");
        int endColor = Color.parseColor("#E84341");
        int[] colors = new int[count];
        for (int i = 0; i < count; i++) {
            float ratio = (float) i / (count - 1);
            colors[i] = interpolateColor(startColor, endColor, ratio);
        }
        return colors;
    }

    private int interpolateColor(int start, int end, float ratio) {
        int rStart = Color.red(start);
        int gStart = Color.green(start);
        int bStart = Color.blue(start);
        int rEnd = Color.red(end);
        int gEnd = Color.green(end);
        int bEnd = Color.blue(end);
        int r = (int) (rStart + (rEnd - rStart) * ratio);
        int g = (int) (gStart + (gEnd - gStart) * ratio);
        int b = (int) (bStart + (bEnd - bStart) * ratio);
        return Color.rgb(r, g, b);
    }

    private void shuffleUnfixed() {
        List<Integer> unfixedIndices = new ArrayList<>();
        for (int i = 0; i < totalTiles; i++) {
            if (!fixed[i]) unfixedIndices.add(i);
        }
        int[] unfixedColors = new int[unfixedIndices.size()];
        for (int i = 0; i < unfixedIndices.size(); i++) {
            unfixedColors[i] = currentColors[unfixedIndices.get(i)];
        }
        for (int i = unfixedColors.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int temp = unfixedColors[i];
            unfixedColors[i] = unfixedColors[j];
            unfixedColors[j] = temp;
        }
        for (int i = 0; i < unfixedIndices.size(); i++) {
            currentColors[unfixedIndices.get(i)] = unfixedColors[i];
        }
    }

    private void createGrid() {
        gridLayout.removeAllViews();
        gridLayout.setColumnCount(cols);
        gridLayout.setRowCount(rows);

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        float density = getResources().getDisplayMetrics().density;

        // Высота заголовка + статистика + кнопки в пикселях
        int topPanelHeight = (int) (140 * density);
        int bottomButtonsHeight = (int) (80 * density);
        int availableHeight = screenHeight - topPanelHeight - bottomButtonsHeight - (int)(20 * density);

        // Размер плитки: учитываем отступы
        int tileWidth = (screenWidth - (cols + 1) * 4) / cols;
        int tileHeight = (availableHeight - (rows + 1) * 4) / rows;
        int tileSize = Math.min(tileWidth, tileHeight);
        if (tileSize < 24) tileSize = 24;

        tileViews = new View[totalTiles];

        for (int i = 0; i < totalTiles; i++) {
            final int index = i;
            View tile;

            if (fixed[i]) {
                FrameLayout wrapper = new FrameLayout(getContext());
                wrapper.setBackgroundColor(currentColors[i]);
                View dot = new View(getContext());
                dot.setBackgroundResource(R.drawable.dot_black);
                int dotSize = Math.max(6, tileSize / 6);
                FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(dotSize, dotSize);
                dotParams.gravity = Gravity.CENTER;
                dot.setLayoutParams(dotParams);
                wrapper.addView(dot);
                tile = wrapper;
                tile.setOnTouchListener((v, event) -> true);
            } else {
                tile = new View(getContext());
                tile.setBackgroundColor(currentColors[i]);
                tile.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        if (levelCompleted) return false;
                        switch (event.getAction()) {
                            case MotionEvent.ACTION_DOWN:
                                draggedFrom = index;
                                return true;
                            case MotionEvent.ACTION_UP:
                                if (draggedFrom != -1) {
                                    int targetIndex = findTargetTile(event.getRawX(), event.getRawY());
                                    if (targetIndex != -1 && targetIndex != draggedFrom && !fixed[targetIndex]) {
                                        swapTiles(draggedFrom, targetIndex);
                                    }
                                    draggedFrom = -1;
                                }
                                return true;
                            default:
                                return false;
                        }
                    }
                });
            }

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = tileSize;
            params.height = tileSize;
            params.setMargins(2, 2, 2, 2);
            tile.setLayoutParams(params);

            gridLayout.addView(tile);
            tileViews[i] = tile;
        }
    }

    private int findTargetTile(float x, float y) {
        for (int i = 0; i < totalTiles; i++) {
            View tile = tileViews[i];
            if (tile == null) continue;
            int[] location = new int[2];
            tile.getLocationOnScreen(location);
            int left = location[0];
            int top = location[1];
            int right = left + tile.getWidth();
            int bottom = top + tile.getHeight();
            if (x >= left && x <= right && y >= top && y <= bottom) {
                return i;
            }
        }
        return -1;
    }

    private void swapTiles(int from, int to) {
        int tempColor = currentColors[from];
        currentColors[from] = currentColors[to];
        currentColors[to] = tempColor;

        updateTileAppearance(from);
        updateTileAppearance(to);

        moves++;
        updateUI();

        if (isPuzzleSolved()) {
            levelCompleted = true;
            tvMessage.setText("Правильно! Уровень пройден за " + moves + " ходов!");
            tvMessage.setVisibility(View.VISIBLE);
            btnNextLevel.setVisibility(View.VISIBLE);
            new Handler().postDelayed(() -> {
                if (levelCompleted && btnNextLevel.getVisibility() == View.VISIBLE) {
                    goToNextLevel();
                }
            }, 2000);
        }
    }

    private void updateTileAppearance(int index) {
        View tile = tileViews[index];
        if (fixed[index]) {
            if (tile instanceof FrameLayout) {
                ((FrameLayout) tile).setBackgroundColor(currentColors[index]);
            }
        } else {
            tile.setBackgroundColor(currentColors[index]);
        }
    }

    private boolean isPuzzleSolved() {
        for (int i = 0; i < totalTiles; i++) {
            if (currentColors[i] != solvedColors[i]) return false;
        }
        return true;
    }

    private void resetCurrentLevel() {
        currentColors = solvedColors.clone();
        shuffleUnfixed();
        moves = 0;
        levelCompleted = false;
        updateUI();
        for (int i = 0; i < totalTiles; i++) updateTileAppearance(i);
        tvMessage.setVisibility(View.GONE);
        btnNextLevel.setVisibility(View.GONE);
        hintMode = false;
        Toast.makeText(getContext(), "Уровень сброшен", Toast.LENGTH_SHORT).show();
    }

    private void goToNextLevel() {
        if (!levelCompleted) return;
        currentLevel++;
        saveLevelProgress();
        initLevel();
        Toast.makeText(getContext(), "Уровень " + currentLevel, Toast.LENGTH_SHORT).show();
    }

    private void showHint() {
        if (hintMode) return;
        hintMode = true;
        for (int i = 0; i < totalTiles; i++) {
            if (fixed[i]) continue;
            tileViews[i].setBackgroundColor(solvedColors[i]);
        }
        new Handler().postDelayed(() -> {
            for (int i = 0; i < totalTiles; i++) {
                updateTileAppearance(i);
            }
            hintMode = false;
            Toast.makeText(getContext(), "Подсказка скрыта", Toast.LENGTH_SHORT).show();
        }, 3000);
        Toast.makeText(getContext(), "Показываем правильный порядок на 3 секунды", Toast.LENGTH_SHORT).show();
    }

    private void updateUI() {
        tvMoves.setText("Ходы: " + moves);
        tvLevel.setText("Уровень " + currentLevel);
    }
}