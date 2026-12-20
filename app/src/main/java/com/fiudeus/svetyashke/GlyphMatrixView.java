package com.fiudeus.svetyashke;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import static com.fiudeus.svetyashke.MatrixEngine.*;

/** Adapts GlyphSignal's 25 x 25 dot view to raw intensity frames. */
public final class GlyphMatrixView extends View {
    private static final int[] COLORS = new int[MAX + 1];
    static {
        for (int level = 0; level <= MAX; level++) {
            int k = (int) Math.round(221 * Math.sqrt(level / (double) MAX));
            COLORS[level] = Color.rgb(31 + k, 32 + k, 34 + k);
        }
    }

    private final int[] pixels = new int[AREA];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float maxSize;

    public GlyphMatrixView(Context context, AttributeSet attrs) {
        super(context, attrs);
        maxSize = getResources().getDisplayMetrics().density * 356;
    }

    public void setFrame(int[] frame) {
        if (frame.length != AREA) throw new IllegalArgumentException("Expected a 25x25 frame");
        System.arraycopy(frame, 0, pixels, 0, AREA);
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (!isClickable()) {
            super.onMeasure(widthSpec, heightSpec);
            return;
        }
        // Keep a circular outline even when six thumbnails have to fit a narrow phone.
        int preferred = Math.round(52 * getResources().getDisplayMetrics().density);
        int size = Math.min(resolveSize(preferred, widthSpec), resolveSize(preferred, heightSpec));
        setMeasuredDimension(size, size);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(maxSize, Math.min(getWidth() - getPaddingLeft() - getPaddingRight(),
                getHeight() - getPaddingTop() - getPaddingBottom()));
        float cellSize = size / SIZE;
        float offsetX = (getWidth() - size) / 2f;
        float offsetY = (getHeight() - size) / 2f;
        boolean miniature = isClickable();
        for (int i = 0; i < AREA; i++) {
            if (!visible(i)) continue;
            float cx = offsetX + (i % SIZE + 0.5f) * cellSize;
            float cy = offsetY + (i / SIZE + 0.5f) * cellSize;
            int value = pixels[i];
            if (!miniature && value > 160) {
                paint.setColor(Color.argb(value * 13 / MAX, 217, 231, 255));
                canvas.drawCircle(cx, cy, cellSize * 0.75f, paint);
            }
            paint.setColor(COLORS[value]);
            canvas.drawCircle(cx, cy, cellSize * (miniature ? 0.42f : 0.32f), paint);
        }
    }
}
