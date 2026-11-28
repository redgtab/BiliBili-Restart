package com.bilirebuild.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 简易弹幕层：滚动弹幕按固定速度从右向左，顶部/底部弹幕居中停留。 */
public class DanmakuView extends View implements Runnable {

    public static class Dm {
        public float time;
        public int mode;
        public int color;
        public String text;
        public int lane = -1;

        public Dm(float t, int m, int c, String s) {
            time = t;
            mode = m;
            color = c;
            text = s;
        }
    }

    private final List<Dm> data = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long startAt = 0;
    private long offsetMs = 0;
    private boolean running = false;
    private float textSize = 0;

    @Override
    public void run() {
        invalidate();
        if (running) postDelayed(this, 33);
    }

    public DanmakuView(Context c) {
        this(c, null);
    }

    public DanmakuView(Context c, AttributeSet a) {
        super(c, a);
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    public void setData(List<Dm> list) {
        data.clear();
        if (list != null) data.addAll(list);
        invalidate();
    }

    public int size() {
        return data.size();
    }

    public void start() {
        if (running) return;
        startAt = System.currentTimeMillis();
        running = true;
        removeCallbacks(this);
        post(this);
    }

    public void pause() {
        if (!running) return;
        offsetMs += System.currentTimeMillis() - startAt;
        running = false;
        removeCallbacks(this);
    }

    public void seekTo(long positionMs) {
        offsetMs = positionMs;
        startAt = System.currentTimeMillis();
        invalidate();
    }

    public void stop() {
        running = false;
        removeCallbacks(this);
        data.clear();
    }

    private float now() {
        long ms = offsetMs + (running ? System.currentTimeMillis() - startAt : 0);
        return ms / 1000f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (data.isEmpty()) return;
        int w = getWidth();
        if (w <= 0) return;
        if (textSize <= 0) textSize = Ui.dp(getContext(), 15);
        float t = now();

        paint.setTextSize(textSize);
        paint.setTypeface(android.graphics.Typeface.DEFAULT);
        paint.setStyle(Paint.Style.FILL);
        paint.setShadowLayer(Ui.dp(getContext(), 1), 1, 1, 0xCC000000);

        float speedSpan = 8.5f;
        int lanes = Math.max(4, (int) ((getHeight() * 0.75f) / (textSize + Ui.dp(getContext(), 6))));

        for (int i = 0; i < data.size(); i++) {
            Dm d = data.get(i);
            if (d.time > t) break;
            if (t - d.time > 14f) continue;
            if (d.text == null || d.text.isEmpty()) continue;
            float tw = paint.measureText(d.text);

            if (d.mode == 4 || d.mode == 5) {
                if (t - d.time > 4.5f) continue;
                paint.setColor(0xFF000000 | (d.color & 0xFFFFFF));
                float y = d.mode == 5 ? textSize + Ui.dp(getContext(), 6)
                        : getHeight() - Ui.dp(getContext(), 10);
                canvas.drawText(d.text, (w - tw) / 2f, y, paint);
                continue;
            }

            float total = w + tw;
            float x = w - (t - d.time) / speedSpan * total;
            if (x > w || x + tw < 0) continue;
            if (d.lane < 0) d.lane = Math.abs(d.text.hashCode()) % lanes;
            float laneH = (textSize + Ui.dp(getContext(), 6));
            float y = laneH * d.lane + textSize + Ui.dp(getContext(), 2);
            if (y > getHeight() - Ui.dp(getContext(), 4)) y = getHeight() - Ui.dp(getContext(), 4);
            paint.setColor(0xFF000000 | (d.color & 0xFFFFFF));
            canvas.drawText(d.text, x, y, paint);
        }
    }
}
