package com.example.emotiondiary;

import android.app.AlertDialog;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class BalloonPoppingFragment extends Fragment implements BalloonGameView.GameListener {

    private BalloonGameView gameView;
    private TextView tvProgress;
    private ImageButton btnPause, btnSound, btnHelp, btnBack;

    private MediaPlayer backgroundMusic;
    private SoundPool soundPool;
    private int popSoundId;
    private boolean isMusicOn = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_balloon_popping, container, false);

        gameView = view.findViewById(R.id.balloon_game_view);
        tvProgress = view.findViewById(R.id.tv_progress);
        btnPause = view.findViewById(R.id.btn_pause);
        btnSound = view.findViewById(R.id.btn_sound);
        btnHelp = view.findViewById(R.id.btn_help);
        btnBack = view.findViewById(R.id.btn_back);

        gameView.setGameListener(this);

        // --- Фоновая музыка (очень тихо) ---
        backgroundMusic = MediaPlayer.create(requireContext(), R.raw.background_music);
        if (backgroundMusic != null) {
            backgroundMusic.setLooping(true);
            backgroundMusic.setVolume(0.3f, 0.3f); // очень тихо
            backgroundMusic.start();
        }

        // --- Звук лопания (нормальная громкость) ---
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(audioAttributes)
                .build();
        popSoundId = soundPool.load(requireContext(), R.raw.pop, 1);

        btnBack.setOnClickListener(v -> requireActivity().onBackPressed());
        btnPause.setOnClickListener(v -> {
            gameView.pauseGame();
            updatePauseButtonIcon();
        });
        btnSound.setOnClickListener(v -> toggleMusic());
        btnHelp.setOnClickListener(v -> showHelpDialog());

        updateUI();
        return view;
    }

    private void toggleMusic() {
        if (backgroundMusic != null) {
            if (isMusicOn) {
                backgroundMusic.pause();
                btnSound.setImageResource(R.drawable.ic_music_off);
            } else {
                backgroundMusic.start();
                btnSound.setImageResource(R.drawable.ic_music_on);
            }
            isMusicOn = !isMusicOn;
        }
    }

    private void updatePauseButtonIcon() {
        if (gameView.isPaused()) {
            btnPause.setImageResource(R.drawable.ic_play);
        } else {
            btnPause.setImageResource(R.drawable.ic_pause);
        }
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Как играть?")
                .setMessage("• Нажмите на пузыри, чтобы лопнуть их.\n" +
                        "• Попробуйте выбить целевой номер.\n" +
                        "• Сосредоточьтесь на звуках и движении.\n" +
                        "• Вдохни. Выдохни. Повтори.")
                .setPositiveButton("Понятно", null)
                .show();
    }

    private void updateUI() {
        tvProgress.setText(gameView.getCurrentProgress() + "/" + gameView.getTarget());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (gameView != null) {
            gameView.startGameLoop();
        }
        // Скрываем нижнее меню при входе в игру
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setBottomNavVisibility(false);
        }
        if (backgroundMusic != null && isMusicOn && !backgroundMusic.isPlaying()) {
            backgroundMusic.start();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (gameView != null) {
            gameView.stopGameLoop();
        }
        if (backgroundMusic != null && backgroundMusic.isPlaying()) {
            backgroundMusic.pause();
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        // Показываем нижнее меню при выходе из игры
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setBottomNavVisibility(true);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (backgroundMusic != null) {
            backgroundMusic.release();
            backgroundMusic = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }

    @Override
    public void onProgressChanged(int poppedOnLevel, int targetForLevel) {
        requireActivity().runOnUiThread(() ->
                tvProgress.setText(poppedOnLevel + "/" + targetForLevel));
    }

    @Override
    public void onLevelUp(int oldLevel, int oldTarget) {
        requireActivity().runOnUiThread(() -> {
            gameView.pauseGame();
            updatePauseButtonIcon();
            int nextTarget = oldTarget * 2;
            new AlertDialog.Builder(requireContext())
                    .setTitle("🎉 Поздравляем!")
                    .setMessage("Вы прошли уровень " + oldLevel + "!\n" +
                            "Цель следующего уровня: лопнуть " + nextTarget + " шариков.")
                    .setPositiveButton("Следующий уровень", (dialog, which) -> {
                        gameView.goToNextLevel();
                        if (gameView.isPaused()) {
                            gameView.pauseGame(); // снимаем паузу
                        }
                        updatePauseButtonIcon();
                        updateUI();
                    })
                    .setCancelable(false)
                    .show();
        });
    }

    @Override
    public void onBalloonPopped() {
        if (soundPool != null && popSoundId != 0) {
            soundPool.play(popSoundId, 1.0f, 1.0f, 1, 0, 1.0f);
        }
    }
}