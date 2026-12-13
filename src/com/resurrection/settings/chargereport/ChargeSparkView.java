/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/** A deck card's watts curve, scaled to the highest peak in the deck. */
public class ChargeSparkView extends View {
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mArea = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private ChargeSession mSession;
    private double mPeak = 1;

    public ChargeSparkView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeWidth(ChargeUi.dp(context, 2));
        mLine.setStrokeJoin(Paint.Join.ROUND);
        mLine.setStrokeCap(Paint.Cap.ROUND);
    }

    public void set(ChargeSession session, double peak, int ink, int wash) {
        mSession = session;
        mPeak = Math.max(peak, 0.1);
        mLine.setColor(ink);
        mArea.setColor(wash);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mSession == null || mSession.points.length < 2) {
            return;
        }
        double[][] points = mSession.points;
        float sx = getWidth() / 84f;
        float sy = getHeight() / 30f;
        mPath.rewind();
        for (int i = 0; i < points.length; i++) {
            float x = (float) (2 + points[i][0] / mSession.xMax * 80) * sx;
            float y = (float) (28 - points[i][1] / mPeak * 25) * sy;
            if (i == 0) {
                mPath.moveTo(x, y);
            } else {
                mPath.lineTo(x, y);
            }
        }
        canvas.drawPath(mPath, mLine);
        mPath.lineTo((float) (2 + points[points.length - 1][0] / mSession.xMax * 80) * sx,
                28 * sy);
        mPath.lineTo((float) (2 + points[0][0] / mSession.xMax * 80) * sx, 28 * sy);
        mPath.close();
        canvas.drawPath(mPath, mArea);
    }
}
