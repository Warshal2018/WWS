package com.example.tictactoe;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.WeakHashMap;

public class MainActivity extends AppCompatActivity {

    // ثوابت الألوان لتحسين الأداء
    private static final int COLOR_PLAYER1 = Color.parseColor("#FF2196F3"); // أزرق
    private static final int COLOR_PLAYER2 = Color.parseColor("#FFF44336"); // أحمر
    private static final int COLOR_WINNING_LINE = Color.parseColor("#ADFF2F"); // أخضر فاتح
    private static final int COLOR_INACTIVE = Color.GRAY;

    private Button[][] buttons = new Button[3][3];
    private boolean player1Turn = true;
    private int roundCount;
    private TextView textViewPlayer1;
    private TextView textViewPlayer2;
    private int player1Points;
    private int player2Points;
    private MediaPlayer clickSound;
    private MediaPlayer winSound;
    
    // استخدام WeakHashMap لتخزين مراجع الرسوم المتحركة لتجنب تسرب الذاكرة
    private final WeakHashMap<View, AnimatorSet> activeAnimations = new WeakHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        textViewPlayer1 = findViewById(R.id.text_view_p1);
        textViewPlayer2 = findViewById(R.id.text_view_p2);

        // تهيئة أزرار اللعبة
        initializeButtons();

        Button buttonReset = findViewById(R.id.button_reset);
        buttonReset.setOnClickListener(v -> resetBoard());

        // تهيئة الأصوات - تأجيل تحميلها لتحسين وقت بدء التشغيل
        initializeSounds();
        
        updatePointsText();
        updatePlayerTurn();
    }

    private void initializeButtons() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                String buttonID = "button_" + i + j;
                int resID = getResources().getIdentifier(buttonID, "id", getPackageName());
                buttons[i][j] = findViewById(resID);
                
                // استخدام تعبير لامدا بدلاً من كائن مستمع جديد لكل زر
                final int finalI = i;
                final int finalJ = j;
                buttons[i][j].setOnClickListener(v -> handleButtonClick(v, finalI, finalJ));
            }
        }
    }

    private void initializeSounds() {
        // تأجيل تحميل الأصوات لتحسين وقت بدء التشغيل
        new Thread(() -> {
            clickSound = MediaPlayer.create(MainActivity.this, R.raw.click);
            winSound = MediaPlayer.create(MainActivity.this, R.raw.win);
            
            // تهيئة الأصوات مسبقاً لتجنب التأخير عند التشغيل الأول
            if (clickSound != null) {
                clickSound.setVolume(1.0f, 1.0f);
                clickSound.setOnPreparedListener(mp -> mp.seekTo(0));
            }
            
            if (winSound != null) {
                winSound.setVolume(1.0f, 1.0f);
                winSound.setOnPreparedListener(mp -> mp.seekTo(0));
            }
        }).start();
    }

    private void handleButtonClick(View v, int row, int col) {
        Button button = (Button) v;
        if (!button.getText().toString().isEmpty()) {
            return;
        }

        if (player1Turn) {
            button.setText("X");
            button.setTextColor(COLOR_PLAYER1);
        } else {
            button.setText("O");
            button.setTextColor(COLOR_PLAYER2);
        }
        
        playClickSound();
        animateButton(v);
        roundCount++;

        if (checkForWin()) {
            if (player1Turn) {
                player1Wins();
            } else {
                player2Wins();
            }
        } else if (roundCount == 9) {
            draw();
        } else {
            player1Turn = !player1Turn;
            updatePlayerTurn();
        }
    }

    private void animateButton(View view) {
        // إلغاء أي رسوم متحركة نشطة على هذا العنصر
        AnimatorSet oldAnimation = activeAnimations.get(view);
        if (oldAnimation != null && oldAnimation.isRunning()) {
            oldAnimation.cancel();
        }
        
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 1.2f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 1.2f, 1f);
        ObjectAnimator rotate = ObjectAnimator.ofFloat(view, View.ROTATION, 0f, 360f);
        
        scaleX.setDuration(300);
        scaleY.setDuration(300);
        rotate.setDuration(300);
        
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(scaleX, scaleY, rotate);
        animatorSet.setInterpolator(new AccelerateDecelerateInterpolator());
        
        // تخزين مرجع للرسوم المتحركة النشطة
        activeAnimations.put(view, animatorSet);
        
        animatorSet.start();
    }

    private void playClickSound() {
        if (clickSound != null && !clickSound.isPlaying()) {
            clickSound.seekTo(0);
            clickSound.start();
        }
    }

    private void playWinSound() {
        if (winSound != null && !winSound.isPlaying()) {
            winSound.seekTo(0);
            winSound.start();
        }
    }

    private void updatePlayerTurn() {
        if (player1Turn) {
            textViewPlayer1.setTextColor(COLOR_PLAYER1);
            textViewPlayer2.setTextColor(COLOR_INACTIVE);
        } else {
            textViewPlayer1.setTextColor(COLOR_INACTIVE);
            textViewPlayer2.setTextColor(COLOR_PLAYER2);
        }
    }

    private boolean checkForWin() {
        String[][] field = new String[3][3];

        // تحسين الأداء: استخراج النصوص مرة واحدة فقط
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                field[i][j] = buttons[i][j].getText().toString();
            }
        }

        // التحقق من الصفوف
        for (int i = 0; i < 3; i++) {
            if (!field[i][0].isEmpty() && field[i][0].equals(field[i][1]) && field[i][0].equals(field[i][2])) {
                highlightWinningLine(i, 0, i, 1, i, 2);
                return true;
            }
        }

        // التحقق من الأعمدة
        for (int i = 0; i < 3; i++) {
            if (!field[0][i].isEmpty() && field[0][i].equals(field[1][i]) && field[0][i].equals(field[2][i])) {
                highlightWinningLine(0, i, 1, i, 2, i);
                return true;
            }
        }

        // التحقق من القطر الرئيسي
        if (!field[0][0].isEmpty() && field[0][0].equals(field[1][1]) && field[0][0].equals(field[2][2])) {
            highlightWinningLine(0, 0, 1, 1, 2, 2);
            return true;
        }

        // التحقق من القطر الثانوي
        if (!field[0][2].isEmpty() && field[0][2].equals(field[1][1]) && field[0][2].equals(field[2][0])) {
            highlightWinningLine(0, 2, 1, 1, 2, 0);
            return true;
        }

        return false;
    }

    private void highlightWinningLine(int r1, int c1, int r2, int c2, int r3, int c3) {
        buttons[r1][c1].setBackgroundColor(COLOR_WINNING_LINE);
        buttons[r2][c2].setBackgroundColor(COLOR_WINNING_LINE);
        buttons[r3][c3].setBackgroundColor(COLOR_WINNING_LINE);
    }

    private void player1Wins() {
        player1Points++;
        playWinSound();
        Toast.makeText(this, "اللاعب 1 فاز!", Toast.LENGTH_SHORT).show();
        updatePointsText();
        resetBoardDelayed();
    }

    private void player2Wins() {
        player2Points++;
        playWinSound();
        Toast.makeText(this, "اللاعب 2 فاز!", Toast.LENGTH_SHORT).show();
        updatePointsText();
        resetBoardDelayed();
    }

    private void draw() {
        Toast.makeText(this, "تعادل!", Toast.LENGTH_SHORT).show();
        resetBoardDelayed();
    }

    private void updatePointsText() {
        textViewPlayer1.setText("اللاعب 1: " + player1Points);
        textViewPlayer2.setText("اللاعب 2: " + player2Points);
    }

    private void resetBoard() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                buttons[i][j].setText("");
                buttons[i][j].setBackgroundResource(R.drawable.button_background);
            }
        }

        roundCount = 0;
        player1Turn = true;
        updatePlayerTurn();
    }

    private void resetBoardDelayed() {
        getWindow().getDecorView().postDelayed(this::resetBoard, 1500);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // إيقاف الأصوات مؤقتاً عند توقف النشاط
        if (clickSound != null && clickSound.isPlaying()) {
            clickSound.pause();
        }
        if (winSound != null && winSound.isPlaying()) {
            winSound.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // إلغاء جميع الرسوم المتحركة النشطة
        for (AnimatorSet animation : activeAnimations.values()) {
            if (animation != null && animation.isRunning()) {
                animation.cancel();
            }
        }
        activeAnimations.clear();
        
        // تحرير موارد الصوت
        if (clickSound != null) {
            clickSound.release();
            clickSound = null;
        }
        if (winSound != null) {
            winSound.release();
            winSound = null;
        }
    }
}