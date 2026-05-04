package com.example.emotiondiary;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.List;
import android.graphics.PointF;

public class LineChartView extends View {
    private List<Float> values;
    private List<String> labels;
    private Paint linePaint;
    private Paint textPaint;
    private Paint gridPaint;
    private Paint pointPaint;

    // Цвета согласно PDF
    private final int[] moodColors = {
            Color.parseColor("#9DCD99"), // отлично
            Color.parseColor("#F9C74A"), // хорошо
            Color.parseColor("#FFB19A"), // нормально
            Color.parseColor("#FF7B80"), // плохо
            Color.parseColor("#498EBC")  // ужасно
    };

    // Ресурсы смайликов
    private Bitmap[] moodIcons;
    private int[] moodIconResources = {
            R.drawable.mood_great,     // отлично
            R.drawable.mood_good,      // хорошо
            R.drawable.mood_normal,    // нормально
            R.drawable.mood_bad,       // плохо
            R.drawable.mood_terribly   // ужасно
    };

    public LineChartView(Context context) {
        super(context);
        init();
    }

    public LineChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        values = new ArrayList<>();
        labels = new ArrayList<>();

        // Загрузка иконок смайликов
        loadMoodIcons();

        // Настройка рисования линии
        linePaint = new Paint();
        linePaint.setColor(Color.parseColor("#9DCD99"));
        linePaint.setStrokeWidth(35f);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setAntiAlias(true);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        // Настройка точек на линии
        pointPaint = new Paint();
        pointPaint.setStyle(Paint.Style.FILL);
        pointPaint.setAntiAlias(true);
        pointPaint.setColor(Color.WHITE);
        pointPaint.setStrokeWidth(4f);

        // Настройка текста - УМЕНЬШЕН РАЗМЕР И ДОБАВЛЕН ШРИФТ
        textPaint = new Paint();
        textPaint.setColor(Color.parseColor("#151515"));
        textPaint.setTextSize(45f); // Еще немного уменьшил размер
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setAntiAlias(true);
        textPaint.setFakeBoldText(true); // ★ ДОБАВЛЕНО ЖИРНОЕ НАЧЕРТАНИЕ

        // ★ ДОБАВЛЕНИЕ ШРИФТА TT_TRAVELS
        try {
            Typeface typeface = ResourcesCompat.getFont(getContext(), R.font.tt_travels);
            if (typeface != null) {
                textPaint.setTypeface(Typeface.create(typeface, Typeface.BOLD)); // ★ ЖИРНЫЙ ШРИФТ
            }
        } catch (Exception e) {
            Log.e("LineChartView", "Error loading tt_travels font: " + e.getMessage());
        }

        // Настройка сетки
        gridPaint = new Paint();
        gridPaint.setColor(Color.parseColor("#AAAAAA"));
        gridPaint.setStrokeWidth(2f);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setAntiAlias(true);
    }

    private void loadMoodIcons() {
        try {
            moodIcons = new Bitmap[5];
            int iconSize = (int) (35 * getResources().getDisplayMetrics().density);
            for (int i = 0; i < moodIconResources.length; i++) {
                try {
                    // Создаем Bitmap из векторного drawable
                    Drawable drawable = ContextCompat.getDrawable(getContext(), moodIconResources[i]);
                    if (drawable != null) {
                        Bitmap bitmap = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888);
                        Canvas canvas = new Canvas(bitmap);
                        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                        drawable.draw(canvas);
                        moodIcons[i] = bitmap;
                        Log.d("LineChartView", "Successfully loaded icon for index: " + i);
                    } else {
                        Log.e("LineChartView", "Drawable is null for index: " + i);
                        moodIcons[i] = createColorCircle(iconSize, moodColors[i]);
                    }
                } catch (Exception e) {
                    Log.e("LineChartView", "Error loading icon at index " + i + ": " + e.getMessage());
                    moodIcons[i] = createColorCircle(iconSize, moodColors[i]);
                }
            }
        } catch (Exception e) {
            Log.e("LineChartView", "Error loading mood icons: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Bitmap createColorCircle(int size, int color) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        paint.setAntiAlias(true);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2, paint);
        return bitmap;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        loadMoodIcons();
    }

    public void setData(List<Float> values, List<String> labels) {
        // Заменяем null на 0 и фильтруем данные
        List<Float> filteredValues = new ArrayList<>();
        List<String> filteredLabels = new ArrayList<>();

        for (int i = 0; i < values.size(); i++) {
            Float value = values.get(i);
            if (value == null) {
                value = 0f;
            }
            filteredValues.add(value);
            if (i < labels.size()) {
                filteredLabels.add(labels.get(i));
            }
        }

        this.values = filteredValues;
        this.labels = filteredLabels;

        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (values == null || values.isEmpty() || labels == null || labels.isEmpty()) {
            drawEmptyState(canvas);
            return;
        }

        // Проверяем, есть ли хоть одно ненулевое значение
        boolean hasValidData = false;
        int validPointCount = 0;
        for (Float value : values) {
            if (value != null && value > 0.1f) {
                hasValidData = true;
                validPointCount++;
            }
        }

        Log.d("LineChartView", "Valid points: " + validPointCount + ", Total points: " + values.size());

        // ЕСЛИ МЕНЬШЕ 2 ЗАПИСЕЙ - НЕ РИСУЕМ ГРАФИК
        if (!hasValidData || validPointCount < 2) {
            drawEmptyState(canvas);
            return;
        }

        // ★ ИЗМЕНЕНЫ ОТСТУПЫ: уменьшено расстояние между эмоциями и увеличен нижний отступ
        float leftMargin = 140f;
        float rightMargin = 10f;
        float topMargin = 10f;    // ★ УМЕНЬШЕНО: было 50f
        float bottomMargin = 100f; // ★ УВЕЛИЧЕНО: было 60f

        int width = getWidth();
        int height = getHeight();
        float graphWidth = width - leftMargin - rightMargin;
        float graphHeight = height - topMargin - bottomMargin;

        // ★ ДОБАВЛЕН КОЭФФИЦИЕНТ ДЛЯ УМЕНЬШЕНИЯ РАССТОЯНИЯ МЕЖДУ ТОЧКАМИ
        float pointSpacingFactor = 0.8f; // Можно регулировать от 0.1 до 1.0
        float effectiveGraphWidth = graphWidth * pointSpacingFactor;
        float startX = leftMargin + (graphWidth - effectiveGraphWidth) / 2;

        // Создаем точки
        List<PointF> points = new ArrayList<>();
        List<Boolean> validPoints = new ArrayList<>();
        float maxValue = getMaxValue();

        for (int i = 0; i < values.size(); i++) {
            // ★ ИСПОЛЬЗУЕМ effectiveGraphWidth ДЛЯ БОЛЕЕ КОМПАКТНОГО РАСПОЛОЖЕНИЯ
            float x = startX + (i * effectiveGraphWidth / Math.max(1, values.size() - 1));
            float y;
            boolean isValid = values.get(i) != null && values.get(i) > 0.1f;

            if (isValid) {
                float emotionCenterY = calculateEmotionCenterY(values.get(i), topMargin, graphHeight, maxValue);
                y = emotionCenterY;
            } else {
                y = topMargin + graphHeight;
            }

            points.add(new PointF(x, y));
            validPoints.add(isValid);
        }

        // ★ СИЛЬНО СГЛАЖЕННАЯ ЛИНИЯ С ВЕРТИКАЛЬНЫМ ГРАДИЕНТОМ
        drawExtraSmoothGradientLine(canvas, points, validPoints, topMargin, graphHeight);

        // Рисуем точки и подписи
        drawPointsAndLabels(canvas, points, validPoints, width, height, leftMargin, topMargin, bottomMargin);

        // Рисуем смайлики
        drawSmileys(canvas, leftMargin, topMargin, graphHeight);
    }

    // ★ МЕТОД ДЛЯ РИСОВАНИЯ СИЛЬНО СГЛАЖЕННОЙ ЛИНИИ
    private void drawExtraSmoothGradientLine(Canvas canvas, List<PointF> points, List<Boolean> validPoints,
                                             float topMargin, float graphHeight) {
        if (points.size() < 2) return;

        // Создаем вертикальный градиент по всей высоте графика
        LinearGradient verticalGradient = new LinearGradient(
                0, topMargin, 0, topMargin + graphHeight,
                moodColors,
                new float[]{0f, 0.25f, 0.5f, 0.75f, 1f},
                Shader.TileMode.CLAMP
        );

        Paint gradientPaint = new Paint();
        gradientPaint.setShader(verticalGradient);
        gradientPaint.setStrokeWidth(35f);
        gradientPaint.setStyle(Paint.Style.STROKE);
        gradientPaint.setAntiAlias(true);

        // ★ УВЕЛИЧИВАЕМ СГЛАЖИВАНИЕ УГЛОВ
        gradientPaint.setStrokeCap(Paint.Cap.ROUND); // Скругленные концы
        gradientPaint.setStrokeJoin(Paint.Join.ROUND); // Сильно скругленные углы

        // ★ ДОБАВЛЯЕМ ПРОСТЫЕ КРИВЫЕ БЕЗЬЕ ДЛЯ ПЛАВНЫХ ПЕРЕХОДОВ
        Path smoothPath = createExtraSmoothPath(points, validPoints);

        // Рисуем сильно сглаженную линию с градиентом
        if (smoothPath != null) {
            canvas.drawPath(smoothPath, gradientPaint);
        }
    }

    // ★ ПРОСТОЙ МЕТОД ДЛЯ СОЗДАНИЯ СГЛАЖЕННОГО ПУТИ
    private Path createExtraSmoothPath(List<PointF> points, List<Boolean> validPoints) {
        Path path = new Path();
        boolean pathStarted = false;
        PointF previousPoint = null;

        for (int i = 0; i < points.size(); i++) {
            if (validPoints.get(i)) {
                PointF currentPoint = points.get(i);

                if (!pathStarted) {
                    path.moveTo(currentPoint.x, currentPoint.y);
                    pathStarted = true;
                } else {
                    // ★ ПРОСТЫЕ КВАДРАТИЧНЫЕ КРИВЫЕ ДЛЯ ПЛАВНЫХ ПЕРЕХОДОВ
                    float midX = (previousPoint.x + currentPoint.x) / 2;
                    float midY = (previousPoint.y + currentPoint.y) / 2;

                    // ★ РИСУЕМ КВАДРАТИЧНУЮ КРИВУЮ ЧЕРЕЗ СРЕДНЮЮ ТОЧКУ
                    path.quadTo(
                            previousPoint.x, previousPoint.y, // контрольная точка около предыдущей точки
                            midX, midY // средняя точка как якорь
                    );

                    // ★ ВТОРАЯ ПОЛОВИНА КРИВОЙ ДО ТЕКУЩЕЙ ТОЧКИ
                    path.quadTo(
                            currentPoint.x, currentPoint.y, // контрольная точка около текущей точки
                            currentPoint.x, currentPoint.y // конечная точка
                    );
                }
                previousPoint = currentPoint;
            }
        }

        return pathStarted ? path : null;
    }

    // ★ МЕТОД ДЛЯ РИСОВАНИЯ ТОЧЕК И ПОДПИСЕЙ
    private void drawPointsAndLabels(Canvas canvas, List<PointF> points, List<Boolean> validPoints,
                                     int width, int height, float leftMargin, float topMargin, float bottomMargin) {

        // Рисуем точки только для валидных значений
        for (int i = 0; i < points.size(); i++) {
            if (validPoints.get(i)) {
                PointF point = points.get(i);

                // Рисуем белую точку
                canvas.drawCircle(point.x, point.y, 8f, pointPaint);

                // Рисуем обводку точки цветом соответствующего настроения
                Paint borderPaint = new Paint();
                borderPaint.setStyle(Paint.Style.STROKE);
                borderPaint.setColor(getPointColor(values.get(i)));
                borderPaint.setStrokeWidth(3f);
                borderPaint.setAntiAlias(true);
                canvas.drawCircle(point.x, point.y, 8f, borderPaint);
            }

            // ★ ПОДПИСИ РИСУЕМ С УЧЕТОМ УВЕЛИЧЕННОГО НИЖНЕГО ОТСТУПА
            if (i < labels.size()) {
                canvas.drawText(labels.get(i), points.get(i).x, height - 40, textPaint); // ★ Было height - 20
            }
        }
    }

    // ★ МЕТОД ДЛЯ РИСОВАНИЯ СМАЙЛИКОВ
    private void drawSmileys(Canvas canvas, float leftMargin, float topMargin, float graphHeight) {
        float spacing = graphHeight / 5f;

        for (int i = 0; i < 5; i++) {
            float y = topMargin + (i * spacing) + spacing / 2f;

            Bitmap smiley = moodIcons != null && i < moodIcons.length ? moodIcons[i] : null;
            if (smiley != null && !smiley.isRecycled()) {
                canvas.drawBitmap(smiley,
                        leftMargin - smiley.getWidth() - 20f, // Уменьшил отступ для смайликов
                        y - smiley.getHeight() / 2f,
                        null);
            }
        }
    }

    // ★ МЕТОД ДЛЯ ВЫЧИСЛЕНИЯ ЦЕНТРА ЭМОЦИИ
    private float calculateEmotionCenterY(float value, float topMargin, float graphHeight, float maxValue) {
        // Определяем, к какой эмоции относится значение
        int emotionIndex;
        if (value >= 4.5f) emotionIndex = 0;      // отлично
        else if (value >= 3.5f) emotionIndex = 1; // хорошо
        else if (value >= 2.5f) emotionIndex = 2; // нормально
        else if (value >= 1.5f) emotionIndex = 3; // плохо
        else emotionIndex = 4;                    // ужасно

        // Вычисляем центр соответствующей эмоции
        float spacing = graphHeight / 5f;
        return topMargin + (emotionIndex * spacing) + spacing / 2f;
    }

    // Метод для получения цвета точки в зависимости от значения
    private int getPointColor(float value) {
        if (value >= 4.5f) return moodColors[0];      // отлично (5)
        else if (value >= 3.5f) return moodColors[1]; // хорошо (4)
        else if (value >= 2.5f) return moodColors[2]; // нормально (3)
        else if (value >= 1.5f) return moodColors[3]; // плохо (2)
        else if (value >= 0.5f) return moodColors[4]; // ужасно (1)
        else return Color.TRANSPARENT;
    }

    private void drawEmptyState(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();

        // ★ СОЗДАЕМ ОТДЕЛЬНЫЙ PAINT ДЛЯ ТЕКСТА "НЕТ ДАННЫХ" С ПРАВИЛЬНЫМ ШРИФТОМ
        Paint emptyTextPaint = new Paint();
        emptyTextPaint.setColor(Color.parseColor("#666666"));
        emptyTextPaint.setTextSize(32f); // Уменьшили размер для "Нет данных"
        emptyTextPaint.setTextAlign(Paint.Align.CENTER);
        emptyTextPaint.setAntiAlias(true);
        emptyTextPaint.setFakeBoldText(true); // ★ ЖИРНЫЙ ТЕКСТ

        // ★ ДОБАВЛЯЕМ ШРИФТ TT_TRAVELS ДЛЯ ТЕКСТА "НЕТ ДАННЫХ"
        try {
            Typeface typeface = ResourcesCompat.getFont(getContext(), R.font.tt_travels);
            if (typeface != null) {
                emptyTextPaint.setTypeface(Typeface.create(typeface, Typeface.BOLD)); // ★ ЖИРНЫЙ ШРИФТ
            }
        } catch (Exception e) {
            Log.e("LineChartView", "Error loading tt_travels font for empty state: " + e.getMessage());
        }

        canvas.drawText("Нет данных", width / 2, height / 2, emptyTextPaint);
    }

    private float getMaxValue() {
        float max = 0;
        for (Float value : values) {
            if (value > max) max = value;
        }
        return max > 0 ? Math.max(max, 5) : 5;
    }
}