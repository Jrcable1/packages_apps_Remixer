/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.android.settings.R;

import java.text.NumberFormat;

/** Watts, battery level and temperature of one charge, in three lanes that read on touch. */
public class ChargeChartView extends View {

    public interface OnScrubListener {
        void onScrub(int index);
    }

    private static final float A0 = 24;
    private static final float A1 = 112;
    private static final float B0 = 148;
    private static final float B1 = 178;
    private static final float C0 = 214;
    private static final float C1 = 240;

    private final float mDp;
    private final int mSlop;
    private final Paint mGrid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHead = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHeadValue = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final NumberFormat mInteger = NumberFormat.getIntegerInstance();
    private ChargeSession mSession;
    private ChargeUi.Palette mPalette;
    private OnScrubListener mListener;
    private int mScrub = -1;
    private float mX0;
    private float mX1;
    private double mStep;
    private double mWattsMax;
    private int mTempLow;
    private int mTempHigh;
    private float mDownX;
    private float mDownY;
    private boolean mDragging;

    public ChargeChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mDp = getResources().getDisplayMetrics().density;
        mSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        mGrid.setStrokeWidth(mDp);
        mGrid.setColor(0x1CFFFFFF);
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeWidth(2 * mDp);
        mLine.setStrokeJoin(Paint.Join.ROUND);
        mLine.setStrokeCap(Paint.Cap.ROUND);
        mDash.setStyle(Paint.Style.STROKE);
        mDash.setStrokeWidth(1.5f * mDp);
        mDash.setPathEffect(new DashPathEffect(new float[] {6 * mDp, 4 * mDp}, 0));
        mTick.setTextSize(sp(10));
        mTick.setColor(0x9EFFFFFF);
        mTick.setFontFeatureSettings("tnum");
        mHead.setTextSize(sp(11));
        mHead.setTypeface(Typeface.create(Typeface.DEFAULT, 600, false));
        mHeadValue.setTextSize(sp(11));
        mHeadValue.setColor(0xCCFFFFFF);
        mHeadValue.setTextAlign(Paint.Align.RIGHT);
    }

    public void setSession(ChargeSession session, ChargeUi.Palette palette, int scrub) {
        mSession = session;
        mPalette = palette;
        mScrub = scrub;
        invalidate();
    }

    public void setOnScrubListener(OnScrubListener listener) {
        mListener = listener;
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                getResources().getDisplayMetrics());
    }

    private float x(double seconds) {
        return (float) (mX0 + seconds / mSession.xMax * (mX1 - mX0));
    }

    private float yWatts(double watts) {
        return (float) (A1 - watts / mWattsMax * (A1 - A0)) * mDp;
    }

    private float yLevel(double level) {
        return (float) (B1 - level / 100 * (B1 - B0)) * mDp;
    }

    private float yTemp(double temp) {
        return (float) (C1 - (temp - mTempLow) / (mTempHigh - mTempLow) * (C1 - C0)) * mDp;
    }

    private boolean ready() {
        return mSession != null && mPalette != null && mSession.points.length > 1;
    }

    private void scale() {
        ChargeSession s = mSession;
        mX0 = 36 * mDp;
        mX1 = getWidth() - 8 * mDp;
        mStep = s.peak <= 30 ? 10 : s.peak <= 60 ? 20 : s.peak <= 150 ? 50 : 100;
        mWattsMax = Math.max(mStep * 2, Math.ceil(s.peak / mStep) * mStep);
        double high = s.temp;
        double low = Double.MAX_VALUE;
        for (double[] point : s.points) {
            high = Math.max(high, point[3]);
            low = Math.min(low, point[3]);
        }
        mTempHigh = (int) Math.ceil(high);
        mTempLow = Math.min((int) Math.floor(low), mTempHigh - 4);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!ready()) {
            return;
        }
        scale();
        ChargeSession s = mSession;
        ChargeUi.Palette p = mPalette;
        for (double k = 0; k <= mWattsMax + 0.01; k += mStep) {
            canvas.drawLine(mX0, yWatts(k), mX1, yWatts(k), mGrid);
        }
        for (float y : new float[] {B0, B1, C0, C1}) {
            canvas.drawLine(mX0, y * mDp, mX1, y * mDp, mGrid);
        }

        mFill.setColor(ChargeUi.alpha(p.accent, 0.16f));
        canvas.drawPath(area(1, A1 * mDp), mFill);
        mFill.setColor(ChargeUi.alpha(p.level, 0.08f));
        canvas.drawPath(area(2, B1 * mDp), mFill);

        float full = x(s.fullAt);
        if (s.idle) {
            mDash.setColor(ChargeUi.alpha(p.level, 0.6f));
            canvas.drawLine(full, (A0 - 6) * mDp, full, C1 * mDp, mDash);
        }

        mLine.setColor(p.accent);
        canvas.drawPath(line(1), mLine);
        mLine.setColor(p.level);
        canvas.drawPath(line(2), mLine);
        mLine.setColor(p.temp);
        canvas.drawPath(line(3), mLine);

        double[] peak = s.points[s.peakIndex()];
        dot(canvas, x(peak[0]), yWatts(peak[1]), 4, p.accent);

        if (mScrub >= 0 && mScrub < s.real) {
            double[] point = s.points[mScrub];
            float px = x(point[0]);
            mGrid.setColor(0x8CFFFFFF);
            canvas.drawLine(px, A0 * mDp, px, C1 * mDp, mGrid);
            mGrid.setColor(0x1CFFFFFF);
            dot(canvas, px, yWatts(point[1]), 4.5f, p.accent);
            dot(canvas, px, yLevel(point[2]), 4.5f, p.level);
            dot(canvas, px, yTemp(point[3]), 4.5f, p.temp);
        }

        Context context = getContext();
        head(canvas, 0, p.accent, context.getString(R.string.charge_report_watts),
                context.getString(R.string.charge_report_chart_peak, s.peak));
        head(canvas, 126, p.level, context.getString(R.string.charge_report_battery),
                context.getString(R.string.charge_report_chart_range, s.from, s.to));
        head(canvas, 192, p.temp, context.getString(R.string.charge_report_temp),
                context.getString(R.string.charge_report_chart_max, s.temp));

        mTick.setTextAlign(Paint.Align.RIGHT);
        float labelRight = 28 * mDp;
        for (double k = 0; k <= mWattsMax + 0.01; k += mStep) {
            text(canvas, mTick, mInteger.format(Math.round(k)), labelRight, yWatts(k));
        }
        text(canvas, mTick, context.getString(R.string.charge_report_percent, 100), labelRight,
                B0 * mDp);
        text(canvas, mTick, context.getString(R.string.charge_report_percent, 0), labelRight,
                B1 * mDp);
        text(canvas, mTick, mInteger.format(mTempHigh) + "°", labelRight, C0 * mDp);
        text(canvas, mTick, mInteger.format(mTempLow) + "°", labelRight, C1 * mDp);

        mTick.setTextAlign(Paint.Align.LEFT);
        double minutes = s.xMax / 60;
        int every = 240;
        for (int q : new int[] {1, 2, 5, 10, 15, 20, 30, 60, 120}) {
            if (minutes / q <= 5) {
                every = q;
                break;
            }
        }
        float width = getWidth();
        for (int m = 0; m <= minutes + 0.01; m += every) {
            String label = m + every > minutes + 0.01
                    ? context.getString(R.string.charge_report_minutes, m)
                    : mInteger.format(m);
            float labelWidth = mTick.measureText(label);
            float left = Math.min(width - labelWidth, x(m * 60.0) - labelWidth / 2);
            text(canvas, mTick, label, left, 252 * mDp);
        }

        if (s.idle) {
            mHead.setColor(0xDBFFFFFF);
            text(canvas, mHead, context.getString(R.string.charge_report_full), full + 6 * mDp,
                    26 * mDp);
        }
    }

    private float lane(int column, double value) {
        return column == 1 ? yWatts(value) : column == 2 ? yLevel(value) : yTemp(value);
    }

    private Path line(int column) {
        mPath.rewind();
        double[][] points = mSession.points;
        for (int i = 0; i < points.length; i++) {
            float px = x(points[i][0]);
            float py = lane(column, points[i][column]);
            if (i == 0) {
                mPath.moveTo(px, py);
            } else {
                mPath.lineTo(px, py);
            }
        }
        return mPath;
    }

    private Path area(int column, float base) {
        double[][] points = mSession.points;
        line(column);
        mPath.lineTo(x(points[points.length - 1][0]), base);
        mPath.lineTo(x(points[0][0]), base);
        mPath.close();
        return mPath;
    }

    private void dot(Canvas canvas, float cx, float cy, float radius, int color) {
        mDot.setStyle(Paint.Style.FILL);
        mDot.setColor(color);
        canvas.drawCircle(cx, cy, radius * mDp, mDot);
        mDot.setStyle(Paint.Style.STROKE);
        mDot.setStrokeWidth(2 * mDp);
        mDot.setColor(mPalette.surf);
        canvas.drawCircle(cx, cy, radius * mDp, mDot);
    }

    private void head(Canvas canvas, float top, int color, String title, String value) {
        float center = (top + 7) * mDp;
        mFill.setColor(color);
        canvas.drawRoundRect(0, center - 1.5f * mDp, 12 * mDp, center + 1.5f * mDp, 2 * mDp,
                2 * mDp, mFill);
        mHead.setColor(0xFFFFFFFF);
        text(canvas, mHead, title, 18 * mDp, center);
        text(canvas, mHeadValue, value, getWidth(), center);
    }

    private static void text(Canvas canvas, Paint paint, String text, float x, float centerY) {
        Paint.FontMetrics metrics = paint.getFontMetrics();
        canvas.drawText(text, x, centerY - (metrics.ascent + metrics.descent) / 2, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!ready() || mSession.real == 0) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDownX = event.getX();
                mDownY = event.getY();
                mDragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!mDragging) {
                    float dx = Math.abs(event.getX() - mDownX);
                    float dy = Math.abs(event.getY() - mDownY);
                    if (dx > mSlop && dx > dy) {
                        mDragging = true;
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                }
                if (mDragging) {
                    pick(event.getX());
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!mDragging) {
                    pick(event.getX());
                    performClick();
                }
                mDragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                mDragging = false;
                return true;
            default:
                return true;
        }
    }

    private void pick(float touchX) {
        scale();
        int best = 0;
        float distance = Float.MAX_VALUE;
        for (int i = 0; i < mSession.real; i++) {
            float d = Math.abs(x(mSession.points[i][0]) - touchX);
            if (d < distance) {
                distance = d;
                best = i;
            }
        }
        if (best != mScrub) {
            mScrub = best;
            invalidate();
            if (mListener != null) {
                mListener.onScrub(best);
            }
        }
    }
}
