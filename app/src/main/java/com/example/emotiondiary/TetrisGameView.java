package com.example.emotiondiary;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.os.Bundle;
import java.util.Random;

public class TetrisGameView extends View {

    public static final int WIDTH = 10;
    public static final int HEIGHT = 20;

    private int cellSize;
    private int boardLeft, boardTop;

    private int[][] board = new int[HEIGHT][WIDTH];
    private Tetromino currentPiece;
    private Tetromino nextPiece;
    private Random random = new Random();

    private int score = 0;
    private int level = 1;
    private int linesCleared = 0;
    private boolean gameOver = false;
    private boolean isPaused = false;

    private Paint boardPaint, piecePaint, borderPaint, textPaint;

    private GameListener listener;

    public interface GameListener {
        void onScoreChanged(int score, int lines, int level);
        void onGameOver();
    }

    public void setGameListener(GameListener listener) {
        this.listener = listener;
    }

    public TetrisGameView(Context context) {
        super(context);
        init();
    }

    public TetrisGameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        boardPaint = new Paint();
        boardPaint.setStyle(Paint.Style.FILL);
        piecePaint = new Paint();
        piecePaint.setStyle(Paint.Style.FILL);
        borderPaint = new Paint();
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(Color.LTGRAY);
        borderPaint.setStrokeWidth(2);
        textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(40);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void newGame() {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                board[y][x] = 0;
            }
        }
        score = 0;
        linesCleared = 0;
        level = 1;
        gameOver = false;
        isPaused = false;
        currentPiece = randomPiece();
        nextPiece = randomPiece();
        spawnNewPiece();
        invalidate();
        if (listener != null) listener.onScoreChanged(score, linesCleared, level);
    }

    // Сохраняем состояние игры в Bundle
    public void saveState(Bundle outState) {
        outState.putInt("score", score);
        outState.putInt("lines", linesCleared);
        outState.putInt("level", level);
        outState.putBoolean("gameOver", gameOver);
        outState.putBoolean("paused", isPaused);

        // Сохраняем поле
        int[] flatBoard = new int[WIDTH * HEIGHT];
        for (int y = 0; y < HEIGHT; y++) {
            System.arraycopy(board[y], 0, flatBoard, y * WIDTH, WIDTH);
        }
        outState.putIntArray("board", flatBoard);

        // Сохраняем текущую фигуру
        if (currentPiece != null) {
            outState.putInt("currentPieceType", currentPiece.getType());
            outState.putInt("currentX", currentPiece.getX());
            outState.putInt("currentY", currentPiece.getY());
        }
        // Сохраняем следующую фигуру
        if (nextPiece != null) {
            outState.putInt("nextPieceType", nextPiece.getType());
        }
    }

    public void restoreState(Bundle savedInstanceState) {
        score = savedInstanceState.getInt("score", 0);
        linesCleared = savedInstanceState.getInt("lines", 0);
        level = savedInstanceState.getInt("level", 1);
        gameOver = savedInstanceState.getBoolean("gameOver", false);
        isPaused = savedInstanceState.getBoolean("paused", false);

        int[] flatBoard = savedInstanceState.getIntArray("board");
        if (flatBoard != null) {
            for (int y = 0; y < HEIGHT; y++) {
                System.arraycopy(flatBoard, y * WIDTH, board[y], 0, WIDTH);
            }
        }

        int pieceType = savedInstanceState.getInt("currentPieceType", -1);
        if (pieceType != -1) {
            currentPiece = new Tetromino(pieceType);
            currentPiece.setX(savedInstanceState.getInt("currentX", 0));
            currentPiece.setY(savedInstanceState.getInt("currentY", 0));
        } else {
            currentPiece = randomPiece();
        }

        int nextType = savedInstanceState.getInt("nextPieceType", -1);
        if (nextType != -1) {
            nextPiece = new Tetromino(nextType);
        } else {
            nextPiece = randomPiece();
        }

        if (currentPiece == null) currentPiece = randomPiece();
        if (nextPiece == null) nextPiece = randomPiece();

        if (listener != null) listener.onScoreChanged(score, linesCleared, level);
        invalidate();
    }

    private Tetromino randomPiece() {
        int type = random.nextInt(7);
        return new Tetromino(type);
    }

    private void spawnNewPiece() {
        if (currentPiece == null) {
            currentPiece = nextPiece;
            nextPiece = randomPiece();
        } else {
            currentPiece = nextPiece;
            nextPiece = randomPiece();
        }
        currentPiece.setX(WIDTH / 2 - currentPiece.getWidth() / 2);
        currentPiece.setY(0);
        if (!isValidPosition()) {
            gameOver = true;
            if (listener != null) listener.onGameOver();
        }
    }

    private boolean isValidPosition() {
        int[][] shape = currentPiece.getShape();
        for (int y = 0; y < shape.length; y++) {
            for (int x = 0; x < shape[y].length; x++) {
                if (shape[y][x] != 0) {
                    int boardX = currentPiece.getX() + x;
                    int boardY = currentPiece.getY() + y;
                    if (boardX < 0 || boardX >= WIDTH || boardY >= HEIGHT || boardY < 0) return false;
                    if (boardY >= 0 && board[boardY][boardX] != 0) return false;
                }
            }
        }
        return true;
    }

    private void mergePiece() {
        int[][] shape = currentPiece.getShape();
        for (int y = 0; y < shape.length; y++) {
            for (int x = 0; x < shape[y].length; x++) {
                if (shape[y][x] != 0) {
                    int boardX = currentPiece.getX() + x;
                    int boardY = currentPiece.getY() + y;
                    if (boardY >= 0 && boardY < HEIGHT && boardX >= 0 && boardX < WIDTH) {
                        board[boardY][boardX] = currentPiece.getColorIndex();
                    }
                }
            }
        }
        clearLines();
        spawnNewPiece();
        invalidate();
    }

    private void clearLines() {
        int lines = 0;
        for (int y = HEIGHT - 1; y >= 0; ) {
            boolean full = true;
            for (int x = 0; x < WIDTH; x++) {
                if (board[y][x] == 0) {
                    full = false;
                    break;
                }
            }
            if (full) {
                for (int yy = y; yy > 0; yy--) {
                    board[yy] = board[yy - 1].clone();
                }
                board[0] = new int[WIDTH];
                lines++;
            } else {
                y--;
            }
        }

        if (lines > 0) {
            linesCleared += lines;
            int[] points = {0, 40, 100, 300, 1200};
            int add = points[Math.min(lines, 4)] * level;
            score += add;
            level = 1 + linesCleared / 10;
            if (listener != null) listener.onScoreChanged(score, linesCleared, level);
        }
    }

    public void moveLeft() {
        if (!gameOver && !isPaused) {
            currentPiece.setX(currentPiece.getX() - 1);
            if (!isValidPosition()) currentPiece.setX(currentPiece.getX() + 1);
            invalidate();
        }
    }

    public void moveRight() {
        if (!gameOver && !isPaused) {
            currentPiece.setX(currentPiece.getX() + 1);
            if (!isValidPosition()) currentPiece.setX(currentPiece.getX() - 1);
            invalidate();
        }
    }

    public void moveDown() {
        if (!gameOver && !isPaused) {
            currentPiece.setY(currentPiece.getY() + 1);
            if (!isValidPosition()) {
                currentPiece.setY(currentPiece.getY() - 1);
                mergePiece();
            }
            invalidate();
        }
    }

    public void rotate() {
        if (!gameOver && !isPaused) {
            currentPiece.rotate();
            if (!isValidPosition()) {
                for (int i = 1; i <= 2; i++) {
                    currentPiece.setX(currentPiece.getX() + i);
                    if (isValidPosition()) return;
                    currentPiece.setX(currentPiece.getX() - i * 2);
                    if (isValidPosition()) return;
                    currentPiece.setX(currentPiece.getX() + i);
                }
                currentPiece.rotateBack();
            }
            invalidate();
        }
    }

    public void dropDown() {
        if (!gameOver && !isPaused) {
            while (isValidPosition()) {
                currentPiece.setY(currentPiece.getY() + 1);
            }
            currentPiece.setY(currentPiece.getY() - 1);
            mergePiece();
            invalidate();
        }
    }

    public void pause() {
        isPaused = !isPaused;
        invalidate();
    }

    public boolean isGameOver() { return gameOver; }
    public boolean isPaused() { return isPaused; }
    public int getScore() { return score; }
    public int getLines() { return linesCleared; }
    public int getLevel() { return level; }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        int maxWidth = w - 100;
        int maxHeight = h - 200;
        cellSize = Math.min(maxWidth / WIDTH, maxHeight / HEIGHT);
        boardLeft = (w - cellSize * WIDTH) / 2;
        boardTop = (h - cellSize * HEIGHT) / 2;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFFFAF6F5);
        if (cellSize == 0) return;

        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int left = boardLeft + x * cellSize;
                int top = boardTop + y * cellSize;
                int right = left + cellSize;
                int bottom = top + cellSize;
                int color = getColorForCell(board[y][x]);
                boardPaint.setColor(color);
                canvas.drawRect(left, top, right, bottom, boardPaint);
                canvas.drawRect(left, top, right, bottom, borderPaint);
            }
        }

        if (currentPiece != null) {
            int[][] shape = currentPiece.getShape();
            for (int y = 0; y < shape.length; y++) {
                for (int x = 0; x < shape[y].length; x++) {
                    if (shape[y][x] != 0) {
                        int boardX = currentPiece.getX() + x;
                        int boardY = currentPiece.getY() + y;
                        if (boardY >= 0 && boardY < HEIGHT && boardX >= 0 && boardX < WIDTH) {
                            int left = boardLeft + boardX * cellSize;
                            int top = boardTop + boardY * cellSize;
                            piecePaint.setColor(getColorForCell(currentPiece.getColorIndex()));
                            canvas.drawRect(left, top, left + cellSize, top + cellSize, piecePaint);
                            canvas.drawRect(left, top, left + cellSize, top + cellSize, borderPaint);
                        }
                    }
                }
            }
        }

        if (nextPiece != null) {
            int nextX = boardLeft + WIDTH * cellSize + cellSize;
            int nextY = boardTop + cellSize * 2;
            textPaint.setTextSize(cellSize / 2);
            canvas.drawText("Следующая:", nextX, nextY - cellSize / 2, textPaint);
            int[][] nextShape = nextPiece.getShape();
            for (int y = 0; y < nextShape.length; y++) {
                for (int x = 0; x < nextShape[y].length; x++) {
                    if (nextShape[y][x] != 0) {
                        int left = nextX + x * cellSize;
                        int top = nextY + y * cellSize;
                        canvas.drawRect(left, top, left + cellSize, top + cellSize, piecePaint);
                    }
                }
            }
        }

        textPaint.setTextSize(cellSize / 2);
        canvas.drawText("Очки: " + score, boardLeft, boardTop - cellSize / 2, textPaint);
        canvas.drawText("Уровень: " + level, boardLeft + cellSize * 3, boardTop - cellSize / 2, textPaint);

        if (isPaused && !gameOver) {
            canvas.drawColor(0x80000000);
            canvas.drawText("ПАУЗА", getWidth() / 2, getHeight() / 2, textPaint);
        }
        if (gameOver) {
            canvas.drawColor(0x80000000);
            canvas.drawText("ИГРА ОКОНЧЕНА", getWidth() / 2, getHeight() / 2, textPaint);
        }
    }

    private int getColorForCell(int type) {
        switch (type) {
            case 1: return 0xFF81D4FA;
            case 2: return 0xFFFFB74D;
            case 3: return 0xFFCE93D8;
            case 4: return 0xFFA5D6A7;
            case 5: return 0xFFEF9A9A;
            case 6: return 0xFF90CAF9;
            case 7: return 0xFFFFCC80;
            default: return 0xFFEEEEEE;
        }
    }

    // Внутренний класс фигуры
    private static class Tetromino {
        private int[][] shape;
        private int colorIndex;
        private int x, y;
        private int type; // 0..6

        Tetromino(int type) {
            this.type = type;
            switch (type) {
                case 0: // I
                    shape = new int[][]{{0,0,0,0},{1,1,1,1},{0,0,0,0},{0,0,0,0}};
                    colorIndex = 1;
                    break;
                case 1: // O
                    shape = new int[][]{{0,0,0,0},{0,1,1,0},{0,1,1,0},{0,0,0,0}};
                    colorIndex = 2;
                    break;
                case 2: // T
                    shape = new int[][]{{0,0,0,0},{0,1,0,0},{1,1,1,0},{0,0,0,0}};
                    colorIndex = 3;
                    break;
                case 3: // S
                    shape = new int[][]{{0,0,0,0},{0,1,1,0},{1,1,0,0},{0,0,0,0}};
                    colorIndex = 4;
                    break;
                case 4: // Z
                    shape = new int[][]{{0,0,0,0},{1,1,0,0},{0,1,1,0},{0,0,0,0}};
                    colorIndex = 5;
                    break;
                case 5: // J
                    shape = new int[][]{{0,0,0,0},{1,0,0,0},{1,1,1,0},{0,0,0,0}};
                    colorIndex = 6;
                    break;
                case 6: // L
                    shape = new int[][]{{0,0,0,0},{0,0,1,0},{1,1,1,0},{0,0,0,0}};
                    colorIndex = 7;
                    break;
            }
        }

        int[][] getShape() { return shape; }
        int getColorIndex() { return colorIndex; }
        int getX() { return x; }
        int getY() { return y; }
        void setX(int x) { this.x = x; }
        void setY(int y) { this.y = y; }
        int getWidth() { return shape[0].length; }
        int getType() { return type; }

        void rotate() {
            int n = shape.length;
            int[][] rotated = new int[n][n];
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    rotated[j][n - 1 - i] = shape[i][j];
            shape = rotated;
        }

        void rotateBack() {
            int n = shape.length;
            int[][] rotated = new int[n][n];
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    rotated[n - 1 - j][i] = shape[i][j];
            shape = rotated;
        }
    }
}