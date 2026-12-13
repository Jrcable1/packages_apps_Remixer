/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/** Battery health as a ring around the percentage. */
public class HealthRingView extends View {
    private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mArc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mOval = new RectF();
    private int mPercent;
    private String mLabel = "";

    public HealthRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float stroke = ChargeUi.dp(context, 7);
        mTrack.setStyle(Paint.Style.STROKE);
        mTrack.setStrokeWidth(stroke);
        mArc.setStyle(Paint.Style.STROKE);
        mArc.setStrokeWidth(stroke);
        mArc.setStrokeCap(Paint.Cap.ROUND);
        mText.setTextAlign(Paint.Align.CENTER);
        mText.setTypeface(Typeface.create(Typeface.DEFAULT, 700, false));
        mText.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 19,
                getResources().getDisplayMetrics()));
    }

    public void set(int percent, String label, int track, int arc, int text) {
        mPercent = Math.max(0, Math.min(100, percent));
        mLabel = label;
        mTrack.setColor(track);
        mArc.setColor(arc);
        mText.setColor(text);
        setContentDescription(label);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float inset = ChargeUi.dp(getContext(), 6);
        mOval.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(mOval, 0, 360, false, mTrack);
        if (mPercent > 0) {
            canvas.drawArc(mOval, -90, 360f * mPercent / 100, false, mArc);
        }
        Paint.FontMetrics metrics = mText.getFontMetrics();
        canvas.drawText(mLabel, getWidth() / 2f,
                getHeight() / 2f - (metrics.ascent + metrics.descent) / 2, mText);
    }
}
