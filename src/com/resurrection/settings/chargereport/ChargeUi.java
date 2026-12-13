/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

/** Colors and drawables shared by the Charge reports cards. */
final class ChargeUi {

    private ChargeUi() {
    }

    static final class Palette {
        final int accent;
        final int surf;
        final int hot;
        final int level;
        final int temp;
        final int primary;
        final int onPrimary;
        final int card;
        final int tile;
        final int ink;
        final int mute;
        final int outline;
        final int outlineVariant;
        final int divider;

        Palette(Context context) {
            float[] hsl = new float[3];
            ColorUtils.colorToHSL(context.getColor(android.R.color.system_accent1_500), hsl);
            float hue = hsl[0];
            float sat = hsl[1] < 0.12f ? 0f : 1f;
            accent = hsl(hue, 0.95f * sat, 0.74f);
            surf = hsl(hue, 0.4f * sat, 0.1f);
            hot = hsl(hue, 0.75f * sat, 0.36f);
            level = hsl(hue, 0.41f * sat, 0.91f);
            temp = hsl(hue, 0.13f * sat, 0.69f);
            primary = context.getColor(com.android.internal.R.color.materialColorPrimary);
            onPrimary = context.getColor(com.android.internal.R.color.materialColorOnPrimary);
            card = context.getColor(com.android.internal.R.color.materialColorSurfaceContainerHigh);
            tile = context.getColor(
                    com.android.internal.R.color.materialColorSurfaceContainerHighest);
            ink = context.getColor(com.android.internal.R.color.materialColorOnSurface);
            mute = context.getColor(com.android.internal.R.color.materialColorOnSurfaceVariant);
            outline = context.getColor(com.android.internal.R.color.materialColorOutline);
            outlineVariant = context.getColor(
                    com.android.internal.R.color.materialColorOutlineVariant);
            divider = ColorUtils.blendARGB(card, outlineVariant, 0.5f);
        }

        private static int hsl(float hue, float sat, float light) {
            return ColorUtils.HSLToColor(new float[] {hue, sat, light});
        }
    }

    static float dp(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    static int alpha(int color, float alpha) {
        return ColorUtils.setAlphaComponent(color, Math.round(alpha * 255));
    }

    static GradientDrawable round(Context context, int color, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    static GradientDrawable outline(Context context, int stroke, float radiusDp) {
        GradientDrawable drawable = round(context, Color.TRANSPARENT, radiusDp);
        drawable.setStroke(Math.round(dp(context, 1)), stroke);
        return drawable;
    }

    static Drawable pressable(Context context, int fill, int ring, float ringDp, float radiusDp,
            int content) {
        GradientDrawable shape = round(context, fill, radiusDp);
        shape.setStroke(Math.round(dp(context, ringDp)), ring);
        return new RippleDrawable(ColorStateList.valueOf(alpha(content, 0.2f)), shape,
                round(context, Color.WHITE, radiusDp));
    }

    static GradientDrawable stage(Context context, Palette palette) {
        GradientDrawable drawable = round(context, palette.surf, 26);
        drawable.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        drawable.setGradientCenter(0.92f, -0.08f);
        drawable.setGradientRadius(dp(context, 400));
        drawable.setColors(new int[] {palette.hot, palette.surf, palette.surf},
                new float[] {0f, 0.72f, 1f});
        return drawable;
    }

    static void dot(TextView view, CharSequence text, int color) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        int size = Math.round(dp(view.getContext(), 8));
        dot.setBounds(0, 0, size, size);
        view.setCompoundDrawablesRelative(dot, null, null, null);
        view.setText(text);
    }

    static void tiles(LinearLayout row, CharSequence[] labels, CharSequence[] values, int fill,
            int labelColor, int valueColor, int valueSp, int padDp) {
        Context context = row.getContext();
        row.removeAllViews();
        int pad = Math.round(dp(context, padDp));
        int gap = Math.round(dp(context, 8));
        for (int i = 0; i < labels.length; i++) {
            LinearLayout tile = new LinearLayout(context);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setBackground(round(context, fill, 14));
            tile.setPadding(pad, Math.round(dp(context, 9)), pad, Math.round(dp(context, 10)));
            tile.addView(text(context, labels[i], 11, labelColor, 400));
            TextView value = text(context, values[i], valueSp, valueColor, 700);
            value.setAutoSizeTextTypeUniformWithConfiguration(9, valueSp, 1,
                    TypedValue.COMPLEX_UNIT_SP);
            LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.round(dp(context, valueSp + 6)));
            valueLp.topMargin = Math.round(dp(context, 2));
            tile.addView(value, valueLp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginStart(i == 0 ? 0 : gap);
            row.addView(tile, lp);
        }
    }

    static TextView text(Context context, CharSequence value, int sp, int color, int weight) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(Typeface.DEFAULT, weight, false));
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        return view;
    }
}
