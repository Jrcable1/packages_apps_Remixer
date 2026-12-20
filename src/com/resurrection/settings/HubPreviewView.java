package com.resurrection.settings;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.PathParser;

import com.android.settings.R;

import java.util.Locale;

/** The mini screen on an Everything card: a small, live picture of what the section changes. */
public class HubPreviewView extends View {
    public static final int STATUS_BAR = 0;
    public static final int QUICK_SETTINGS = 1;
    public static final int NOTIFICATIONS = 2;
    public static final int THEME = 3;
    public static final int LOCK_SCREEN = 4;
    public static final int NAVIGATION = 5;
    public static final int MISC = 6;
    public static final int GAMING = 7;
    public static final int PORTAL = 8;
    public static final int ANIMATIONS = 9;
    public static final int ANIMATION_TOAST = 10;
    public static final int ANIMATION_POWER = 11;

    /** Pulse bar heights in dp, left to right. */
    private static final long FRAME_MS = 16;
    private static final float[] BARS = {14, 26, 38, 22, 44, 30, 18, 34, 42, 24, 12, 28, 16};
    /** The RR mark in a 100 x 73.1 box. */
    private static final String MARK = "M60.2 0 98.3 0 99.9 2.3 97.8 7.4 94.9 12.4 92 15.2 88.8 16.5 "
            + "60.5 16.5 55.3 17.5 51 19.5 46.7 22.6 45.1 24.2 19.2 55.6 16.7 57.3 12.3 58.3 7.4 57.8 "
            + "3 56 0.3 53 30.3 16.4 35.6 10.8 41.4 6.3 47.6 2.9 53.9 0.7Z M67.6 26.1 97.5 26.1 99 28.2 "
            + "96.2 34.3 93.4 37.9 90.3 39.5 67.2 39.6 62.2 40.8 58.6 42.7 55.1 45.7 34.8 70.3 32.4 "
            + "72.2 29.3 73 24.7 72.6 20.9 71 19.2 68.5 43.5 38.9 47.7 34.6 52.6 30.8 57.7 28.2 "
            + "62.7 26.6Z";
    private static final String WIFI = "M3 9.5a13 13 0 0 1 18 0 M6.5 13a8 8 0 0 1 11 0 "
            + "M10 16.5a3 3 0 0 1 4 0";
    private static final String SHIELD = "M12 3l7 3v5c0 4.5-3 8-7 10-4-2-7-5.5-7-10V6z M9 12l2 2 4-4";
    private static final String FINGERPRINT = "M7 10a5 5 0 0 1 10 0v2 M9.5 10.5a2.5 2.5 0 0 1 5 0V14"
            + "a6 6 0 0 1-1.2 3.6 M12 10.5v4a7 7 0 0 1-2 4.8 M5 14v-3";

    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();
    private final Path mPath = new Path();
    private final Matrix mMatrix = new Matrix();
    private final float mDp;
    private int mKind;
    private int mHi = Color.WHITE;
    private int mMid = Color.GRAY;
    private int mSoft = 0x59FFFFFF;
    private int mDeep = Color.BLACK;
    private Typeface mFont = Typeface.DEFAULT_BOLD;
    private int mBattery = -1;
    private float mPhase = 0.25f;
    private ValueAnimator mAnimator;
    private long mLastFrame;
    private boolean mBackdrop = true;

    public HubPreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mDp = getResources().getDisplayMetrics().density;
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeCap(Paint.Cap.ROUND);
        mLine.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setKind(int kind) {
        mKind = kind;
        invalidate();
    }

    public void setColors(int hi, int mid, int deep) {
        mHi = hi;
        mMid = mid;
        mSoft = ColorUtils.setAlphaComponent(hi, 0x59);
        mDeep = deep;
        invalidate();
    }

    public void setFont(Typeface font) {
        mFont = font;
        invalidate();
    }

    /** Off when the view draws straight onto a stage instead of inside a card. */
    public void setBackdrop(boolean backdrop) {
        mBackdrop = backdrop;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        BatteryManager battery = getContext().getSystemService(BatteryManager.class);
        mBattery = battery != null
                ? battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) : -1;
        if ((mKind == NOTIFICATIONS || mKind == NAVIGATION) && ValueAnimator.areAnimatorsEnabled()) {
            mAnimator = ValueAnimator.ofFloat(0, 1);
            mAnimator.setDuration(2400);
            mAnimator.setRepeatCount(ValueAnimator.INFINITE);
            mAnimator.setInterpolator(new LinearInterpolator());
            mAnimator.addUpdateListener(a -> {
                long now = SystemClock.uptimeMillis();
                if (now - mLastFrame < FRAME_MS) return;
                mLastFrame = now;
                mPhase = (float) a.getAnimatedValue();
                invalidate();
            });
            mAnimator.start();
            if (!isShown() || getWindowVisibility() != VISIBLE) mAnimator.pause();
        }
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (mAnimator == null) return;
        if (isVisible) {
            mAnimator.resume();
        } else {
            mAnimator.pause();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        mFill.setShader(null);
        mLine.setStrokeWidth(dp(1));
        if (mBackdrop) {
            mRect.set(dp(0.5f), dp(0.5f), w - dp(0.5f), h - dp(0.5f));
            mFill.setColor(0x57000000);
            canvas.drawRoundRect(mRect, dp(18), dp(18), mFill);
            mLine.setColor(0x17FFFFFF);
            canvas.drawRoundRect(mRect, dp(18), dp(18), mLine);
        }
        switch (mKind) {
            case STATUS_BAR:
                drawStatusBar(canvas, w, h);
                break;
            case QUICK_SETTINGS:
                drawQuickSettings(canvas, w, h);
                break;
            case NOTIFICATIONS:
                drawNotifications(canvas, w, h);
                break;
            case THEME:
                drawTheme(canvas, w, h);
                break;
            case LOCK_SCREEN:
                drawLockScreen(canvas, w, h);
                break;
            case NAVIGATION:
                drawNavigation(canvas, w, h);
                break;
            case PORTAL:
                drawPortal(canvas, w, h);
                break;
            case GAMING:
                drawGaming(canvas, w, h);
                break;
            case ANIMATIONS:
                drawAnimations(canvas, w, h);
                break;
            case ANIMATION_TOAST:
                drawAnimationToast(canvas, w, h);
                break;
            case ANIMATION_POWER:
                drawAnimationPower(canvas, w, h);
                break;
            default:
                drawMisc(canvas, w, h);
                break;
        }
    }

    /** Three staggered app windows, scaled for both the hub tile and the editor stage. */
    private void drawAnimations(Canvas canvas, float w, float h) {
        float cardH = Math.min(h * 0.72f, dp(128));
        float cardW = Math.min(w * 0.41f, cardH * 0.71f);
        float radius = Math.max(dp(3), cardW * 0.12f);
        if (cardW <= 0 || cardH <= 0) return;

        for (int i = 0; i < 3; i++) {
            canvas.save();
            float shift = (i - 1) * cardW * 0.48f;
            canvas.translate(w / 2f + shift, h / 2f + (i - 1) * cardH * 0.065f);
            canvas.rotate(i == 0 ? -14f : i == 1 ? -4f : 10f);
            mRect.set(-cardW / 2f, -cardH / 2f, cardW / 2f, cardH / 2f);
            int top = ColorUtils.blendARGB(mDeep, mHi, 0.48f + i * 0.12f);
            int bottom = ColorUtils.blendARGB(mDeep, mMid, 0.42f + i * 0.08f);
            mFill.setColor(Color.WHITE);
            mFill.setShader(new LinearGradient(mRect.left, mRect.top, mRect.right, mRect.bottom,
                    top, bottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(mRect, radius, radius, mFill);
            mFill.setShader(null);
            mLine.setStrokeWidth(Math.max(dp(0.6f), cardW * 0.012f));
            mLine.setColor(ColorUtils.setAlphaComponent(mHi, 100));
            canvas.drawRoundRect(mRect, radius, radius, mLine);

            float left = -cardW * 0.34f;
            float topY = -cardH * 0.35f;
            mFill.setColor(mHi);
            canvas.drawCircle(left + cardW * 0.05f, topY, cardW * 0.055f, mFill);
            mFill.setColor(0xBFFFFFFF);
            canvas.drawCircle(cardW * 0.28f, topY, cardW * 0.026f, mFill);
            canvas.drawCircle(cardW * 0.37f, topY, cardW * 0.026f, mFill);

            for (int line = 0; line < 4; line++) {
                float y = -cardH * 0.15f + line * cardH * 0.15f;
                float length = cardW * (line == 3 ? 0.44f : line == 1 ? 0.62f : 0.68f);
                mRect.set(left, y, left + length, y + cardH * 0.045f);
                fill(canvas, mRect, cardH * 0.0225f,
                        ColorUtils.setAlphaComponent(mHi, line == 0 ? 150 : 95));
            }
            canvas.restore();
        }
    }

    private void drawAnimationToast(Canvas canvas, float w, float h) {
        float toastW = Math.min(w * 0.87f, dp(168));
        float toastH = Math.min(h * 0.43f, dp(34));
        if (toastW <= 0 || toastH <= 0) return;
        float left = (w - toastW) / 2f;
        float cy = h / 2f;
        mRect.set(left, cy - toastH / 2f, left + toastW, cy + toastH / 2f);
        fill(canvas, mRect, toastH / 2f, ColorUtils.blendARGB(mDeep, mMid, 0.45f));
        mLine.setStrokeWidth(dp(0.7f));
        mLine.setColor(mSoft);
        canvas.drawRoundRect(mRect, toastH / 2f, toastH / 2f, mLine);
        float radius = toastH * 0.22f;
        float cx = left + Math.min(toastH * 0.43f, toastW * 0.21f);
        mFill.setColor(mHi);
        canvas.drawCircle(cx, cy, radius, mFill);
        icon(canvas, "M5 12L10 17L19 7", cx - radius, cy - radius,
                radius * 2f, 24, 2.5f, mDeep);

        String sample = getContext().getString(R.string.rr_anim_preview_toast);
        float tx = cx + radius + dp(5);
        mText.setTypeface(Typeface.DEFAULT);
        mText.setTextSize(dp(8.5f));
        float available = left + toastW - dp(6) - tx;
        if (mText.measureText(sample) <= available) {
            text(canvas, sample, tx, cy, 8.5f, Typeface.DEFAULT, Color.WHITE, Paint.Align.LEFT);
        } else if (available > 0) {
            // On narrower devices/locales use a neutral miniature text illustration.
            mRect.set(tx, cy - dp(4), tx + available, cy - dp(1));
            fill(canvas, mRect, dp(1.5f), 0xBFFFFFFF);
            mRect.set(tx, cy + dp(2), tx + available * 0.66f, cy + dp(5));
            fill(canvas, mRect, dp(1.5f), 0x66FFFFFF);
        }
    }

    private void drawAnimationPower(Canvas canvas, float w, float h) {
        float size = Math.min(Math.min(w * 0.37f, h * 0.62f), dp(48));
        if (size <= 0) return;
        float gap = size * 0.16f;
        float left = (w - size * 2f - gap) / 2f;
        float top = (h - size) / 2f;
        for (int i = 0; i < 2; i++) {
            float x = left + i * (size + gap);
            mRect.set(x, top, x + size, top + size);
            fill(canvas, mRect, size * 0.25f,
                    ColorUtils.blendARGB(mDeep, mMid, i == 0 ? 0.63f : 0.40f));
            mLine.setStrokeWidth(dp(0.7f));
            mLine.setColor(mSoft);
            canvas.drawRoundRect(mRect, size * 0.25f, size * 0.25f, mLine);
            float glyph = size * 0.54f;
            float gx = x + (size - glyph) / 2f;
            float gy = top + (size - glyph) / 2f;
            icon(canvas, i == 0 ? "M12 3V11 M7 5.5a8 8 0 1 0 10 0"
                    : "M20 10a8 8 0 1 0 0 4 M20 4V10H14",
                    gx, gy, glyph, 24, 1.8f, Color.WHITE);
        }
    }

    private void drawStatusBar(Canvas canvas, float w, float h) {
        float pad = dp(11);
        float cy = h / 2 - dp(13);
        text(canvas, time(), pad, cy, 15, Typeface.DEFAULT_BOLD, mHi, Paint.Align.LEFT);

        float right = w - pad - dp(2);
        float level = mBattery >= 0 ? mBattery / 100f : 0.7f;
        mRect.set(right - dp(20), cy - dp(5), right, cy + dp(5));
        mLine.setStrokeWidth(dp(1.5f));
        mLine.setColor(Color.WHITE);
        canvas.drawRoundRect(mRect, dp(3), dp(3), mLine);
        mRect.set(right - dp(18), cy - dp(3), right - dp(18) + dp(16) * level, cy + dp(3));
        fill(canvas, mRect, dp(1), mHi);
        mRect.set(right + dp(0.5f), cy - dp(2), right + dp(2), cy + dp(2));
        fill(canvas, mRect, dp(1), Color.WHITE);

        float wifi = right - dp(20) - dp(6) - dp(13);
        icon(canvas, WIFI, wifi, cy - dp(6.5f), dp(13), 24, 2.4f, Color.WHITE);

        float bars = wifi - dp(6) - dp(14.5f);
        float[] heights = {4, 6, 8.5f, 11};
        for (int i = 0; i < heights.length; i++) {
            float x = bars + i * dp(4);
            mRect.set(x, cy + dp(5.5f) - dp(heights[i]), x + dp(2.5f), cy + dp(5.5f));
            fill(canvas, mRect, dp(1), i == 3 ? 0x59FFFFFF : Color.WHITE);
        }

        float pillY = h / 2 + dp(15);
        float next = pill(canvas, getContext().getString(R.string.remixer_preview_traffic), pad,
                pillY, mSoft, 0);
        if (mBattery >= 0) {
            pill(canvas, String.format(Locale.getDefault(), "%d%%", mBattery), next + dp(6),
                    pillY, 0x1AFFFFFF, 0);
        }
    }

    private void drawQuickSettings(Canvas canvas, float w, float h) {
        float pad = dp(10);
        float top = (h - dp(68)) / 2;
        mRect.set(pad, top, w - pad, top + dp(9));
        fill(canvas, mRect, dp(4.5f), 0x1FFFFFFF);
        mRect.set(pad, top, pad + (w - 2 * pad) * 0.62f, top + dp(9));
        fill(canvas, mRect, dp(4.5f), mHi);

        float tileW = (w - 2 * pad - dp(5)) / 2;
        for (int i = 0; i < 4; i++) {
            boolean on = i == 0 || i == 3;
            float x = pad + (i % 2) * (tileW + dp(5));
            float y = top + dp(15) + (i / 2) * dp(29);
            mRect.set(x, y, x + tileW, y + dp(24));
            fill(canvas, mRect, dp(12), on ? mHi : 0x1AFFFFFF);
            mFill.setColor(on ? mDeep : 0x99FFFFFF);
            canvas.drawCircle(x + dp(12.5f), y + dp(12), dp(4.5f), mFill);
            mRect.set(x + dp(22), y + dp(10.5f), x + tileW - dp(8), y + dp(13.5f));
            fill(canvas, mRect, dp(1.5f), on ? mDeep : 0x59FFFFFF);
        }
    }

    private void drawNotifications(Canvas canvas, float w, float h) {
        float glow = 0.55f + 0.45f * (float) Math.sin(mPhase * 2 * Math.PI);
        mRect.set(w / 2 - dp(21), h / 2 - dp(36), w / 2 + dp(21), h / 2 + dp(36));
        float[][] halo = {{9, 0.18f}, {6, 0.3f}, {3.5f, 0.5f}};
        for (float[] ring : halo) {
            mLine.setStrokeWidth(dp(ring[0]));
            mLine.setColor(ColorUtils.setAlphaComponent(mHi, Math.round(255 * ring[1] * glow)));
            canvas.drawRoundRect(mRect, dp(11), dp(11), mLine);
        }
        fill(canvas, mRect, dp(11), Color.BLACK);
        mLine.setStrokeWidth(dp(2));
        mLine.setColor(mHi);
        canvas.drawRoundRect(mRect, dp(11), dp(11), mLine);
        float top = mRect.top;
        mRect.set(w / 2 - dp(11), top + dp(7), w / 2 + dp(11), top + dp(12));
        fill(canvas, mRect, dp(2.5f), 0x8CFFFFFF);
        text(canvas, time(), w / 2, top + dp(30), 10,
                Typeface.create("sans-serif-light", Typeface.NORMAL), Color.WHITE,
                Paint.Align.CENTER);
    }

    private void drawTheme(Canvas canvas, float w, float h) {
        mText.setTypeface(Typeface.create(mFont, Typeface.BOLD));
        mText.setTextSize(dp(30));
        float aa = mText.measureText("Aa");
        float total = aa + dp(10) + dp(50) + dp(10) + dp(32);
        float x = (w - total) / 2;
        float cy = h / 2;
        text(canvas, "Aa", x, cy, 30, Typeface.create(mFont, Typeface.BOLD), mHi,
                Paint.Align.LEFT);

        x += aa + dp(10);
        int[] dots = {mHi, mMid, 0xFFF2F2F2};
        for (int i = 0; i < dots.length; i++) {
            float cx = x + dp(11) + i * dp(14);
            mFill.setColor(dots[i]);
            canvas.drawCircle(cx, cy, dp(11), mFill);
            mLine.setStrokeWidth(dp(2));
            mLine.setColor(0xFF111111);
            canvas.drawCircle(cx, cy, dp(10), mLine);
        }

        x += dp(50) + dp(10);
        mRect.set(x, cy - dp(26), x + dp(32), cy + dp(26));
        mFill.setShader(new LinearGradient(mRect.left, mRect.top, mRect.right, mRect.bottom,
                mMid, 0xFF050506, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(mRect, dp(8), dp(8), mFill);
        mFill.setShader(null);
        Path mark = PathParser.createPathFromPathData(MARK);
        mMatrix.setScale(dp(28) / 100f, dp(28) / 100f);
        mMatrix.postTranslate(x + dp(2), cy - dp(10.2f));
        mark.transform(mMatrix);
        mFill.setColor(mHi);
        canvas.drawPath(mark, mFill);
    }

    private void drawLockScreen(Canvas canvas, float w, float h) {
        String date = DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(),
                "EEEMMMd"), System.currentTimeMillis()).toString().toUpperCase(Locale.getDefault());
        mText.setLetterSpacing(0.06f);
        text(canvas, date, w / 2, h / 2 - dp(27), 9,
                Typeface.create("sans-serif-medium", Typeface.NORMAL), 0xBFFFFFFF,
                Paint.Align.CENTER);
        mText.setLetterSpacing(0);
        text(canvas, time(), w / 2, h / 2 - dp(6), 30,
                Typeface.create("sans-serif-light", Typeface.NORMAL), Color.WHITE,
                Paint.Align.CENTER);
        float cy = h / 2 + dp(23);
        mLine.setStrokeWidth(dp(5));
        mLine.setColor(ColorUtils.setAlphaComponent(mHi, 0x4D));
        canvas.drawCircle(w / 2, cy, dp(11), mLine);
        mLine.setStrokeWidth(dp(1.5f));
        mLine.setColor(mHi);
        canvas.drawCircle(w / 2, cy, dp(11), mLine);
        icon(canvas, FINGERPRINT, w / 2 - dp(7), cy - dp(7), dp(14), 24, 1.8f, mHi);
    }

    private void drawNavigation(Canvas canvas, float w, float h) {
        float bottom = h - dp(23);
        float left = (w - dp(BARS.length * 5 + (BARS.length - 1) * 3)) / 2;
        for (int i = 0; i < BARS.length; i++) {
            float scale = mAnimator == null ? 1f
                    : 0.55f + 0.45f * Math.abs((float) Math.sin(mPhase * 2 * Math.PI + i * 0.62));
            float x = left + i * dp(8);
            mRect.set(x, bottom - dp(BARS[i]) * scale, x + dp(5), bottom);
            fill(canvas, mRect, dp(2.5f), mHi);
        }
        mRect.set(w / 2 - dp(22), h - dp(15), w / 2 + dp(22), h - dp(10));
        fill(canvas, mRect, dp(2.5f), 0xD9FFFFFF);
    }

    /** Static example of Portal. No queries, keyboard or animation in the header. */
    private void drawPortal(Canvas canvas, float w, float h) {
        float cx = w / 2, cy = h / 2 + dp(3);
        float half = Math.min(cx - dp(2), dp(65));
        float left = cx - half, right = cx + half;
        float bar = cy - dp(13), row = cy + dp(14);
        float radius = dp(9);
        mRect.set(left, bar - dp(12), right, bar + dp(12));
        fill(canvas, mRect, radius, ColorUtils.setAlphaComponent(mDeep, 218));
        mLine.setStrokeWidth(dp(0.9f));
        mLine.setColor(mHi);
        canvas.drawRoundRect(mRect, radius, radius, mLine);

        Path mark = PathParser.createPathFromPathData(MARK);
        mMatrix.setScale(dp(14) / 100f, dp(14) / 100f);
        mMatrix.postTranslate(left + dp(7), bar - dp(5.1f));
        mark.transform(mMatrix);
        mFill.setColor(mHi);
        canvas.drawPath(mark, mFill);
        mLine.setColor(mSoft);
        canvas.drawLine(left + dp(26), bar - dp(6), left + dp(26), bar + dp(6), mLine);
        float x = left + dp(32);
        text(canvas, "Wi", x, bar, 10, mFont, Color.WHITE, Paint.Align.LEFT);
        float caret = x + mText.measureText("Wi") + dp(1.5f);
        mLine.setColor(mHi);
        canvas.drawLine(caret, bar - dp(5), caret, bar + dp(5), mLine);
        icon(canvas, "M6 6L18 18M18 6L6 18", right - dp(19), bar - dp(7),
                dp(14), 24, 2.3f, Color.WHITE);

        mRect.set(left, row - dp(11), right, row + dp(11));
        fill(canvas, mRect, radius, ColorUtils.setAlphaComponent(mDeep, 192));
        mLine.setStrokeWidth(dp(0.7f));
        mLine.setColor(mSoft);
        canvas.drawRoundRect(mRect, radius, radius, mLine);
        icon(canvas, WIFI, left + dp(6), row - dp(7), dp(15), 24, 2.4f, mHi);
        text(canvas, "Wi-Fi", x, row, 9, mFont, Color.WHITE, Paint.Align.LEFT);
        icon(canvas, "M9 5L16 12L9 19", right - dp(18), row - dp(6),
                dp(12), 24, 2.5f, mHi);
    }

    private void drawGaming(Canvas canvas, float w, float h) {
        float cx = w / 2;
        float cy = h / 2;
        mRect.set(cx - dp(40), cy - dp(21), cx + dp(40), cy + dp(21));
        float[][] halo = {{9, 0.14f}, {6, 0.24f}, {3.5f, 0.4f}};
        for (float[] ring : halo) {
            mLine.setStrokeWidth(dp(ring[0]));
            mLine.setColor(ColorUtils.setAlphaComponent(mHi, Math.round(255 * ring[1])));
            canvas.drawRoundRect(mRect, dp(11), dp(11), mLine);
        }
        fill(canvas, mRect, dp(11), Color.BLACK);
        mLine.setStrokeWidth(dp(2));
        mLine.setColor(mHi);
        canvas.drawRoundRect(mRect, dp(11), dp(11), mLine);
        float left = mRect.left;
        float right = mRect.right;
        mRect.set(left + dp(11), cy - dp(2.5f), left + dp(27), cy + dp(2.5f));
        fill(canvas, mRect, dp(2), 0xD9FFFFFF);
        mRect.set(left + dp(16.5f), cy - dp(8), left + dp(21.5f), cy + dp(8));
        fill(canvas, mRect, dp(2), 0xD9FFFFFF);
        mFill.setColor(mHi);
        canvas.drawCircle(right - dp(14), cy - dp(5), dp(4), mFill);
        mFill.setColor(0x8CFFFFFF);
        canvas.drawCircle(right - dp(24), cy + dp(5), dp(4), mFill);
    }

    private void drawMisc(Canvas canvas, float w, float h) {
        float pad = dp(10);
        float top = h / 2 - dp(22.5f);
        pill(canvas, getContext().getString(R.string.remixer_preview_pif), pad,
                top + dp(10), mSoft, 1);
        pill(canvas, getContext().getString(R.string.remixer_preview_trickystore), pad,
                top + dp(35), 0x1AFFFFFF, 2);
    }

    /** Draws a pill with optional leading mark (1 shield, 2 dot); returns its right edge. */
    private float pill(Canvas canvas, String label, float x, float cy, int color, int lead) {
        mText.setTypeface(Typeface.DEFAULT_BOLD);
        mText.setTextSize(dp(lead == 0 ? 10 : 9.5f));
        float leadW = lead == 0 ? 0 : dp(lead == 1 ? 11 : 7) + dp(6);
        float width = dp(16) + leadW + mText.measureText(label);
        mRect.set(x, cy - dp(10), x + width, cy + dp(10));
        fill(canvas, mRect, dp(10), color);
        float tx = x + dp(8);
        if (lead == 1) {
            icon(canvas, SHIELD, tx, cy - dp(5.5f), dp(11), 24, 2.4f, mHi);
        } else if (lead == 2) {
            mFill.setColor(mHi);
            canvas.drawCircle(tx + dp(3.5f), cy, dp(3.5f), mFill);
        }
        text(canvas, label, tx + leadW, cy, lead == 0 ? 10 : 9.5f, Typeface.DEFAULT_BOLD,
                Color.WHITE, Paint.Align.LEFT);
        return x + width;
    }

    private void icon(Canvas canvas, String data, float x, float y, float size, float box,
            float stroke, int color) {
        Path path = PathParser.createPathFromPathData(data);
        mMatrix.setScale(size / box, size / box);
        mMatrix.postTranslate(x, y);
        path.transform(mMatrix);
        mLine.setStrokeWidth(stroke * size / box);
        mLine.setColor(color);
        canvas.drawPath(path, mLine);
    }

    /** Draws text vertically centered on cy. */
    private void text(Canvas canvas, String value, float x, float cy, float sizeDp,
            Typeface typeface, int color, Paint.Align align) {
        mText.setTypeface(typeface);
        mText.setTextSize(dp(sizeDp));
        mText.setColor(color);
        mText.setTextAlign(align);
        Paint.FontMetrics m = mText.getFontMetrics();
        canvas.drawText(value, x, cy - (m.ascent + m.descent) / 2, mText);
        mText.setTextAlign(Paint.Align.LEFT);
    }

    private void fill(Canvas canvas, RectF rect, float radius, int color) {
        mFill.setShader(null);
        mFill.setColor(color);
        canvas.drawRoundRect(rect, radius, radius, mFill);
    }

    private String time() {
        return DateFormat.format(DateFormat.is24HourFormat(getContext()) ? "H:mm" : "h:mm",
                System.currentTimeMillis()).toString();
    }

    private float dp(float value) {
        return value * mDp;
    }
}
