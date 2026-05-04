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
import androidx.appcompat.app.AlertDialog;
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

public class MoodDetailFragment extends Fragment {

    private static final String TAG = "MoodDetailFragment";
    private AppRepository repository;
    private TextInputEditText etTitle, etDescription;
    private Button btnSave, btnDelete;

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

    // Фото
    private LinearLayout photosContainer;
    private List<Uri> selectedImageUris = new ArrayList<>();
    private List<String> imagePaths = new ArrayList<>();
    private Uri cameraPhotoUri;
    private File cameraPhotoFile;   // ← сохраняем сам File для правильного пути

    // Аудио
    private MediaRecorder mediaRecorder;
    private MediaPlayer mediaPlayer;
    private String audioFilePath;
    private boolean isRecording = false;
    private Button btnRecordAudio, btnPlayAudio, btnDeleteAudio;
    private TextView tvAudioStatus;

    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_PICK_IMAGES = 102;
    private static final int REQUEST_RECORD_AUDIO = 103;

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

        etTitle = view.findViewById(R.id.et_title);
        etDescription = view.findViewById(R.id.et_description);
        btnSave = view.findViewById(R.id.btn_save);
        ImageButton btnBack = view.findViewById(R.id.btn_back);
        btnDelete = view.findViewById(R.id.btn_delete);

        // Фото
        photosContainer = view.findViewById(R.id.photos_container);
        ImageButton btnAddPhoto = view.findViewById(R.id.btn_add_photo);
        btnAddPhoto.setOnClickListener(v -> showPhotoSourceDialog());

        Button btnTakePhoto = view.findViewById(R.id.btn_take_photo);
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndTakePhoto());

        Button btnPickPhotos = view.findViewById(R.id.btn_pick_photos);
        btnPickPhotos.setOnClickListener(v -> pickImagesFromGallery());

        // Аудио
        btnRecordAudio = view.findViewById(R.id.btn_record_audio);
        btnPlayAudio = view.findViewById(R.id.btn_play_audio);
        btnDeleteAudio = view.findViewById(R.id.btn_delete_audio);
        tvAudioStatus = view.findViewById(R.id.tv_audio_status);
        btnRecordAudio.setOnClickListener(v -> onRecordAudioClick());
        btnPlayAudio.setOnClickListener(v -> playAudio());
        btnDeleteAudio.setOnClickListener(v -> deleteAudio());

        if (moodEntryId != -1) {
            btnDelete.setVisibility(View.VISIBLE);
            loadExistingMoodEntry();
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        initializeRepository();

        btnBack.setOnClickListener(v -> navigateBackToSource());
        btnSave.setOnClickListener(v -> saveMoodEntry());
        btnDelete.setOnClickListener(v -> showDeleteConfirmationDialog());

        updatePhotosDisplay();
        updateAudioUI();

        return view;
    }

    private void showPhotoSourceDialog() {
        String[] options = {"Сделать снимок", "Выбрать из галереи"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Добавить фото")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) checkCameraPermissionAndTakePhoto();
                    else pickImagesFromGallery();
                })
                .show();
    }

    // ---------- КАМЕРА ----------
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
                photoFile = createImageFile();
            } catch (IOException e) {
                Toast.makeText(getContext(), "Ошибка создания файла", Toast.LENGTH_SHORT).show();
                return;
            }
            if (photoFile != null) {
                cameraPhotoFile = photoFile;                          // сохраняем File
                cameraPhotoUri = FileProvider.getUriForFile(requireContext(),
                        requireContext().getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = requireContext().getCacheDir();   // кэш приложения
        if (!storageDir.exists()) storageDir.mkdirs();
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    // ---------- ГАЛЕРЕЯ ----------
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

    private void addPhoto(Uri uri, String path) {
        if (selectedImageUris.size() >= 10) {
            Toast.makeText(getContext(), "Максимум 10 фото", Toast.LENGTH_SHORT).show();
            return;
        }
        selectedImageUris.add(uri);
        imagePaths.add(path);
        updatePhotosDisplay();
    }

    private void updatePhotosDisplay() {
        int childCount = photosContainer.getChildCount();
        for (int i = childCount - 2; i >= 0; i--) {
            photosContainer.removeViewAt(i);
        }

        LayoutInflater inflater = LayoutInflater.from(getContext());
        for (int i = 0; i < selectedImageUris.size(); i++) {
            View photoItem = inflater.inflate(R.layout.item_photo_thumbnail, photosContainer, false);
            ImageView ivThumb = photoItem.findViewById(R.id.iv_thumbnail);
            ImageButton btnRemove = photoItem.findViewById(R.id.btn_remove_photo);
            ivThumb.setImageURI(selectedImageUris.get(i));

            final int position = i;
            ivThumb.setOnClickListener(v -> openFullScreenImage(position));
            btnRemove.setOnClickListener(v -> {
                selectedImageUris.remove(position);
                imagePaths.remove(position);
                updatePhotosDisplay();
            });

            photosContainer.addView(photoItem, photosContainer.getChildCount() - 1);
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

    // ---------- АУДИО ----------
    private void onRecordAudioClick() {
        if (isRecording) stopRecording();
        else startRecording();
    }

    private void startRecording() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
            return;
        }
        try {
            File musicDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_MUSIC);
            if (musicDir != null && !musicDir.exists()) musicDir.mkdirs();
            audioFilePath = musicDir.getAbsolutePath() + File.separator + "audio_" + System.currentTimeMillis() + ".mp4";
            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setOutputFile(audioFilePath);
            mediaRecorder.prepare();
            mediaRecorder.start();
            isRecording = true;
            btnRecordAudio.setText("Остановить");
            tvAudioStatus.setText("Идёт запись...");
            btnPlayAudio.setVisibility(View.GONE);
            btnDeleteAudio.setVisibility(View.GONE);
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Ошибка начала записи", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopRecording() {
        if (mediaRecorder != null) {
            try { mediaRecorder.stop(); } catch (RuntimeException ignored) {}
            mediaRecorder.release();
            mediaRecorder = null;
            isRecording = false;
            btnRecordAudio.setText("Запись");
            tvAudioStatus.setText("Запись сохранена");
            btnPlayAudio.setVisibility(View.VISIBLE);
            btnDeleteAudio.setVisibility(View.VISIBLE);
        }
    }

    private void playAudio() {
        if (audioFilePath == null) return;
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }
        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(audioFilePath);
            mediaPlayer.prepare();
            mediaPlayer.start();
            tvAudioStatus.setText("Воспроизведение...");
            mediaPlayer.setOnCompletionListener(mp -> tvAudioStatus.setText("Запись сохранена"));
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Ошибка воспроизведения", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteAudio() {
        audioFilePath = null;
        updateAudioUI();
        Toast.makeText(getContext(), "Голосовое сообщение удалено", Toast.LENGTH_SHORT).show();
    }

    private void updateAudioUI() {
        if (audioFilePath == null) {
            tvAudioStatus.setText("Нет записи");
            btnPlayAudio.setVisibility(View.GONE);
            btnDeleteAudio.setVisibility(View.GONE);
        } else {
            tvAudioStatus.setText("Запись сохранена");
            btnPlayAudio.setVisibility(View.VISIBLE);
            btnDeleteAudio.setVisibility(View.VISIBLE);
        }
    }

    // ---------- ОБРАБОТКА РЕЗУЛЬТАТОВ ----------
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == Activity.RESULT_OK) {
            if (cameraPhotoFile != null) {
                // Используем абсолютный путь к файлу, который создавали ранее
                String absolutePath = cameraPhotoFile.getAbsolutePath();
                addPhoto(cameraPhotoUri, absolutePath);
                cameraPhotoUri = null;
                cameraPhotoFile = null;
            }
        } else if (requestCode == REQUEST_PICK_IMAGES && resultCode == Activity.RESULT_OK) {
            if (data != null) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    for (int i = 0; i < count; i++) {
                        Uri uri = data.getClipData().getItemAt(i).getUri();
                        String path = saveImageToInternalStorage(uri);
                        if (path != null) addPhoto(uri, path);
                    }
                } else if (data.getData() != null) {
                    Uri uri = data.getData();
                    String path = saveImageToInternalStorage(uri);
                    if (path != null) addPhoto(uri, path);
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

    // ---------- ЗАГРУЗКА ----------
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

                        // Фото
                        List<String> paths = existingEntry.getImagePaths();
                        if (paths != null) {
                            imagePaths.clear();
                            selectedImageUris.clear();
                            for (String p : paths) {
                                File file = new File(p);
                                if (file.exists()) {
                                    imagePaths.add(p);
                                    selectedImageUris.add(Uri.fromFile(file));
                                }
                            }
                            updatePhotosDisplay();
                        }

                        // Аудио
                        audioFilePath = existingEntry.getAudioPath();
                        updateAudioUI();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading existing mood entry: " + e.getMessage());
            }
        }).start();
    }

    // ------------------- СОХРАНЕНИЕ -------------------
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

    @Override
    public void onPause() {
        super.onPause();
        if (mediaRecorder != null && isRecording) stopRecording();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}