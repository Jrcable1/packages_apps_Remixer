/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.Arrays;
import java.util.function.IntConsumer;

/** One line of choice chips, squeezed to equal widths when they don't fit. */
public class ChipRow extends ViewGroup {
    private final int mGap;
    private final int mHeight;
    private final int mMinWidth;
    private int mPadding;

    public ChipRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        mGap = Math.round(ChargeUi.dp(context, 8));
        mHeight = Math.round(ChargeUi.dp(context, 40));
        mMinWidth = Math.round(ChargeUi.dp(context, 64));
    }

    public void setChips(CharSequence[] labels, int selected, boolean enabled, int paddingDp,
            ChargeUi.Palette palette, IntConsumer onPick) {
        Context context = getContext();
        mPadding = Math.round(ChargeUi.dp(context, paddingDp));
        removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            boolean on = i == selected;
            TextView chip = new TextView(context);
            chip.setText(labels[i]);
            chip.setGravity(Gravity.CENTER);
            chip.setMaxLines(1);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            chip.setTypeface(Typeface.create(Typeface.DEFAULT, 600, false));
            chip.setTextColor(on ? palette.onPrimary : palette.ink);
            chip.setBackground(ChargeUi.pressable(context, on ? palette.primary : Color.TRANSPARENT,
                    on ? palette.primary : palette.outlineVariant, 1, 20,
                    on ? palette.onPrimary : palette.ink));
            chip.setSelected(on);
            chip.setEnabled(enabled);
            final int index = i;
            chip.setOnClickListener(v -> onPick.accept(index));
            addView(chip);
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int count = getChildCount();
        int[] widths = new int[count];
        int used = Math.max(0, count - 1) * mGap;
        for (int i = 0; i < count; i++) {
            TextView chip = (TextView) getChildAt(i);
            int text = (int) Math.ceil(chip.getPaint().measureText(chip.getText().toString()));
            widths[i] = Math.max(mMinWidth, text + 2 * mPadding);
            used += widths[i];
        }
        int available = MeasureSpec.getSize(widthSpec);
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED && used > available
                && count > 0) {
            Arrays.fill(widths, (available - (count - 1) * mGap) / count);
            used = available;
        }
        int height = MeasureSpec.makeMeasureSpec(mHeight, MeasureSpec.EXACTLY);
        for (int i = 0; i < count; i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(widths[i], MeasureSpec.EXACTLY),
                    height);
        }
        setMeasuredDimension(resolveSize(used, widthSpec), resolveSize(mHeight, heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int x = rtl ? right - left : 0;
        for (int i = 0; i < getChildCount(); i++) {
            View chip = getChildAt(i);
            int width = chip.getMeasuredWidth();
            if (rtl) {
                chip.layout(x - width, 0, x, mHeight);
                x -= width + mGap;
            } else {
                chip.layout(x, 0, x + width, mHeight);
                x += width + mGap;
            }
        }
    }
}
