package com.example.emotiondiary;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import java.util.Random;

public class BlockBusterFragment extends Fragment implements GameView.GameListener {

    private static final String TAG = "BlockBusterFragment";
    private static final String PREFS_NAME = "game_prefs";
    private static final String HIGH_SCORE_KEY = "high_score_block_buster";

    private GameView gameView;
    private TextView tvScore, tvHighScore, tvMessage, tvLives;
    private Button btnStart, btnPause;
    private ImageButton btnBack;

    private SharedPreferences prefs;
    private int highScore = 0;
    private Handler gameHandler = new Handler();
    private Random random = new Random();

    private View rootView; // Добавим это поле

    private String[] motivationalMessages = {
            "Отличная игра! Вы делаете успехи!",
            "Ваши рефлексы становятся лучше!",
            "Отличный результат! Продолжайте в том же духе!",
            "Вы справляетесь замечательно!",
            "Каждая игра делает вас внимательнее!",
            "Отличная концентрация!",
            "Вы становитесь более собранным!",
            "Превосходно! Не сдавайтесь!",
            "Ваши старания восхищают!",
            "Вы делаете это лучше с каждой игрой!"
    };

    private String[] newRecordMessages = {
            "🎉 НОВЫЙ РЕКОРД! Вы просто невероятны!",
            "🌟 БРАВО! Вы превзошли себя!",
            "🏆 УРА! Вы установили новый рекорд!",
            "✨ ПОТРЯСАЮЩЕ! Вы бьете все рекорды!",
            "👏 ВОСХИТИТЕЛЬНО! Вы становитесь лучше!"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Сохраняем rootView в поле класса
        rootView = inflater.inflate(R.layout.fragment_block_buster_game, container, false);

        // Инициализация SharedPreferences
        prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        highScore = prefs.getInt(HIGH_SCORE_KEY, 0);

        initViews(rootView); // Передаем rootView
        setupClickListeners();

        return rootView;
    }

    private void initViews(View view) {
        gameView = view.findViewById(R.id.game_view);
        tvScore = view.findViewById(R.id.tv_score);
        tvHighScore = view.findViewById(R.id.tv_high_score);
        tvMessage = view.findViewById(R.id.tv_message);
        tvLives = view.findViewById(R.id.tv_lives);
        btnStart = view.findViewById(R.id.btn_start);
        btnPause = view.findViewById(R.id.btn_pause);
        btnBack = view.findViewById(R.id.btn_back);

        // Устанавливаем текущий рекорд
        tvHighScore.setText(String.valueOf(highScore));
        tvLives.setText("❤️ × 3");

        // Настраиваем слушатель событий игры
        gameView.setGameListener(this);

        // Показываем случайное мотивационное сообщение
        showRandomMotivationalMessage();
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> {
            stopGame();
            if (getParentFragmentManager() != null) {
                getParentFragmentManager().popBackStack();
            }
        });

        btnStart.setOnClickListener(v -> {
            if (!gameView.isGameRunning()) {
                startGame();
            } else if (gameView.isGameOver()) {
                restartGame();
            } else if (gameView.isPaused()) {
                resumeGame();
            } else {
                // Игра уже запущена
                Toast.makeText(getContext(), "Игра уже запущена!", Toast.LENGTH_SHORT).show();
            }
        });

        btnPause.setOnClickListener(v -> {
            if (gameView.isGameRunning()) {
                if (gameView.isPaused()) {
                    resumeGame();
                } else {
                    pauseGame();
                }
            } else {
                Toast.makeText(getContext(), "Сначала запустите игру!", Toast.LENGTH_SHORT).show();
            }
        });

        // Кнопки управления - используем rootView вместо view
        rootView.findViewById(R.id.btn_left).setOnTouchListener(new View.OnTouchListener() {
            private Runnable moveLeftRunnable = new Runnable() {
                @Override
                public void run() {
                    if (gameView.isGameRunning() && !gameView.isPaused() && !gameView.isGameOver()) {
                        // Получаем текущую позицию платформы и двигаем влево
                        float currentX = gameView.getPaddleX();
                        float newX = currentX - 30; // сдвиг влево на 30 пикселей
                        gameView.movePaddle(newX);
                        gameHandler.postDelayed(this, 16);
                    }
                }
            };

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        gameHandler.post(moveLeftRunnable);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        gameHandler.removeCallbacks(moveLeftRunnable);
                        break;
                }
                return true;
            }
        });

        rootView.findViewById(R.id.btn_right).setOnTouchListener(new View.OnTouchListener() {
            private Runnable moveRightRunnable = new Runnable() {
                @Override
                public void run() {
                    if (gameView.isGameRunning() && !gameView.isPaused() && !gameView.isGameOver()) {
                        // Получаем текущую позицию платформы и двигаем вправо
                        float currentX = gameView.getPaddleX();
                        float newX = currentX + 30; // сдвиг вправо на 30 пикселей
                        gameView.movePaddle(newX);
                        gameHandler.postDelayed(this, 16);
                    }
                }
            };

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        gameHandler.post(moveRightRunnable);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        gameHandler.removeCallbacks(moveRightRunnable);
                        break;
                }
                return true;
            }
        });
    }

    private void startGame() {
        gameView.resetGame();
        gameView.setGameRunning(true);
        gameView.setPaused(false);

        btnStart.setText("Перезапуск");
        btnPause.setText("Пауза");
        btnPause.setEnabled(true);

        // Запуск игрового цикла
        gameHandler.post(gameLoop);

        showMessage("Игра началась! Удачи! 🎮");
    }

    private void restartGame() {
        gameView.resetGame();
        gameView.setGameRunning(true);
        gameView.setPaused(false);

        btnStart.setText("Перезапуск");
        btnPause.setText("Пауза");
        btnPause.setEnabled(true);

        showMessage("Новая игра! Удачи!");
    }

    private void pauseGame() {
        gameView.setPaused(true);
        btnPause.setText("Продолжить");
        showMessage("Игра на паузе");
    }

    private void resumeGame() {
        gameView.setPaused(false);
        btnPause.setText("Пауза");
        showMessage("Игра продолжается!");
    }

    private void stopGame() {
        gameView.setGameRunning(false);
        gameHandler.removeCallbacks(gameLoop);
    }

    private Runnable gameLoop = new Runnable() {
        @Override
        public void run() {
            if (gameView.isGameRunning() && !gameView.isPaused() && !gameView.isGameOver()) {
                gameView.update();
            }
            gameHandler.postDelayed(this, 16); // ~60 FPS
        }
    };

    // Реализация методов GameListener
    @Override
    public void onScoreChanged(int score) {
        requireActivity().runOnUiThread(() -> {
            tvScore.setText(String.valueOf(score));
            tvLives.setText("❤️ × " + gameView.getLives());

            // Проверяем, побит ли рекорд
            if (score > highScore) {
                highScore = score;
                tvHighScore.setText(String.valueOf(highScore));
                prefs.edit().putInt(HIGH_SCORE_KEY, highScore).apply();

                // Показываем сообщение о новом рекорде
                String message = newRecordMessages[random.nextInt(newRecordMessages.length)];
                showMessageWithDuration(message, 3000);
            }
        });
    }

    @Override
    public void onLifeLost(int lives) {
        requireActivity().runOnUiThread(() -> {
            tvLives.setText("❤️ × " + lives);

            if (lives > 0) {
                showMessageWithDuration("Будьте внимательнее! Осталось жизней: " + lives, 2000);
            }
        });
    }

    @Override
    public void onGameOver() {
        requireActivity().runOnUiThread(() -> {
            btnPause.setEnabled(false);

            int finalScore = gameView.getScore();
            if (finalScore > highScore) {
                showMessage("🎉 ВАУ! Вы установили новый рекорд: " + finalScore + " очков!");
            } else if (finalScore >= highScore * 0.8) {
                showMessage("Отличная игра! Вы были очень близки к рекорду!");
            } else {
                showMessage("Хорошая игра! Следующий раз будет ещё лучше!");
            }

            // Показываем мотивационное сообщение
            gameHandler.postDelayed(() -> {
                showRandomMotivationalMessage();
            }, 4000);
        });
    }

    @Override
    public void onGameStarted() {
        requireActivity().runOnUiThread(() -> {
            showMessage("Удачи! Разбейте все блоки!");
        });
    }

    @Override
    public void onBlockDestroyed(int blocksLeft) {
        requireActivity().runOnUiThread(() -> {
            if (random.nextInt(10) == 0) { // 10% шанс
                String[] blockMessages = {"Отлично!", "Еще один!", "Превосходно!", "Молодец!"};
                String message = blockMessages[random.nextInt(blockMessages.length)];
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }

            if (blocksLeft == 0) {
                showMessage("🎉 Уровень пройден! +100 очков!");
            }
        });
    }

    private void showMessage(String message) {
        if (tvMessage != null) {
            tvMessage.setText(message);
        }
    }

    private void showMessageWithDuration(String message, long duration) {
        requireActivity().runOnUiThread(() -> {
            if (tvMessage != null) {
                tvMessage.setText(message);

                gameHandler.postDelayed(() -> {
                    if (tvMessage != null && tvMessage.getText().toString().equals(message)) {
                        showRandomMotivationalMessage();
                    }
                }, duration);
            }
        });
    }

    private void showRandomMotivationalMessage() {
        if (tvMessage != null) {
            String message = motivationalMessages[random.nextInt(motivationalMessages.length)];
            tvMessage.setText(message);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (gameView.isGameRunning() && !gameView.isPaused()) {
            pauseGame();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Обновляем рекорд при возвращении
        highScore = prefs.getInt(HIGH_SCORE_KEY, 0);
        tvHighScore.setText(String.valueOf(highScore));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopGame();
        gameHandler.removeCallbacksAndMessages(null);
    }
}