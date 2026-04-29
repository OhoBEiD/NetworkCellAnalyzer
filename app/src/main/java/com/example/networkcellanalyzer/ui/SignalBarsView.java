package com.example.networkcellanalyzer.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.networkcellanalyzer.R;

/** Four ascending bars; the first {@link #level} are filled blue, the rest are gray. */
public class SignalBarsView extends View {

    private static final int BAR_COUNT = 7;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int activeColor;
    private int inactiveColor;
    private int level = 0; // 0..4

    public SignalBarsView(Context context) {

        super(context);
        init(context);
    }

    public SignalBarsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public SignalBarsView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context ctx) {
        activeColor = ContextCompat.getColor(ctx, R.color.text_primary);
        // Inactive bars: muted blue-grey at ~40% alpha so the unfilled tail reads as "dim".
        int muted = ContextCompat.getColor(ctx, R.color.text_muted);
        inactiveColor = (0x66 << 24) | (muted & 0x00FFFFFF);
    }

    /** Set how many bars are filled (0..4). */
    public void setLevel(int newLevel) {
        int clamped = Math.max(0, Math.min(BAR_COUNT, newLevel));
        if (clamped != level) {
            level = clamped;
            invalidate();
        }
    }

    /** Override the active (filled) color. Useful when level expresses a quality. */
    public void setActiveColor(int color) {
        if (color != activeColor) {
            activeColor = color;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth() - getPaddingLeft() - getPaddingRight();
        int h = getHeight() - getPaddingTop() - getPaddingBottom();
        if (w <= 0 || h <= 0) return;

        float gap = w * 0.025f;
        float barWidth = (w - (BAR_COUNT - 1) * gap) / (float) BAR_COUNT;
        float radius = barWidth * 0.35f;

        // The rightmost bar is the always-dim "tail" — first 6 ramp from short to tall.
        for (int i = 0; i < BAR_COUNT; i++) {
            float t;
            if (i < BAR_COUNT - 1) {
                // 0..5 → 30% .. 100% of height
                t = 0.30f + 0.14f * i;
            } else {
                // tail: medium height, dim color
                t = 0.62f;
            }
            float barH = h * t;
            float left = getPaddingLeft() + i * (barWidth + gap);
            float top = getPaddingTop() + (h - barH);
            rect.set(left, top, left + barWidth, top + barH);
            // Last bar is always dim. Earlier bars filled if i < level.
            boolean filled = (i < BAR_COUNT - 1) && (i < level);
            paint.setColor(filled ? activeColor : inactiveColor);
            canvas.drawRoundRect(rect, radius, radius, paint);
        }
    }

    /** Map a dBm reading to a 0..6 bar level (the 7th bar is an always-dim tail). */
    public static int levelForDbm(@Nullable Integer dbm) {
        if (dbm == null) return 0;
        if (dbm >= -75) return 6;
        if (dbm >= -85) return 5;
        if (dbm >= -95) return 4;
        if (dbm >= -100) return 3;
        if (dbm >= -105) return 2;
        if (dbm >= -115) return 1;
        return 0;
    }

    @SuppressWarnings("unused")
    public ColorStateList getActiveTint() {
        return ColorStateList.valueOf(activeColor);
    }
}
