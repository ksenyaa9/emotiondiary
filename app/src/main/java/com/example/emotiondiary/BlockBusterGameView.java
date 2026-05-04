package com.example.emotiondiary;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BlockBusterGameView extends SurfaceView implements Runnable, SurfaceHolder.Callback {

    private Thread gameThread;
    private SurfaceHolder holder;
    private volatile boolean playing = false;
    private boolean paused = true;
    private Canvas canvas;
    private Paint paint;

    // Игровые объекты
    private Paddle paddle;
    private Ball ball;
    private List<Block> blocks;

    // Размеры экрана
    private int screenX, screenY;

    // Счет
    private int score = 0;
    private int lives = 3;
    private boolean gameOver = false;

    // Цвета в пастельной гамме
    private int[] pastelColors = {
            0xFFF8BBD0, // Светло-розовый
            0xFFB3E5FC, // Светло-голубой
            0xFFC8E6C9, // Светло-зеленый
            0xFFFFF9C4, // Светло-желтый
            0xFFD1C4E9, // Светло-фиолетовый
            0xFFFFCCBC, // Светло-оранжевый
            0xFFB2DFDB, // Светло-бирюзовый
    };

    // Интерфейс для обновления UI
    public interface GameEventListener {
        void onScoreUpdate(int score);
        void onGameOver(int score);
        void onLifeLost(int remainingLives);
        void onGameStarted();
        void onBlockDestroyed();
    }

    private GameEventListener gameEventListener;

    public void setGameEventListener(GameEventListener listener) {
        this.gameEventListener = listener;
    }

    public BlockBusterGameView(Context context) {
        super(context);
        init();
    }

    public BlockBusterGameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        holder = getHolder();
        holder.addCallback(this);
        paint = new Paint();
        paint.setAntiAlias(true);

        // Создаем игровые объекты
        paddle = new Paddle();
        ball = new Ball();
        blocks = new ArrayList<>();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        screenX = getWidth();
        screenY = getHeight();
        setupGame();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        screenX = width;
        screenY = height;
        setupGame();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stopGame();
    }

    private void setupGame() {
        // Сбрасываем состояние игры
        score = 0;
        lives = 3;
        gameOver = false;
        paused = true;

        // Инициализируем платформу
        paddle.width = screenX / 6;
        paddle.height = screenY / 30;
        paddle.x = screenX / 2 - paddle.width / 2;
        paddle.y = screenY - 100;
        paddle.speed = screenX / 2;

        // Инициализируем мяч
        ball.radius = screenX / 40;
        ball.x = screenX / 2;
        ball.y = screenY / 2;
        ball.speedX = screenX / 3;
        ball.speedY = screenY / 3;

        // Создаем блоки
        createBlocks();

        if (gameEventListener != null) {
            gameEventListener.onScoreUpdate(score);
        }
    }

    private void createBlocks() {
        blocks.clear();
        Random random = new Random();

        int blockWidth = screenX / 8;
        int blockHeight = screenY / 25;
        int margin = screenX / 80;

        int rows = 5;
        int cols = 7;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Block block = new Block();
                block.x = col * (blockWidth + margin) + margin;
                block.y = row * (blockHeight + margin) + screenY / 10;
                block.width = blockWidth;
                block.height = blockHeight;
                block.color = pastelColors[random.nextInt(pastelColors.length)];
                block.visible = true;
                blocks.add(block);
            }
        }
    }

    public void startGame() {
        if (gameOver) {
            setupGame();
        }
        playing = true;
        paused = false;
        gameThread = new Thread(this);
        gameThread.start();

        if (gameEventListener != null) {
            gameEventListener.onGameStarted();
        }
    }

    public void stopGame() {
        playing = false;
        try {
            gameThread.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public void pauseGame() {
        paused = true;
    }

    public void resumeGame() {
        paused = false;
    }

    public void movePaddleLeft() {
        if (!paused && !gameOver) {
            paddle.x -= paddle.speed / 60;
            if (paddle.x < 0) {
                paddle.x = 0;
            }
        }
    }

    public void movePaddleRight() {
        if (!paused && !gameOver) {
            paddle.x += paddle.speed / 60;
            if (paddle.x > screenX - paddle.width) {
                paddle.x = screenX - paddle.width;
            }
        }
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        double delta = 0;
        double nsPerUpdate = 1000000000.0 / 60.0; // 60 FPS

        while (playing) {
            long now = System.nanoTime();
            delta += (now - lastTime) / nsPerUpdate;
            lastTime = now;

            while (delta >= 1) {
                if (!paused && !gameOver) {
                    update();
                }
                delta--;
            }

            if (!paused) {
                draw();
            }

            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private void update() {
        // Обновляем позицию мяча
        ball.x += ball.speedX / 60;
        ball.y += ball.speedY / 60;

        // Проверка столкновений со стенами
        if (ball.x - ball.radius < 0) {
            ball.x = ball.radius;
            ball.speedX = -ball.speedX;
        }
        if (ball.x + ball.radius > screenX) {
            ball.x = screenX - ball.radius;
            ball.speedX = -ball.speedX;
        }
        if (ball.y - ball.radius < 0) {
            ball.y = ball.radius;
            ball.speedY = -ball.speedY;
        }

        // Проверка столкновения с платформой
        if (ball.y + ball.radius > paddle.y &&
                ball.y - ball.radius < paddle.y + paddle.height &&
                ball.x > paddle.x && ball.x < paddle.x + paddle.width) {

            // Рассчитываем угол отскока в зависимости от места удара
            float hitPoint = (ball.x - paddle.x) / paddle.width;
            float angle = (hitPoint - 0.5f) * 1.5f; // -0.75π to 0.75π

            float speed = (float) Math.sqrt(ball.speedX * ball.speedX + ball.speedY * ball.speedY);
            ball.speedX = (float) (Math.sin(angle) * speed);
            ball.speedY = -(float) (Math.cos(angle) * speed);

            ball.y = paddle.y - ball.radius;
        }

        // Проверка столкновения с блоками
        for (Block block : blocks) {
            if (block.visible && checkCollision(ball, block)) {
                block.visible = false;
                score += 10;

                if (gameEventListener != null) {
                    gameEventListener.onScoreUpdate(score);
                    gameEventListener.onBlockDestroyed();
                }

                // Меняем направление мяча
                float overlapLeft = Math.abs(ball.x - block.x);
                float overlapRight = Math.abs(ball.x - (block.x + block.width));
                float overlapTop = Math.abs(ball.y - block.y);
                float overlapBottom = Math.abs(ball.y - (block.y + block.height));

                float minOverlap = Math.min(Math.min(overlapLeft, overlapRight),
                        Math.min(overlapTop, overlapBottom));

                if (minOverlap == overlapLeft || minOverlap == overlapRight) {
                    ball.speedX = -ball.speedX;
                } else {
                    ball.speedY = -ball.speedY;
                }
            }
        }

        // Проверка проигрыша
        if (ball.y - ball.radius > screenY) {
            lives--;

            if (gameEventListener != null) {
                gameEventListener.onLifeLost(lives);
            }

            if (lives <= 0) {
                gameOver = true;
                if (gameEventListener != null) {
                    gameEventListener.onGameOver(score);
                }
            } else {
                // Респавн мяча
                ball.x = screenX / 2;
                ball.y = screenY / 2;
                ball.speedX = screenX / 3;
                ball.speedY = screenY / 3;
                paused = true;
            }
        }

        // Проверка победы
        boolean allBlocksDestroyed = true;
        for (Block block : blocks) {
            if (block.visible) {
                allBlocksDestroyed = false;
                break;
            }
        }

        if (allBlocksDestroyed && !gameOver) {
            score += 100; // Бонус за очистку уровня
            createBlocks();
            ball.speedX *= 1.1f;
            ball.speedY *= 1.1f;

            if (gameEventListener != null) {
                gameEventListener.onScoreUpdate(score);
            }
        }
    }

    private boolean checkCollision(Ball ball, Block block) {
        // Находим ближайшую точку на блоке к центру мяча
        float closestX = Math.max(block.x, Math.min(ball.x, block.x + block.width));
        float closestY = Math.max(block.y, Math.min(ball.y, block.y + block.height));

        // Вычисляем расстояние от центра мяча до этой точки
        float distanceX = ball.x - closestX;
        float distanceY = ball.y - closestY;
        float distanceSquared = distanceX * distanceX + distanceY * distanceY;

        return distanceSquared < (ball.radius * ball.radius);
    }

    private void draw() {
        if (holder.getSurface().isValid()) {
            canvas = holder.lockCanvas();

            // Очищаем экран
            canvas.drawColor(0xFFFAF6F5);

            // Рисуем платформу
            paint.setColor(0xFFFFB6C1); // Пастельно-розовый
            canvas.drawRect(paddle.x, paddle.y,
                    paddle.x + paddle.width, paddle.y + paddle.height, paint);

            // Рисуем мяч
            paint.setColor(0xFF81D4FA); // Пастельно-голубой
            canvas.drawCircle(ball.x, ball.y, ball.radius, paint);

            // Рисуем блоки
            for (Block block : blocks) {
                if (block.visible) {
                    paint.setColor(block.color);
                    canvas.drawRect(block.x, block.y,
                            block.x + block.width, block.y + block.height, paint);

                    // Добавляем легкую обводку
                    paint.setColor(0x80FFFFFF);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2);
                    canvas.drawRect(block.x, block.y,
                            block.x + block.width, block.y + block.height, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }

            // Рисуем жизни
            paint.setColor(0xFFF44336);
            for (int i = 0; i < lives; i++) {
                canvas.drawCircle(50 + i * 40, 50, 15, paint);
            }

            // Рисуем счет
            paint.setColor(Color.BLACK);
            paint.setTextSize(30);
            paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText("Счет: " + score, screenX - 20, 50, paint);
            paint.setTextAlign(Paint.Align.LEFT);

            // Если игра на паузе или окончена
            if (paused && !gameOver) {
                paint.setColor(0x80000000);
                canvas.drawRect(0, 0, screenX, screenY, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(40);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("ПАУЗА", screenX / 2, screenY / 2, paint);
            }

            if (gameOver) {
                paint.setColor(0x80000000);
                canvas.drawRect(0, 0, screenX, screenY, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(40);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("ИГРА ОКОНЧЕНА", screenX / 2, screenY / 2 - 50, paint);

                paint.setTextSize(30);
                canvas.drawText("Итоговый счет: " + score, screenX / 2, screenY / 2, paint);
            }

            holder.unlockCanvasAndPost(canvas);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!paused && !gameOver) {
            float x = event.getX();
            paddle.x = x - paddle.width / 2;

            if (paddle.x < 0) paddle.x = 0;
            if (paddle.x > screenX - paddle.width) paddle.x = screenX - paddle.width;
        }
        return true;
    }

    // Вложенные классы для игровых объектов
    class Paddle {
        float x, y;
        float width, height;
        float speed;
    }

    class Ball {
        float x, y;
        float radius;
        float speedX, speedY;
    }

    class Block {
        float x, y;
        float width, height;
        int color;
        boolean visible;
    }

    public int getScore() {
        return score;
    }

    public int getLives() {
        return lives;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public boolean isPaused() {
        return paused;
    }
}