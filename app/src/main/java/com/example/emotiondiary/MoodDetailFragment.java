package com.example.emotiondiary;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.emotiondiary.entities.MoodEntry;
import com.example.emotiondiary.repository.AppRepository;
import com.example.emotiondiary.utils.Dialogs;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;

public class MoodDetailFragment extends Fragment {

    private static final String TAG = "MoodDetailFragment";
    private AppRepository repository;
    private TextInputEditText etTitle, etDescription;
    private Button btnSave, btnDelete;
    private ImageButton btnBack;
    private LinearLayout photosContainer;
    private Button btnTakePhoto, btnPickPhotos;

    // Аудио элементы (упрощённые)
    private Button btnRecordAudio;
    private LinearLayout audioPlayLayout;
    private ImageButton btnPlayAudio, btnDeleteAudio;
    private TextView tvAudioStatus;
    private LinearLayout visualizerLayout;
    private List<View> visualizerBars = new ArrayList<>();
    private static final int VISUALIZER_BARS_COUNT = 20;

    private static final String ARG_DAY = "day";
    private static final String ARG_MONTH = "month";
    private static final String ARG_YEAR = "year";
    private static final String ARG_MOOD_TYPE = "mood_type";
    private static final String ARG_SOURCE_FRAGMENT = "source_fragment";
    private static final String ARG_MOOD_ENTRY_ID = "mood_entry_id";

    private int day, month, year;
    private String moodType;
    private String sourceFragment;
    private int moodEntryId = -1;
    private MoodEntry existingEntry;

    private List<String> imagePaths = new ArrayList<>();
    private String currentPhotoPath;

    private MediaRecorder mediaRecorder;
    private MediaPlayer mediaPlayer;
    private String audioFilePath;
    private boolean isRecording = false;
    private Timer amplitudeTimer;

    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_PICK_IMAGES = 102;
    private static final int REQUEST_RECORD_AUDIO = 103;

    private static final long MIN_RECORDING_DURATION = 1000;
    private long recordingStartTime = 0;

    public static MoodDetailFragment newInstance(int day, int month, int year, String moodType, String sourceFragment) {
        MoodDetailFragment fragment = new MoodDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_DAY, day);
        args.putInt(ARG_MONTH, month);
        args.putInt(ARG_YEAR, year);
        args.putString(ARG_MOOD_TYPE, moodType);
        args.putString(ARG_SOURCE_FRAGMENT, sourceFragment);
        args.putInt(ARG_MOOD_ENTRY_ID, -1);
        fragment.setArguments(args);
        return fragment;
    }

    public static MoodDetailFragment newInstanceForEdit(int moodEntryId, int day, int month, int year, String moodType, String sourceFragment) {
        MoodDetailFragment fragment = new MoodDetailFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_DAY, day);
        args.putInt(ARG_MONTH, month);
        args.putInt(ARG_YEAR, year);
        args.putString(ARG_MOOD_TYPE, moodType);
        args.putString(ARG_SOURCE_FRAGMENT, sourceFragment);
        args.putInt(ARG_MOOD_ENTRY_ID, moodEntryId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            day = getArguments().getInt(ARG_DAY, 0);
            month = getArguments().getInt(ARG_MONTH, 0);
            year = getArguments().getInt(ARG_YEAR, 0);
            moodType = getArguments().getString(ARG_MOOD_TYPE, "");
            sourceFragment = getArguments().getString(ARG_SOURCE_FRAGMENT, "diary");
            moodEntryId = getArguments().getInt(ARG_MOOD_ENTRY_ID, -1);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_mood_detail, container, false);
        initViews(view);
        setupPhotoButtons();
        setupAudioRecording();
        setupListeners();
        initializeRepository();

        if (moodEntryId != -1) {
            btnDelete.setVisibility(View.VISIBLE);
            loadExistingMoodEntry();
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        updatePhotosDisplay();
        updateAudioUI();

        return view;
    }

    private void initViews(View view) {
        etTitle = view.findViewById(R.id.et_title);
        etDescription = view.findViewById(R.id.et_description);
        btnSave = view.findViewById(R.id.btn_save);
        btnDelete = view.findViewById(R.id.btn_delete);
        btnBack = view.findViewById(R.id.btn_back);
        photosContainer = view.findViewById(R.id.photos_container);
        btnTakePhoto = view.findViewById(R.id.btn_take_photo);
        btnPickPhotos = view.findViewById(R.id.btn_pick_photos);

        btnRecordAudio = view.findViewById(R.id.btn_record_audio);
        audioPlayLayout = view.findViewById(R.id.audio_play_layout);
        btnPlayAudio = view.findViewById(R.id.btn_play_audio);
        btnDeleteAudio = view.findViewById(R.id.btn_delete_audio);
        tvAudioStatus = view.findViewById(R.id.tv_audio_status);
        visualizerLayout = view.findViewById(R.id.visualizer_layout);

        // Создаём полоски визуализатора
        visualizerLayout.removeAllViews();
        visualizerBars.clear();
        for (int i = 0; i < VISUALIZER_BARS_COUNT; i++) {
            View bar = new View(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, 8, 1f);
            params.setMargins(2, 0, 2, 0);
            bar.setLayoutParams(params);
            bar.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.audio_bar_color));
            visualizerLayout.addView(bar);
            visualizerBars.add(bar);
        }
    }

    private void setupPhotoButtons() {
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndTakePhoto());
        btnPickPhotos.setOnClickListener(v -> pickImagesFromGallery());
    }

    private void setupAudioRecording() {
        // Долгое нажатие на кнопку записи = начало записи, отпускание = остановка
        btnRecordAudio.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startRecording();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    stopRecording();
                    break;
            }
            return true;
        });

        btnPlayAudio.setOnClickListener(v -> playAudio());
        btnDeleteAudio.setOnClickListener(v -> confirmDeleteAudio());
    }

    private void startRecording() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
            return;
        }
        try {
            if (audioFilePath != null) {
                new File(audioFilePath).delete();
                audioFilePath = null;
            }
            File audioDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_MUSIC);
            if (audioDir != null && !audioDir.exists()) audioDir.mkdirs();
            audioFilePath = audioDir.getAbsolutePath() + File.separator + "audio_" + System.currentTimeMillis() + ".mp4";

            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setOutputFile(audioFilePath);
            mediaRecorder.prepare();
            mediaRecorder.start();
            isRecording = true;
            recordingStartTime = System.currentTimeMillis();

            requireActivity().runOnUiThread(() -> {
                btnRecordAudio.setText("Отпустите для остановки...");
                visualizerLayout.setVisibility(View.VISIBLE);
                tvAudioStatus.setText("Запись...");
            });

            amplitudeTimer = new Timer();
            amplitudeTimer.schedule(new TimerTask() {
                @Override
                public void run() {
                    if (isRecording && mediaRecorder != null) {
                        try {
                            int amplitude = mediaRecorder.getMaxAmplitude();
                            float normalized = Math.min(1f, amplitude / 8000f);
                            updateVisualizer(normalized);
                        } catch (IllegalStateException e) {
                            // игнорируем
                        }
                    }
                }
            }, 0, 100);
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Ошибка начала записи", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopRecording() {
        if (!isRecording) return;

        if (amplitudeTimer != null) {
            amplitudeTimer.cancel();
            amplitudeTimer = null;
        }

        long duration = System.currentTimeMillis() - recordingStartTime;
        if (mediaRecorder != null) {
            try {
                mediaRecorder.stop();
            } catch (RuntimeException e) {
                Log.e(TAG, "Stop error: " + e.getMessage());
                new File(audioFilePath).delete();
                audioFilePath = null;
            }
            mediaRecorder.release();
            mediaRecorder = null;
        }
        isRecording = false;

        requireActivity().runOnUiThread(() -> {
            btnRecordAudio.setText("Записать голос");
            visualizerLayout.setVisibility(View.GONE);
        });

        if (duration < MIN_RECORDING_DURATION) {
            if (audioFilePath != null) {
                new File(audioFilePath).delete();
                audioFilePath = null;
            }
            requireActivity().runOnUiThread(() -> {
                tvAudioStatus.setText("Запись отменена (слишком короткая)");
                updateAudioUI();
            });
            Toast.makeText(getContext(), "Запись слишком короткая", Toast.LENGTH_SHORT).show();
        } else {
            File audioFile = new File(audioFilePath);
            if (audioFile.exists() && audioFile.length() > 0) {
                Log.d(TAG, "Audio saved: " + audioFilePath);
                requireActivity().runOnUiThread(() -> {
                    tvAudioStatus.setText("Запись сохранена");
                    updateAudioUI();
                });
                Toast.makeText(getContext(), "Запись сохранена", Toast.LENGTH_SHORT).show();
            } else {
                Log.e(TAG, "Audio file missing: " + audioFilePath);
                audioFilePath = null;
                requireActivity().runOnUiThread(() -> {
                    tvAudioStatus.setText("Ошибка записи");
                    updateAudioUI();
                });
                Toast.makeText(getContext(), "Ошибка записи, попробуйте снова", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateVisualizer(float level) {
        requireActivity().runOnUiThread(() -> {
            int maxHeight = 48;
            for (int i = 0; i < visualizerBars.size(); i++) {
                View bar = visualizerBars.get(i);
                float multiplier = (float) i / visualizerBars.size();
                float heightFactor = level * (1f - multiplier * 0.3f);
                int height = Math.max(4, (int) (maxHeight * Math.min(1f, heightFactor)));
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) bar.getLayoutParams();
                params.height = height;
                bar.setLayoutParams(params);
            }
        });
    }

    private void playAudio() {
        if (audioFilePath == null) {
            Toast.makeText(getContext(), "Нет аудиозаписи", Toast.LENGTH_SHORT).show();
            return;
        }
        File audioFile = new File(audioFilePath);
        if (!audioFile.exists() || audioFile.length() == 0) {
            Toast.makeText(getContext(), "Файл записи не найден", Toast.LENGTH_SHORT).show();
            audioFilePath = null;
            updateAudioUI();
            return;
        }
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(audioFilePath);
            mediaPlayer.prepare();
            mediaPlayer.start();
            btnPlayAudio.setImageResource(R.drawable.ic_pause);
            tvAudioStatus.setText("Воспроизведение...");
            mediaPlayer.setOnCompletionListener(mp -> {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        btnPlayAudio.setImageResource(R.drawable.ic_play);
                        tvAudioStatus.setText("Запись сохранена");
                    });
                }
                mediaPlayer.release();
                mediaPlayer = null;
            });
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(getContext(), "Ошибка воспроизведения", Toast.LENGTH_SHORT).show();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        btnPlayAudio.setImageResource(R.drawable.ic_play);
                        tvAudioStatus.setText("Запись сохранена");
                    });
                }
                mediaPlayer.release();
                mediaPlayer = null;
                return true;
            });
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Ошибка воспроизведения: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDeleteAudio() {
        Dialogs.showConfirmDialog(
                requireContext(),
                "Удаление голосовой заметки",
                "Вы уверены, что хотите удалить эту запись?",
                new Dialogs.OnConfirmListener() {
                    @Override
                    public void onConfirm() {
                        deleteAudio();
                    }
                    @Override
                    public void onCancel() { }
                }
        );
    }

    private void deleteAudio() {
        if (audioFilePath != null) {
            new File(audioFilePath).delete();
            audioFilePath = null;
        }
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        updateAudioUI();
        Toast.makeText(getContext(), "Голосовое сообщение удалено", Toast.LENGTH_SHORT).show();
    }

    private void updateAudioUI() {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            boolean hasAudio = (audioFilePath != null && new File(audioFilePath).exists());
            Log.d(TAG, "updateAudioUI: hasAudio=" + hasAudio);
            if (hasAudio) {
                btnRecordAudio.setVisibility(View.GONE);
                audioPlayLayout.setVisibility(View.VISIBLE);
                tvAudioStatus.setText("Запись сохранена");
                btnPlayAudio.setImageResource(R.drawable.ic_play);
                Log.d(TAG, "Showing audio controls");
            } else {
                audioFilePath = null;
                btnRecordAudio.setVisibility(View.VISIBLE);
                audioPlayLayout.setVisibility(View.GONE);
                tvAudioStatus.setText("Нет записи");
                Log.d(TAG, "Showing record button");
            }
        });
    }

    // ---------- ФОТО (без изменений) ----------
    private void checkCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_IMAGE_CAPTURE);
        } else {
            dispatchTakePictureIntent();
        }
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(requireContext().getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFileInPictures();
            } catch (IOException e) {
                Toast.makeText(getContext(), "Ошибка создания файла", Toast.LENGTH_SHORT).show();
                return;
            }
            if (photoFile != null) {
                currentPhotoPath = photoFile.getAbsolutePath();
                Uri photoUri = FileProvider.getUriForFile(requireContext(),
                        requireContext().getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private File createImageFileInPictures() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "IMG_" + timeStamp + "_";
        File storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (storageDir != null && !storageDir.exists()) storageDir.mkdirs();
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void pickImagesFromGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, "Выберите изображения"), REQUEST_PICK_IMAGES);
    }

    private String saveImageToInternalStorage(Uri sourceUri) {
        try (InputStream inputStream = requireContext().getContentResolver().openInputStream(sourceUri)) {
            if (inputStream == null) return null;
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            String imageFileName = "IMG_" + timeStamp + ".jpg";
            File storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (storageDir != null && !storageDir.exists()) storageDir.mkdirs();
            File destFile = new File(storageDir, imageFileName);
            try (FileOutputStream outputStream = new FileOutputStream(destFile)) {
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }
            }
            return destFile.getAbsolutePath();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void addPhoto(String filePath) {
        if (imagePaths.size() >= 10) {
            Toast.makeText(getContext(), "Максимум 10 фото", Toast.LENGTH_SHORT).show();
            return;
        }
        File imgFile = new File(filePath);
        if (imgFile.exists()) {
            imagePaths.add(filePath);
            updatePhotosDisplay();
        }
    }

    private void updatePhotosDisplay() {
        photosContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getContext());
        for (int i = 0; i < imagePaths.size(); i++) {
            View photoItem = inflater.inflate(R.layout.item_photo_thumbnail, photosContainer, false);
            ImageView ivThumb = photoItem.findViewById(R.id.iv_thumbnail);
            ImageButton btnRemove = photoItem.findViewById(R.id.btn_remove_photo);

            File imgFile = new File(imagePaths.get(i));
            if (imgFile.exists()) {
                ivThumb.setImageURI(Uri.fromFile(imgFile));
            } else {
                ivThumb.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            final int position = i;
            ivThumb.setOnClickListener(v -> openFullScreenImage(position));
            btnRemove.setOnClickListener(v -> {
                File toDelete = new File(imagePaths.get(position));
                if (toDelete.exists()) toDelete.delete();
                imagePaths.remove(position);
                updatePhotosDisplay();
            });
            photosContainer.addView(photoItem);
        }
    }

    private void openFullScreenImage(int position) {
        if (position < 0 || position >= imagePaths.size()) return;
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setBottomNavVisibility(false);
        }
        FullScreenImageFragment fragment = FullScreenImageFragment.newInstance(imagePaths, position);
        getActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == Activity.RESULT_OK) {
            if (currentPhotoPath != null) {
                addPhoto(currentPhotoPath);
                currentPhotoPath = null;
            }
        } else if (requestCode == REQUEST_PICK_IMAGES && resultCode == Activity.RESULT_OK) {
            if (data != null) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    for (int i = 0; i < count; i++) {
                        Uri uri = data.getClipData().getItemAt(i).getUri();
                        String path = saveImageToInternalStorage(uri);
                        if (path != null) addPhoto(path);
                    }
                } else if (data.getData() != null) {
                    Uri uri = data.getData();
                    String path = saveImageToInternalStorage(uri);
                    if (path != null) addPhoto(path);
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_IMAGE_CAPTURE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                dispatchTakePictureIntent();
            } else {
                Toast.makeText(getContext(), "Разрешение на камеру отклонено", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startRecording();
            } else {
                Toast.makeText(getContext(), "Разрешение на микрофон отклонено", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadExistingMoodEntry() {
        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();
                if (moodEntryId != -1) {
                    existingEntry = app.getRepository().getMoodById(moodEntryId);
                } else {
                    existingEntry = app.getRepository().getMoodByDate(day, month, year);
                }
                if (getActivity() != null && existingEntry != null) {
                    getActivity().runOnUiThread(() -> {
                        etTitle.setText(existingEntry.getTitle() != null ? existingEntry.getTitle() : "");
                        etDescription.setText(existingEntry.getDescription() != null ? existingEntry.getDescription() : "");
                        if (moodType == null || moodType.isEmpty()) moodType = existingEntry.getMoodType();

                        List<String> paths = existingEntry.getImagePaths();
                        if (paths != null) {
                            imagePaths.clear();
                            for (String p : paths) {
                                File file = new File(p);
                                if (file.exists()) {
                                    imagePaths.add(p);
                                }
                            }
                            updatePhotosDisplay();
                        }

                        audioFilePath = existingEntry.getAudioPath();
                        updateAudioUI();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading existing mood entry: " + e.getMessage());
            }
        }).start();
    }

    private void saveMoodEntry() {
        if (repository == null) initializeRepository();
        if (repository == null) { showError("Хранилище не доступно"); return; }
        if (moodType == null || moodType.isEmpty()) { showError("Тип настроения не указан"); return; }

        String rawTitle = etTitle.getText().toString().trim();
        String rawDescription = etDescription.getText().toString().trim();
        final String finalTitle = rawTitle;
        final String finalDescription = rawDescription.isEmpty() ? "Без описания" : rawDescription;
        final List<String> finalImagePaths = new ArrayList<>(imagePaths);
        final String finalAudioPath = audioFilePath;

        new Thread(() -> {
            try {
                MoodEntry entry;
                if (moodEntryId != -1) {
                    entry = repository.getMoodById(moodEntryId);
                } else {
                    entry = repository.getMoodByDate(day, month, year);
                }
                if (entry != null) {
                    entry.setTitle(finalTitle);
                    entry.setDescription(finalDescription);
                    entry.setMoodType(moodType);
                    entry.setImagePaths(finalImagePaths);
                    entry.setAudioPath(finalAudioPath);
                    repository.updateMood(entry);
                } else {
                    entry = new MoodEntry(day, month, year, moodType, finalTitle, finalDescription,
                            finalImagePaths, finalAudioPath);
                    repository.insertMood(entry);
                }
                runOnUiThread(() -> {
                    showToast("Сохранено!");
                    navigateBackToSource();
                });
            } catch (Exception e) {
                Log.e(TAG, "Save error", e);
                runOnUiThread(() -> showError("Ошибка сохранения"));
            }
        }).start();
    }

    private void showDeleteConfirmationDialog() {
        Dialogs.showConfirmDialog(
                requireContext(),
                "Удаление записи",
                "Вы точно хотите удалить запись настроения за " + day + "." + (month + 1) + "." + year + "?",
                new Dialogs.OnConfirmListener() {
                    @Override
                    public void onConfirm() { deleteMoodEntry(); }
                    @Override
                    public void onCancel() { }
                }
        );
    }

    private void deleteMoodEntry() {
        new Thread(() -> {
            try {
                MainApplication app = (MainApplication) requireContext().getApplicationContext();
                app.getRepository().deleteMoodByDate(day, month, year);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Запись настроения удалена", Toast.LENGTH_SHORT).show();
                        navigateBackToSource();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error deleting mood entry: " + e.getMessage());
            }
        }).start();
    }

    private void navigateBackToSource() {
        try {
            if (getActivity() != null) {
                if ("calendar".equals(sourceFragment)) {
                    navigateToCalendarWithMonth();
                } else {
                    DiaryFragment diaryFragment = new DiaryFragment();
                    getActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, diaryFragment)
                            .commit();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error navigating back: " + e.getMessage());
            if (getParentFragmentManager() != null) {
                getParentFragmentManager().popBackStack();
            }
        }
    }

    private void navigateToCalendarWithMonth() {
        try {
            CalendarFragment calendarFragment = new CalendarFragment();
            Bundle args = new Bundle();
            args.putInt("selected_year", year);
            args.putInt("selected_month", month);
            calendarFragment.setArguments(args);
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, calendarFragment)
                        .commit();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error navigating to calendar", e);
        }
    }

    private void initializeRepository() {
        if (getContext() != null) {
            MainApplication app = (MainApplication) getContext().getApplicationContext();
            repository = app.getRepository();
        }
    }

    private void runOnUiThread(Runnable action) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private void showError(String message) {
        Log.e(TAG, "Error: " + message);
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> navigateBackToSource());
        btnSave.setOnClickListener(v -> saveMoodEntry());
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());
    }

    @Override
    public void onPause() {
        super.onPause();
        if (isRecording) stopRecording();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}