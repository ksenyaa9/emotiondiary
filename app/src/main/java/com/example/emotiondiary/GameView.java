package com.example.emotiondiary;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

public class GameView extends View {

    private Paint paint;
    private Ball ball;
    private Paddle paddle;
    private List<Block> blocks;

    private int screenWidth, screenHeight;
    private int score = 0;
    private int lives = 3;
    private boolean isPaused = false;
    private boolean isGameRunning = false;
    private boolean isGameOver = false;

    private int[] pastelColors = {
            0xFFFFCDD2, 0xFFB3E5FC, 0xFFC8E6C9, 0xFFFFF9C4,
            0xFFD1C4E9, 0xFFFFCCBC, 0xFFB2DFDB, 0xFFE1BEE7
    };

    // Интерфейс для обратного вызова
    public interface GameListener {
        void onScoreChanged(int score);
        void onLifeLost(int lives);
        void onGameOver();
        void onGameStarted();
        void onBlockDestroyed(int blocksLeft);
    }

    private GameListener gameListener;

    public void setGameListener(GameListener listener) {
        this.gameListener = listener;
    }

    // Классы игровых объектов
    class Ball {
        float x, y;
        float radius;
        float speedX, speedY;

        Ball(float x, float y, float radius) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.speedX = 8;
            this.speedY = -8;
        }
    }

    class Paddle {
        float x, y;
        float width, height;

        Paddle(float x, float y, float width, float height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    class Block {
        RectF rect;
        int color;
        boolean isVisible;

        Block(float left, float top, float right, float bottom, int color) {
            this.rect = new RectF(left, top, right, bottom);
            this.color = color;
            this.isVisible = true;
        }
    }

    public GameView(Context context) {
        super(context);
        init();
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setAntiAlias(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        screenWidth = w;
        screenHeight = h;
        resetGame();
    }

    public void resetGame() {
        // Создаем платформу
        float paddleWidth = screenWidth / 5;
        float paddleHeight = screenHeight / 40;
        paddle = new Paddle(
                screenWidth / 2 - paddleWidth / 2,
                screenHeight - 150,
                paddleWidth,
                paddleHeight
        );

        // Создаем мяч
        float ballRadius = screenWidth / 30;
        ball = new Ball(
                screenWidth / 2,
                screenHeight / 2,
                ballRadius
        );

        // Создаем блоки
        blocks = new ArrayList<>();
        int blockRows = 4;
        int blockCols = 8;
        float blockWidth = (screenWidth - 20) / blockCols;
        float blockHeight = screenHeight / 25;

        for (int row = 0; row < blockRows; row++) {
            for (int col = 0; col < blockCols; col++) {
                float left = col * blockWidth + 10;
                float top = row * (blockHeight + 10) + 100;
                float right = left + blockWidth - 5;
                float bottom = top + blockHeight - 5;

                int color = pastelColors[(row * blockCols + col) % pastelColors.length];
                blocks.add(new Block(left, top, right, bottom, color));
            }
        }

        score = 0;
        lives = 3;
        isGameOver = false;
        isPaused = false;

        if (gameListener != null) {
            gameListener.onScoreChanged(score);
            gameListener.onGameStarted();
        }

        invalidate();
    }

    public void update() {
        if (isPaused || !isGameRunning || isGameOver) return;

        // Двигаем мяч
        ball.x += ball.speedX;
        ball.y += ball.speedY;

        // Проверяем столкновения со стенами
        if (ball.x - ball.radius < 0 || ball.x + ball.radius > screenWidth) {
            ball.speedX = -ball.speedX;
        }
        if (ball.y - ball.radius < 0) {
            ball.speedY = -ball.speedY;
        }

        // Проверяем столкновение с платформой
        if (ball.y + ball.radius > paddle.y &&
                ball.y - ball.radius < paddle.y + paddle.height &&
                ball.x > paddle.x && ball.x < paddle.x + paddle.width) {

            // Рассчитываем угол отскока
            float hitPoint = (ball.x - paddle.x) / paddle.width;
            float angle = (hitPoint - 0.5f) * 2.0f;

            ball.speedX = angle * 12;
            ball.speedY = -Math.abs(ball.speedY);

            // Ускорение
            ball.speedX *= 1.02f;
            ball.speedY *= 1.02f;
        }

        // Проверяем столкновение с блоками
        int blocksDestroyed = 0;
        for (Block block : blocks) {
            if (block.isVisible && checkCollision(ball, block)) {
                block.isVisible = false;
                score += 10;
                blocksDestroyed++;

                // Определяем сторону столкновения
                if (Math.abs(ball.x - block.rect.centerX()) >
                        Math.abs(ball.y - block.rect.centerY())) {
                    ball.speedX = -ball.speedX;
                } else {
                    ball.speedY = -ball.speedY;
                }
            }
        }

        if (blocksDestroyed > 0) {
            if (gameListener != null) {
                gameListener.onScoreChanged(score);

                int blocksLeft = 0;
                for (Block block : blocks) {
                    if (block.isVisible) blocksLeft++;
                }
                gameListener.onBlockDestroyed(blocksLeft);
            }
        }

        // Проверяем, упал ли мяч
        if (ball.y - ball.radius > screenHeight) {
            lives--;

            if (gameListener != null) {
                gameListener.onLifeLost(lives);
            }

            if (lives <= 0) {
                isGameOver = true;
                if (gameListener != null) {
                    gameListener.onGameOver();
                }
            } else {
                // Респавн мяча
                ball.x = screenWidth / 2;
                ball.y = screenHeight / 2;
                ball.speedX = 8;
                ball.speedY = -8;
            }
        }

        // Проверяем, все ли блоки разрушены
        boolean allBlocksDestroyed = true;
        for (Block block : blocks) {
            if (block.isVisible) {
                allBlocksDestroyed = false;
                break;
            }
        }

        if (allBlocksDestroyed && !isGameOver) {
            // Уровень пройден
            resetBlocks();
            score += 100;
            if (gameListener != null) {
                gameListener.onScoreChanged(score);
            }
        }

        invalidate();
    }

    private boolean checkCollision(Ball ball, Block block) {
        // Находим ближайшую точку на блоке к центру мяча
        float closestX = Math.max(block.rect.left, Math.min(ball.x, block.rect.right));
        float closestY = Math.max(block.rect.top, Math.min(ball.y, block.rect.bottom));

        // Вычисляем расстояние
        float distanceX = ball.x - closestX;
        float distanceY = ball.y - closestY;
        float distanceSquared = distanceX * distanceX + distanceY * distanceY;

        return distanceSquared < (ball.radius * ball.radius);
    }

    private void resetBlocks() {
        int blockRows = 4;
        int blockCols = 8;
        float blockWidth = (screenWidth - 20) / blockCols;
        float blockHeight = screenHeight / 25;

        blocks.clear();
        for (int row = 0; row < blockRows; row++) {
            for (int col = 0; col < blockCols; col++) {
                float left = col * blockWidth + 10;
                float top = row * (blockHeight + 10) + 100;
                float right = left + blockWidth - 5;
                float bottom = top + blockHeight - 5;

                int color = pastelColors[(row * blockCols + col) % pastelColors.length];
                blocks.add(new Block(left, top, right, bottom, color));
            }
        }
    }

    public void movePaddle(float x) {
        if (paddle != null) {
            paddle.x = x - paddle.width / 2;

            // Не даем платформе выйти за границы
            if (paddle.x < 0) paddle.x = 0;
            if (paddle.x + paddle.width > screenWidth) {
                paddle.x = screenWidth - paddle.width;
            }

            invalidate();
        }
    }

    // Добавим этот метод для получения текущей позиции платформы
    public float getPaddleX() {
        if (paddle != null) {
            return paddle.x;
        }
        return 0;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // Рисуем фон
        canvas.drawColor(0xFFFAF6F5);

        if (paddle == null || ball == null || blocks == null) {
            return;
        }

        // Рисуем платформу
        paint.setColor(0xFFFFB6C1);
        canvas.drawRoundRect(
                new RectF(paddle.x, paddle.y, paddle.x + paddle.width, paddle.y + paddle.height),
                15, 15, paint
        );

        // Рисуем мяч
        paint.setColor(0xFF81D4FA);
        canvas.drawCircle(ball.x, ball.y, ball.radius, paint);

        // Рисуем блоки
        for (Block block : blocks) {
            if (block.isVisible) {
                paint.setColor(block.color);
                canvas.drawRoundRect(block.rect, 8, 8, paint);

                // Обводка
                paint.setColor(0x80FFFFFF);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2);
                canvas.drawRoundRect(block.rect, 8, 8, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }

        // Если игра на паузе
        if (isPaused && isGameRunning && !isGameOver) {
            paint.setColor(0x80000000);
            canvas.drawRect(0, 0, screenWidth, screenHeight, paint);

            paint.setColor(Color.WHITE);
            paint.setTextSize(40);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("ПАУЗА", screenWidth / 2, screenHeight / 2, paint);
        }

        // Если игра окончена
        if (isGameOver) {
            paint.setColor(0x80000000);
            canvas.drawRect(0, 0, screenWidth, screenHeight, paint);

            paint.setColor(Color.WHITE);
            paint.setTextSize(40);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("ИГРА ОКОНЧЕНА", screenWidth / 2, screenHeight / 2 - 50, paint);

            paint.setTextSize(30);
            canvas.drawText("Счет: " + score, screenWidth / 2, screenHeight / 2, paint);
        }

        // Если игра не запущена
        if (!isGameRunning && !isGameOver) {
            paint.setColor(0x80000000);
            canvas.drawRect(0, 0, screenWidth, screenHeight, paint);

            paint.setColor(Color.WHITE);
            paint.setTextSize(40);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("НАЖМИТЕ СТАРТ", screenWidth / 2, screenHeight / 2, paint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (isGameRunning && !isPaused && !isGameOver) {
            movePaddle(event.getX());
        }
        return true;
    }

    // Геттеры и сеттеры
    public void setGameRunning(boolean running) {
        this.isGameRunning = running;
        invalidate();
    }

    public void setPaused(boolean paused) {
        this.isPaused = paused;
        invalidate();
    }

    public boolean isGameRunning() {
        return isGameRunning;
    }

    public boolean isPaused() {
        return isPaused;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public int getScore() {
        return score;
    }

    public int getLives() {
        return lives;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public void setLives(int lives) {
        this.lives = lives;
    }
}