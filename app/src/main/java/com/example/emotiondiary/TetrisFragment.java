package com.example.emotiondiary;

import android.os.Bundle;
import android.os.Handler;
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

public class TetrisFragment extends Fragment implements TetrisGameView.GameListener {

    private TetrisGameView gameView;
    private TextView tvScore, tvLines, tvLevel;
    private Button btnLeft, btnRight, btnDown, btnRotate, btnDrop, btnPause, btnNewGame;
    private ImageButton btnBack;
    private Handler handler = new Handler();
    private Runnable gameLoop;

    private boolean isGameRunning = false;
    private Bundle savedState; // для восстановления после поворота экрана

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tetris, container, false);

        gameView = view.findViewById(R.id.tetris_game_view);
        tvScore = view.findViewById(R.id.tv_score);
        tvLines = view.findViewById(R.id.tv_lines);
        tvLevel = view.findViewById(R.id.tv_level);
        btnLeft = view.findViewById(R.id.btn_left);
        btnRight = view.findViewById(R.id.btn_right);
        btnDown = view.findViewById(R.id.btn_down);
        btnRotate = view.findViewById(R.id.btn_rotate);
        btnDrop = view.findViewById(R.id.btn_drop);
        btnPause = view.findViewById(R.id.btn_pause);
        btnNewGame = view.findViewById(R.id.btn_new_game);
        btnBack = view.findViewById(R.id.btn_back);

        gameView.setGameListener(this);

        // Кнопки управления
        btnLeft.setOnClickListener(v -> gameView.moveLeft());
        btnRight.setOnClickListener(v -> gameView.moveRight());
        btnDown.setOnClickListener(v -> gameView.moveDown());
        btnRotate.setOnClickListener(v -> gameView.rotate());
        btnDrop.setOnClickListener(v -> gameView.dropDown());
        btnPause.setOnClickListener(v -> {
            gameView.pause();
            btnPause.setText(gameView.isPaused() ? "Продолжить" : "Пауза");
        });
        btnNewGame.setOnClickListener(v -> {
            gameView.newGame();
            btnPause.setText("Пауза");
            isGameRunning = true;
            handler.removeCallbacks(gameLoop);
            handler.post(gameLoop);
        });
        btnBack.setOnClickListener(v -> requireActivity().onBackPressed());

        gameLoop = new Runnable() {
            @Override
            public void run() {
                if (!gameView.isGameOver() && !gameView.isPaused()) {
                    gameView.moveDown();
                }
                handler.postDelayed(this, getFallDelay());
            }
        };

        // Восстанавливаем состояние, если есть
        if (savedInstanceState != null) {
            gameView.restoreState(savedInstanceState);
            if (!gameView.isGameOver()) {
                isGameRunning = true;
                handler.post(gameLoop);
            }
        } else {
            gameView.newGame();
            isGameRunning = true;
            handler.post(gameLoop);
        }

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (gameView != null) {
            gameView.saveState(outState);
        }
    }

    private int getFallDelay() {
        int level = gameView.getLevel();
        // Ещё медленнее: начальная 800 мс, минимальная 250 мс, шаг 15 мс
        return Math.max(250, 800 - (level - 1) * 15);
    }

    @Override
    public void onScoreChanged(int score, int lines, int level) {
        tvScore.setText(String.valueOf(score));
        tvLines.setText(String.valueOf(lines));
        tvLevel.setText(String.valueOf(level));
        // Обновляем задержку
        handler.removeCallbacks(gameLoop);
        handler.postDelayed(gameLoop, getFallDelay());
    }

    @Override
    public void onGameOver() {
        Toast.makeText(getContext(), "Игра окончена! Очки: " + gameView.getScore(), Toast.LENGTH_LONG).show();
        btnPause.setEnabled(false);
        isGameRunning = false;
        handler.removeCallbacks(gameLoop);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(gameLoop);
        // При паузе фрагмента не сбрасываем игру, просто останавливаем таймер
    }

    @Override
    public void onResume() {
        super.onResume();
        if (gameView != null && !gameView.isGameOver() && !gameView.isPaused()) {
            handler.post(gameLoop);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(gameLoop);
    }
}