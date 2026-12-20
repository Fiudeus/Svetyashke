package com.fiudeus.svetyashke;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Seven rows of dots, drawn at the device's native density. */
public final class WordmarkView extends View {
    private static final int[][] LETTERS = {
            {14, 17, 16, 16, 16, 17, 14},  // С
            {30, 17, 17, 30, 17, 17, 30},  // В
            {31, 16, 16, 30, 16, 16, 31},  // Е
            {31,  4,  4,  4,  4,  4,  4},  // Т
            {15, 17, 17, 15,  5,  9, 17},  // Я
            {21, 21, 21, 21, 21, 21, 31},  // Ш
            {17, 18, 20, 24, 20, 18, 17},  // К
            {31, 16, 16, 30, 16, 16, 31}   // Е
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public WordmarkView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setColor(0xfff8f8f6);
        setContentDescription(getResources().getString(R.string.app_name));
    }

    @Override protected void onDraw(Canvas canvas) {
        float step = Math.min(getWidth() / 55f, getHeight() / 7f);
        float y0 = (getHeight() - 6 * step) / 2;
        for (int n = 0; n < LETTERS.length; n++) {
            for (int y = 0; y < 7; y++) {
                for (int x = 0; x < 5; x++) {
                    if ((LETTERS[n][y] & (16 >> x)) != 0)
                        canvas.drawCircle((7 * n + x + 0.5f) * step, y0 + y * step, 0.404f * step, paint);
                }
            }
        }
    }
}
