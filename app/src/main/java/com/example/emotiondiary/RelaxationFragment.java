package com.example.emotiondiary;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class RelaxationFragment extends Fragment {

    private enum BreathState { INHALE, HOLD, EXHALE }

    private BreathState currentState = BreathState.INHALE;
    private boolean isRunning = false;
    private boolean isPaused = false;

    private TextView tvPhase, tvTimer, tvInstruction;
    private View circleView;
    private Button btnStart, btnPause, btnStop;

    private Handler handler = new Handler();
    private int secondsRemaining = 0;

    // Длительность фаз (в секундах) – можно настроить под свои предпочтения
    private final int inhaleTime = 4;
    private final int holdTime = 4;
    private final int exhaleTime = 4;

    private Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isRunning && !isPaused) {
                secondsRemaining--;
                updateTimerDisplay();

                if (secondsRemaining <= 0) {
                    moveToNextState();
                } else {
                    handler.postDelayed(this, 1000);
                }
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_relaxation, container, false);

        // Инициализация
        ImageButton btnBack = view.findViewById(R.id.btn_back);
        tvPhase = view.findViewById(R.id.tv_phase);
        tvTimer = view.findViewById(R.id.tv_timer);
        tvInstruction = view.findViewById(R.id.tv_instruction);
        circleView = view.findViewById(R.id.circle_view);
        btnStart = view.findViewById(R.id.btn_start);
        btnPause = view.findViewById(R.id.btn_pause);
        btnStop = view.findViewById(R.id.btn_stop);

        btnBack.setOnClickListener(v -> {
            stopExercise();
            if (getParentFragmentManager() != null) {
                getParentFragmentManager().popBackStack();
            }
        });

        btnStart.setOnClickListener(v -> startExercise());
        btnPause.setOnClickListener(v -> pauseExercise());
        btnStop.setOnClickListener(v -> stopExercise());

        // Начальное состояние
        resetToInhale();

        return view;
    }

    private void startExercise() {
        if (!isRunning) {
            isRunning = true;
            isPaused = false;
            btnStart.setEnabled(false);
            btnPause.setEnabled(true);
            btnStop.setEnabled(true);
            startCurrentState();
        } else if (isPaused) {
            isPaused = false;
            btnPause.setText("Пауза");
            handler.post(timerRunnable);
            resumeAnimation();
        }
    }

    private void pauseExercise() {
        if (isRunning && !isPaused) {
            isPaused = true;
            btnPause.setText("Продолжить");
            handler.removeCallbacks(timerRunnable);
            pauseAnimation();
        } else if (isRunning && isPaused) {
            // Продолжить
            isPaused = false;
            btnPause.setText("Пауза");
            handler.post(timerRunnable);
            resumeAnimation();
        }
    }

    private void stopExercise() {
        isRunning = false;
        isPaused = false;
        handler.removeCallbacks(timerRunnable);
        btnStart.setEnabled(true);
        btnPause.setEnabled(false);
        btnStop.setEnabled(false);
        btnPause.setText("Пауза");
        resetToInhale();
        stopAnimation();
    }

    private void resetToInhale() {
        currentState = BreathState.INHALE;
        secondsRemaining = inhaleTime;
        updatePhaseDisplay();
        updateTimerDisplay();
        updateInstruction("Сделайте глубокий вдох");
        // Устанавливаем начальный размер круга (маленький)
        circleView.setScaleX(0.5f);
        circleView.setScaleY(0.5f);
    }

    private void startCurrentState() {
        switch (currentState) {
            case INHALE:
                secondsRemaining = inhaleTime;
                updatePhaseDisplay();
                updateTimerDisplay();
                updateInstruction("Медленно вдыхайте");
                startInhaleAnimation();
                break;
            case HOLD:
                secondsRemaining = holdTime;
                updatePhaseDisplay();
                updateTimerDisplay();
                updateInstruction("Задержите дыхание");
                startHoldAnimation();
                break;
            case EXHALE:
                secondsRemaining = exhaleTime;
                updatePhaseDisplay();
                updateTimerDisplay();
                updateInstruction("Медленно выдыхайте");
                startExhaleAnimation();
                break;
        }
        handler.post(timerRunnable);
    }

    private void moveToNextState() {
        switch (currentState) {
            case INHALE:
                currentState = BreathState.HOLD;
                break;
            case HOLD:
                currentState = BreathState.EXHALE;
                break;
            case EXHALE:
                currentState = BreathState.INHALE;
                break;
        }
        startCurrentState();
    }

    private void updatePhaseDisplay() {
        String phaseText = "";
        switch (currentState) {
            case INHALE:
                phaseText = "Вдох";
                break;
            case HOLD:
                phaseText = "Задержка";
                break;
            case EXHALE:
                phaseText = "Выдох";
                break;
        }
        tvPhase.setText(phaseText);
    }

    private void updateTimerDisplay() {
        tvTimer.setText(String.valueOf(secondsRemaining));
    }

    private void updateInstruction(String text) {
        tvInstruction.setText(text);
    }

    // Анимации
    private ObjectAnimator scaleXAnimator, scaleYAnimator;

    private void startInhaleAnimation() {
        stopAnimation();
        // От маленького (0.5) до большого (1.5)
        scaleXAnimator = ObjectAnimator.ofFloat(circleView, "scaleX", 0.5f, 1.5f);
        scaleYAnimator = ObjectAnimator.ofFloat(circleView, "scaleY", 0.5f, 1.5f);
        setupAnimators(inhaleTime * 1000L);
        scaleXAnimator.start();
        scaleYAnimator.start();
    }

    private void startHoldAnimation() {
        stopAnimation();
        // Замираем на большом размере (1.5)
        circleView.setScaleX(1.5f);
        circleView.setScaleY(1.5f);
    }

    private void startExhaleAnimation() {
        stopAnimation();
        // От большого (1.5) до маленького (0.5)
        scaleXAnimator = ObjectAnimator.ofFloat(circleView, "scaleX", 1.5f, 0.5f);
        scaleYAnimator = ObjectAnimator.ofFloat(circleView, "scaleY", 1.5f, 0.5f);
        setupAnimators(exhaleTime * 1000L);
        scaleXAnimator.start();
        scaleYAnimator.start();
    }

    private void setupAnimators(long duration) {
        scaleXAnimator.setDuration(duration);
        scaleYAnimator.setDuration(duration);
        scaleXAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        scaleYAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
    }

    private void pauseAnimation() {
        if (scaleXAnimator != null && scaleXAnimator.isRunning()) {
            scaleXAnimator.pause();
        }
        if (scaleYAnimator != null && scaleYAnimator.isRunning()) {
            scaleYAnimator.pause();
        }
    }

    private void resumeAnimation() {
        if (scaleXAnimator != null && scaleXAnimator.isPaused()) {
            scaleXAnimator.resume();
        }
        if (scaleYAnimator != null && scaleYAnimator.isPaused()) {
            scaleYAnimator.resume();
        }
    }

    private void stopAnimation() {
        if (scaleXAnimator != null && scaleXAnimator.isRunning()) {
            scaleXAnimator.cancel();
        }
        if (scaleYAnimator != null && scaleYAnimator.isRunning()) {
            scaleYAnimator.cancel();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopExercise();
        handler.removeCallbacksAndMessages(null);
    }
}