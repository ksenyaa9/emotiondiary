package com.example.emotiondiary;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class BalloonGameView extends View {

    public interface GameListener {
        void onProgressChanged(int poppedOnLevel, int targetForLevel);
        void onLevelUp(int oldLevel, int oldTarget);
        void onBalloonPopped(); // для звука
    }

    private GameListener listener;
    private List<Balloon> balloons = new ArrayList<>();
    private Random random = new Random();
    private Paint balloonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int currentProgress = 0;
    private int level = 1;
    private int target = 50;
    private boolean isPaused = false;
    private boolean levelUpTriggered = false;

    private int screenWidth, screenHeight;
    private long lastSpawnTime = 0;
    private static final int SPAWN_INTERVAL_MS = 500; // чаще: 0.5 сек вместо 0.8
    private static final float BALLOON_SPEED = 4f;

    private Random colorRandom = new Random();
    private int[] pastelColors = {
            0xFFFFB3BA, 0xFFB5EAD7, 0xFFFFDAC1, 0xFFC7CEEA,
            0xFFFFF5BA, 0xFFE0BBE4, 0xFFA0E7E5, 0xFFB4F8C8
    };

    private boolean sizeReady = false;
    private Runnable gameLoop;
    private boolean loopActive = false;

    public BalloonGameView(Context context) {
        super(context);
        init();
    }

    public BalloonGameView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setFocusable(true);
        setFocusableInTouchMode(true);
        textPaint.setColor(0xFF666666);
        textPaint.setTextSize(40);
        textPaint.setTextAlign(Paint.Align.CENTER);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(3);
        strokePaint.setColor(Color.argb(120, 0, 0, 0));
    }

    public void setGameListener(GameListener listener) {
        this.listener = listener;
    }

    public void newGame() {
        currentProgress = 0;
        level = 1;
        target = 50;
        balloons.clear();
        isPaused = false;
        levelUpTriggered = false;
        if (listener != null) {
            listener.onProgressChanged(currentProgress, target);
        }
        invalidate();
    }

    public void pauseGame() {
        isPaused = !isPaused;
        invalidate();
    }

    public boolean isPaused() {
        return isPaused;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public int getLevel() {
        return level;
    }

    public int getTarget() {
        return target;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        screenWidth = w;
        screenHeight = h;
        sizeReady = true;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopGameLoop();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (isPaused) return true;
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float x = event.getX();
            float y = event.getY();
            for (Iterator<Balloon> it = balloons.iterator(); it.hasNext(); ) {
                Balloon b = it.next();
                float dx = x - b.x;
                float dy = y - b.y;
                if (dx * dx + dy * dy <= b.radius * b.radius) {
                    animatePop(b);
                    it.remove();
                    currentProgress++;
                    if (listener != null) {
                        listener.onBalloonPopped(); // вызов для звука
                        listener.onProgressChanged(currentProgress, target);
                    }
                    if (currentProgress >= target && !levelUpTriggered) {
                        levelUpTriggered = true;
                        if (listener != null) {
                            listener.onLevelUp(level, target);
                        }
                    }
                    break;
                }
            }
        }
        return true;
    }

    public void goToNextLevel() {
        level++;
        target *= 2;
        currentProgress = 0;
        levelUpTriggered = false;
        if (listener != null) {
            listener.onProgressChanged(currentProgress, target);
        }
        invalidate();
    }

    private void animatePop(Balloon balloon) {
        ValueAnimator animator = ValueAnimator.ofFloat(balloon.radius, 0);
        animator.setDuration(150);
        animator.addUpdateListener(animation -> {
            balloon.currentRadius = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void spawnBalloon() {
        if (isPaused || !sizeReady) return;
        if (screenWidth <= 0 || screenHeight <= 0) return;
        int radius = random.nextInt(60) + 40;
        float x = random.nextInt(Math.max(1, screenWidth - radius * 2)) + radius;
        float y = screenHeight - radius;
        int baseColor = pastelColors[colorRandom.nextInt(pastelColors.length)];
        RadialGradient gradient = new RadialGradient(0, 0, radius,
                new int[]{baseColor, Color.WHITE},
                new float[]{0.6f, 1.0f},
                Shader.TileMode.CLAMP);
        Paint shaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shaderPaint.setShader(gradient);
        Balloon balloon = new Balloon(x, y, radius, baseColor, shaderPaint);
        balloons.add(balloon);
    }

    private void updateBalloons() {
        if (isPaused) return;
        for (Balloon b : balloons) {
            b.y -= BALLOON_SPEED;
        }
        balloons.removeIf(b -> b.y + b.radius < 0);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFFDBE3F8);
        for (Balloon b : balloons) {
            canvas.save();
            canvas.translate(b.x, b.y);
            float radiusToDraw = b.currentRadius > 0 ? b.currentRadius : b.radius;
            canvas.drawCircle(0, 0, radiusToDraw + 2, strokePaint);
            if (b.shaderPaint != null) {
                canvas.drawCircle(0, 0, radiusToDraw, b.shaderPaint);
            } else {
                balloonPaint.setColor(b.color);
                canvas.drawCircle(0, 0, radiusToDraw, balloonPaint);
            }
            balloonPaint.setColor(Color.argb(180, 255, 255, 255));
            canvas.drawCircle(-radiusToDraw * 0.3f, -radiusToDraw * 0.3f,
                    radiusToDraw * 0.25f, balloonPaint);
            canvas.restore();
        }
        if (balloons.isEmpty() && !isPaused && !levelUpTriggered) {
            canvas.drawText(" Нажимай на шарики!", getWidth() / 2, getHeight() / 2, textPaint);
        }
        if (isPaused) {
            Paint overlayPaint = new Paint();
            overlayPaint.setColor(0x80000000);
            canvas.drawRect(0, 0, getWidth(), getHeight(), overlayPaint);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextSize(48);
            canvas.drawText("ПАУЗА", getWidth() / 2, getHeight() / 2, textPaint);
            textPaint.setTextSize(40);
            textPaint.setColor(0xFF666666);
        }
    }

    private void initGameLoop() {
        gameLoop = new Runnable() {
            @Override
            public void run() {
                if (!loopActive) return;
                if (!isPaused) {
                    long now = System.currentTimeMillis();
                    if (lastSpawnTime == 0) lastSpawnTime = now;
                    updateBalloons();
                    if (now - lastSpawnTime >= SPAWN_INTERVAL_MS) {
                        spawnBalloon();
                        lastSpawnTime = now;
                    }
                    invalidate();
                }
                postDelayed(this, 16);
            }
        };
    }

    public void startGameLoop() {
        if (gameLoop == null) initGameLoop();
        loopActive = true;
        post(gameLoop);
    }

    public void stopGameLoop() {
        loopActive = false;
        removeCallbacks(gameLoop);
    }

    private static class Balloon {
        float x, y;
        float radius;
        float currentRadius = -1;
        int color;
        Paint shaderPaint;
        Balloon(float x, float y, float radius, int color, Paint shaderPaint) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.color = color;
            this.shaderPaint = shaderPaint;
        }
    }
}