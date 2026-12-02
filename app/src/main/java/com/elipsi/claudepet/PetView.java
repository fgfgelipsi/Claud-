package com.elipsi.claudepet;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** Рисует человечка Claude. Координаты — сетка 100 x 115. */
public class PetView extends View {

    public float time = 0f;
    public boolean walking = false;
    public int face = 1;
    public float hop = 0f;      // высота прыжка в единицах сетки
    public boolean waving = false;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public PetView(Context c) {
        super(c);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        body.setShader(new RadialGradient(38f, 34f, 75f,
                new int[]{0xFFF6A27C, 0xFFE0703F, 0xFFB9502B},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas c) {
        float k = getWidth() / 100f;
        c.save();
        c.scale(k, k);
        c.translate(0, 15);
        if (face < 0) c.scale(-1, 1, 50, 50);

        float swing = walking ? (float) Math.sin(time * 14) * 22f : 0f;
        float bob = walking ? -(float) Math.abs(Math.sin(time * 14)) * 3f : 0f;

        // тень
        fill.setColor(0x2E000000);
        float sh = 1f - Math.min(hop, 20f) / 40f;
        c.drawOval(50 - 30 * sh, 92, 50 + 30 * sh, 99, fill);

        // ноги
        fill.setColor(0xFFA9461F);
        c.save();
        c.translate(0, -hop);
        c.save();
        c.rotate(swing, 39.5f, 76f);
        c.drawRoundRect(34, 76, 45, 93, 5.5f, 5.5f, fill);
        c.restore();
        c.save();
        c.rotate(-swing, 60.5f, 76f);
        c.drawRoundRect(55, 76, 66, 93, 5.5f, 5.5f, fill);
        c.restore();

        c.translate(0, bob);

        // антенна
        c.save();
        c.rotate((float) Math.sin(time * 2.5) * 10f, 50f, 24f);
        stroke.setColor(0xFFB9502B);
        stroke.setStrokeWidth(3f);
        path.reset();
        path.moveTo(50, 24);
        path.quadTo(52, 14, 50, 8);
        c.drawPath(path, stroke);
        fill.setColor(0xFFFFD27A);
        c.drawCircle(50, 7, 5, fill);
        c.restore();

        // руки
        fill.setColor(0xFFC85C33);
        c.save();
        c.rotate(walking ? -swing : 0f, 21f, 56.5f);
        c.drawRoundRect(7, 52, 21, 61, 4.5f, 4.5f, fill);
        c.restore();
        c.save();
        float wave = waving ? -70f * (float) Math.abs(Math.sin(time * 9)) : (walking ? swing : 0f);
        c.rotate(wave, 79f, 56.5f);
        c.drawRoundRect(79, 52, 93, 61, 4.5f, 4.5f, fill);
        c.restore();

        // тело
        c.drawOval(14, 22, 86, 86, body);
        fill.setColor(0x40FFFFFF);
        c.drawOval(26, 30, 50, 42, fill);

        // щёки
        fill.setColor(0x8CFF9AA0);
        c.drawCircle(30, 62, 5, fill);
        c.drawCircle(70, 62, 5, fill);

        // глаза (моргают)
        float cycle = time % 4.5f;
        float eyeY = cycle > 4.3f ? 0.12f : 1f;
        c.save();
        c.scale(1f, eyeY, 50f, 50f);
        fill.setColor(0xFFFFFFFF);
        c.drawOval(32, 41.5f, 46, 58.5f, fill);
        c.drawOval(54, 41.5f, 68, 58.5f, fill);
        fill.setColor(0xFF1E1B18);
        c.drawCircle(41, 51, 4.2f, fill);
        c.drawCircle(63, 51, 4.2f, fill);
        fill.setColor(0xFFFFFFFF);
        c.drawCircle(42.5f, 49, 1.4f, fill);
        c.drawCircle(64.5f, 49, 1.4f, fill);
        c.restore();

        // рот
        stroke.setColor(0xFF5A2412);
        stroke.setStrokeWidth(3f);
        path.reset();
        path.moveTo(44, 64);
        path.quadTo(50, 70, 56, 64);
        c.drawPath(path, stroke);

        c.restore();
        c.restore();
    }
}
