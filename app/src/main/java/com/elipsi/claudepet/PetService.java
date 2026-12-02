package com.elipsi.claudepet;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;

import java.util.Random;

public class PetService extends Service {

    public static final String CHAT_URL = "https://claude.ai/artifact/QGetbm8eTpufYrSaYX1S7J#ask";
    public static final String ACTION_STOP = "com.elipsi.claudepet.STOP";
    private static final String CHANNEL = "pet";

    public static boolean running = false;

    private WindowManager wm;
    private PetView pet;
    private WindowManager.LayoutParams lp;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();

    private float x, y, tx, ty, speed;
    private boolean walking = false;
    private float wait = 1f;
    private float hopT = -1f;     // время с начала прыжка, -1 = нет прыжка
    private float waveT = 0f;     // сколько ещё махать рукой
    private long last;
    private int vw, vh;

    // перетаскивание
    private float downX, downY, startX, startY;
    private boolean dragging = false;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startAsForeground();
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        running = true;

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        float d = getResources().getDisplayMetrics().density;
        vw = (int) (84 * d);
        vh = (int) (84 * 1.15f * d);

        pet = new PetView(this);
        lp = new WindowManager.LayoutParams(vw, vh,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;

        DisplayMetrics dm = getResources().getDisplayMetrics();
        x = dm.widthPixels / 2f - vw / 2f;
        y = dm.heightPixels / 2f - vh / 2f;
        tx = x; ty = y;
        lp.x = (int) x; lp.y = (int) y;

        pet.setOnTouchListener((v, e) -> onTouch(e));
        wm.addView(pet, lp);

        last = SystemClock.uptimeMillis();
        handler.post(tick);
    }

    private boolean onTouch(MotionEvent e) {
        float slop = 12 * getResources().getDisplayMetrics().density;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY();
                startX = x; startY = y;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (!dragging && Math.hypot(dx, dy) > slop) dragging = true;
                if (dragging) {
                    walking = false;
                    x = startX + dx; y = startY + dy;
                    if (dx != 0) pet.face = dx < 0 ? -1 : 1;
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    dragging = false;
                    wait = 2f;
                } else {
                    hopT = 0f;
                    walking = false;
                    wait = 3f;
                    handler.postDelayed(this::openChat, 250);
                }
                return true;
        }
        return false;
    }

    private void openChat() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(CHAT_URL));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception ignored) { }
    }

    private float rand(float a, float b) { return a + rnd.nextFloat() * (b - a); }

    private void newTarget(DisplayMetrics dm) {
        float d = dm.density;
        tx = rand(0, Math.max(1, dm.widthPixels - vw));
        ty = rand(30 * d, Math.max(31 * d, dm.heightPixels - vh - 60 * d));
        speed = rand(70, 130) * d;
        walking = true;
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - last) / 1000f);
            last = now;
            DisplayMetrics dm = getResources().getDisplayMetrics();

            if (!dragging) {
                if (walking) {
                    float dx = tx - x, dy = ty - y;
                    float dist = (float) Math.hypot(dx, dy);
                    if (dist < 3) {
                        walking = false;
                        wait = rand(1f, 4f);
                        float r = rnd.nextFloat();
                        if (r < 0.3f) waveT = 1.4f;
                        else if (r < 0.5f) hopT = 0f;
                    } else {
                        float s = Math.min(1f, speed * dt / dist);
                        x += dx * s; y += dy * s;
                        if (Math.abs(dx) > 2) pet.face = dx < 0 ? -1 : 1;
                    }
                } else {
                    wait -= dt;
                    if (wait <= 0) newTarget(dm);
                }
            }

            // прыжок: две подпрыгивания по 0.45 с
            if (hopT >= 0) {
                hopT += dt;
                float p = (hopT % 0.45f) / 0.45f;
                pet.hop = (float) Math.sin(p * Math.PI) * 14f;
                if (hopT > 0.9f) { hopT = -1f; pet.hop = 0f; }
            }
            if (waveT > 0) waveT -= dt;

            x = Math.max(-vw * 0.2f, Math.min(x, dm.widthPixels - vw * 0.8f));
            y = Math.max(0, Math.min(y, dm.heightPixels - vh));

            pet.time += dt;
            pet.walking = walking && !dragging;
            pet.waving = waveT > 0;
            lp.x = (int) x;
            lp.y = (int) y;
            try { wm.updateViewLayout(pet, lp); } catch (Exception ignored) { }
            pet.invalidate();
            handler.postDelayed(this, 16);
        }
    };

    private void startAsForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Claude на экране",
                NotificationManager.IMPORTANCE_LOW));

        Intent stop = new Intent(this, PetService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 2, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Claude бегает по экрану")
                .setContentText("Нажми на него, чтобы задать вопрос")
                .setContentIntent(openPi)
                .addAction(new Notification.Action.Builder(null, "Убрать", stopPi).build())
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        if (pet != null && wm != null) {
            try { wm.removeView(pet); } catch (Exception ignored) { }
        }
        super.onDestroy();
    }
}
