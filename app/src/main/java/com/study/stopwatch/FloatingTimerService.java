package com.study.stopwatch;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class FloatingTimerService extends Service {

    private static final String CHANNEL_ID = "StudyStopwatchChannel";
    private WindowManager windowManager;
    private View floatingView;
    private WindowManager.LayoutParams params;

    private TextView tvTimer, btnPlayPause, btnReset, btnClose;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long startTime = 0L;
    private long elapsedPausedTime = 0L;
    private boolean isRunning = false;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isRunning) {
                long elapsedMillis = SystemClock.elapsedRealtime() - startTime;
                int totalSeconds = (int) (elapsedMillis / 1000);
                int hours = totalSeconds / 3600;
                int minutes = (totalSeconds % 3600) / 60;
                int seconds = totalSeconds % 60;

                String timeFormatted = String.format("%02d:%02d:%02d", hours, minutes, seconds);
                tvTimer.setText(timeFormatted);
                handler.postDelayed(this, 500);
            }
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotification();
        setupFloatingView();
        startTimer(); // Auto-start when opened
    }

    private void startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Study Stopwatch Overlay",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        Notification notification = builder
                .setContentTitle("Study Stopwatch Running")
                .setContentText("Floating timer is active over your apps")
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .build();

        startForeground(1, notification);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupFloatingView() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.layout_floating_timer, null);

        int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 50;
        params.y = 150;

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        windowManager.addView(floatingView, params);

        tvTimer = floatingView.findViewById(R.id.tvTimer);
        btnPlayPause = floatingView.findViewById(R.id.btnPlayPause);
        btnReset = floatingView.findViewById(R.id.btnReset);
        btnClose = floatingView.findViewById(R.id.btnClose);

        // Play / Pause Button
        btnPlayPause.setOnClickListener(v -> {
            if (isRunning) {
                pauseTimer();
            } else {
                startTimer();
            }
        });

        // Reset Button
        btnReset.setOnClickListener(v -> resetTimer());

        // Close Button
        btnClose.setOnClickListener(v -> stopSelf());

        // Make the floating window draggable
        floatingView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(floatingView, params);
                        return true;
                }
                return false;
            }
        });
    }

    private void startTimer() {
        if (!isRunning) {
            startTime = SystemClock.elapsedRealtime() - elapsedPausedTime;
            isRunning = true;
            btnPlayPause.setText("⏸");
            handler.post(timerRunnable);
        }
    }

    private void pauseTimer() {
        if (isRunning) {
            elapsedPausedTime = SystemClock.elapsedRealtime() - startTime;
            isRunning = false;
            btnPlayPause.setText("▶");
            handler.removeCallbacks(timerRunnable);
        }
    }

    private void resetTimer() {
        isRunning = false;
        elapsedPausedTime = 0L;
        handler.removeCallbacks(timerRunnable);
        tvTimer.setText("00:00:00");
        btnPlayPause.setText("▶");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(timerRunnable);
        if (floatingView != null && windowManager != null) {
            windowManager.removeView(floatingView);
        }
    }
}
