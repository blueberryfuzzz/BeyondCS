package com.beyond.cs.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lightweight custom confetti burst overlay (zero third-party dependencies).
 */
public class ConfettiView extends View {

    private static class Particle {
        float x, y, vx, vy, size;
        int color;
        float alpha = 255f;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final int[] palette = {
            0xFF6C5CE7, // Violet
            0xFF1F9D70, // Mint
            0xFFFF7A3D, // Peach/Flame
            0xFF2B7FD9, // Baby Blue
            0xFFF6C945  // Butter Yellow
    };

    public ConfettiView(Context context) {
        super(context);
    }

    public ConfettiView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public void burst() {
        particles.clear();
        int w = getWidth() > 0 ? getWidth() : 800;
        int h = getHeight() > 0 ? getHeight() : 1200;
        float startX = w / 2f;
        float startY = h * 0.35f;

        for (int i = 0; i < 42; i++) {
            Particle p = new Particle();
            p.x = startX;
            p.y = startY;
            double angle = random.nextDouble() * Math.PI * 2;
            float speed = 6f + random.nextFloat() * 14f;
            p.vx = (float) (Math.cos(angle) * speed);
            p.vy = (float) (Math.sin(angle) * speed - 6f);
            p.size = 10f + random.nextFloat() * 10f;
            p.color = palette[i % palette.length];
            particles.add(p);
        }
        setVisibility(VISIBLE);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (particles.isEmpty()) return;

        boolean anyAlive = false;
        for (Particle p : particles) {
            if (p.alpha <= 4f) continue;
            anyAlive = true;
            p.x += p.vx;
            p.y += p.vy;
            p.vy += 0.45f; // Gravity
            p.alpha -= 4.2f;

            paint.setColor(p.color);
            paint.setAlpha((int) Math.max(0, p.alpha));
            canvas.drawCircle(p.x, p.y, p.size / 2f, paint);
        }

        if (anyAlive) {
            postInvalidateOnAnimation();
        } else {
            particles.clear();
            setVisibility(GONE);
        }
    }
}