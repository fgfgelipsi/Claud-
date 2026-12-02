package com.elipsi.claudepet;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private boolean wantStart = false;
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF3ECE2);
        int pad = (int) (24 * d);
        root.setPadding(pad, (int) (56 * d), pad, pad);

        PetView preview = new PetView(this);
        root.addView(preview, new LinearLayout.LayoutParams((int) (140 * d), (int) (161 * d)));
        preview.postDelayed(new Runnable() {
            @Override public void run() {
                preview.time += 0.033f;
                preview.waving = (preview.time % 6f) < 1.4f;
                preview.invalidate();
                preview.postDelayed(this, 33);
            }
        }, 33);

        TextView title = new TextView(this);
        title.setText("Claude на экране");
        title.setTextSize(28);
        title.setTextColor(0xFF1E1B18);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Человечек бегает поверх всех приложений. Нажми на него, и откроется чат с Claude (Opus 5.5) через твой аккаунт. Его можно перетаскивать пальцем.");
        info.setTextSize(16);
        info.setTextColor(0xFF7A6E62);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, (int) (10 * d), 0, (int) (24 * d));
        root.addView(info);

        root.addView(button("Запустить на экран", 0xFFD9673F, Color.WHITE, v -> start(), d));
        root.addView(button("Убрать с экрана", 0xFFEADFD1, 0xFF1E1B18, v -> {
            stopService(new Intent(this, PetService.class));
            refresh();
        }, d));
        root.addView(button("Открыть чат", 0xFFEADFD1, 0xFF1E1B18, v -> {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PetService.CHAT_URL)));
        }, d));

        status = new TextView(this);
        status.setTextSize(14);
        status.setTextColor(0xFF7A6E62);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, (int) (16 * d), 0, 0);
        root.addView(status);

        setContentView(root);
    }

    private Button button(String text, int bg, int fg, android.view.View.OnClickListener l, float d) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextSize(17);
        btn.setTextColor(fg);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(18 * d);
        btn.setBackground(g);
        btn.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (56 * d));
        p.topMargin = (int) (10 * d);
        btn.setLayoutParams(p);
        return btn;
    }

    private void start() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
        }
        if (!Settings.canDrawOverlays(this)) {
            wantStart = true;
            status.setText("Разреши «Поверх других приложений» для Claude на экране и вернись назад.");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        startForegroundService(new Intent(this, PetService.class));
        status.postDelayed(this::refresh, 300);
        moveTaskToBack(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wantStart && Settings.canDrawOverlays(this)) {
            wantStart = false;
            start();
            return;
        }
        refresh();
    }

    private void refresh() {
        if (status == null) return;
        status.setText(PetService.running ? "Claude сейчас на экране" : "Claude пока не на экране");
    }
}
