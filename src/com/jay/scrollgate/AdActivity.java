// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;

/** A full screen, unskippable 30 second clip drawn in code. Leaving it starts it over. */
public class AdActivity extends Activity {
    private static final long LENGTH = 30_000;
    private static final String[] LINES = {"Still want to scroll?", "What did you open your phone for?",
            "The feed has no last page.", "Text a real person instead.", "Go drink some water."};

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        String group = getIntent().getStringExtra("group");
        setContentView(new Clip(this, group));
    }

    @Override protected void onStop() {
        super.onStop();
        finish();
    }

    private final class Clip extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long start = SystemClock.elapsedRealtime();
        private final String group;

        Clip(Context c, String group) {
            super(c);
            this.group = group;
            paint.setTextAlign(Paint.Align.CENTER);
            setOnClickListener(v -> {
                if (SystemClock.elapsedRealtime() - start < LENGTH) return;
                Store.pause(AdActivity.this, group);
                finish();
            });
        }

        @Override protected void onDraw(Canvas canvas) {
            long t = Math.min(LENGTH, SystemClock.elapsedRealtime() - start);
            float w = getWidth(), h = getHeight(), unit = w / 20;
            canvas.drawColor(0xFF1F1E1D);
            paint.setColor(0xFFD97757);
            for (int i = 0; i < 8; i++) {
                double a = t / 900.0 + i * Math.PI / 4;
                float reach = w / 5 + (float) Math.sin(t / 400.0 + i) * unit;
                canvas.drawCircle(w / 2 + (float) Math.cos(a) * reach, h * .38f + (float) Math.sin(a) * reach, unit * .6f, paint);
            }
            canvas.drawRect(0, h - unit / 2, w * t / LENGTH, h, paint);
            paint.setColor(0xFFF5F4EF);
            paint.setTextSize(unit);
            canvas.drawText(LINES[(int) Math.min(LINES.length - 1, t / (LENGTH / LINES.length))], w / 2, h * .66f, paint);
            paint.setTextSize(unit * .8f);
            canvas.drawText(t < LENGTH ? ((LENGTH - t + 999) / 1000) + " seconds left" : "Tap to pause " + group, w / 2, h * .78f, paint);
            if (t < LENGTH) postInvalidateOnAnimation();
        }
    }
}
