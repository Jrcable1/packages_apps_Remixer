/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.internal.rr.BypassChargeController;
import com.android.settings.R;

/** Battery cycle count and estimated capacity health header card, with "--" fallback. */
public class BatteryHealthPreference extends Preference {
    private static final String FALLBACK = "--";

    private String mHealthText = FALLBACK;
    private String mCyclesText = FALLBACK;
    private String mDetailText;

    public BatteryHealthPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.remixer_battery_health_header);
        setSelectable(false);
        setPersistent(false);
    }

    /** Updates the displayed values after a background probe. */
    public void setMetrics(String healthText, String cyclesText, String detailText) {
        mHealthText = TextUtils.isEmpty(healthText) ? FALLBACK : healthText;
        mCyclesText = TextUtils.isEmpty(cyclesText) ? FALLBACK : cyclesText;
        mDetailText = detailText;
        notifyChanged();
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        final Context context = getContext();
        final float density = context.getResources().getDisplayMetrics().density;
        final int surface = context.getColor(
                com.android.internal.R.color.materialColorSurfaceContainerHigh);
        final int outline = context.getColor(
                com.android.internal.R.color.materialColorOutlineVariant);
        final int onSurface = context.getColor(
                com.android.internal.R.color.materialColorOnSurface);
        final int muted = context.getColor(
                com.android.internal.R.color.materialColorOnSurfaceVariant);

        final View card = holder.findViewById(R.id.battery_health_card);
        if (card != null) {
            final GradientDrawable bg = new GradientDrawable();
            bg.setColor(surface);
            bg.setCornerRadius(22f * density);
            bg.setStroke(Math.max(1, Math.round(density)), outline);
            card.setBackground(bg);
        }

        final Typeface bold = Typeface.create(Typeface.DEFAULT, 600, false);
        final TextView heading = (TextView) holder.findViewById(R.id.battery_health_heading);
        if (heading != null) {
            heading.setTypeface(bold);
            heading.setTextColor(muted);
        }
        final TextView healthValue = (TextView) holder.findViewById(
                R.id.battery_health_percent_value);
        if (healthValue != null) {
            healthValue.setTypeface(bold);
            healthValue.setTextColor(onSurface);
            healthValue.setText(mHealthText);
        }
        final TextView healthLabel = (TextView) holder.findViewById(
                R.id.battery_health_percent_label);
        if (healthLabel != null) {
            healthLabel.setTextColor(muted);
        }
        final TextView cyclesValue = (TextView) holder.findViewById(
                R.id.battery_health_cycles_value);
        if (cyclesValue != null) {
            cyclesValue.setTypeface(bold);
            cyclesValue.setTextColor(onSurface);
            cyclesValue.setText(mCyclesText);
        }
        final TextView cyclesLabel = (TextView) holder.findViewById(
                R.id.battery_health_cycles_label);
        if (cyclesLabel != null) {
            cyclesLabel.setTextColor(muted);
        }
        final TextView detail = (TextView) holder.findViewById(R.id.battery_health_detail);
        if (detail != null) {
            detail.setTextColor(muted);
            if (!TextUtils.isEmpty(mDetailText)) {
                detail.setText(mDetailText);
                detail.setVisibility(View.VISIBLE);
            } else {
                detail.setVisibility(View.GONE);
            }
        }
    }

    /** Snapshot of battery cycle & capacity sysfs reads, safe to run off the main thread. */
    static final class Snapshot {
        final String health;
        final String cycles;
        final String detail;

        Snapshot(String health, String cycles, String detail) {
            this.health = health;
            this.cycles = cycles;
            this.detail = detail;
        }
    }

    /** Reads kernel sysfs nodes safely, falling back to sticky battery extras or "--". */
    static Snapshot readSnapshot(Context context) {
        Intent battery = null;
        try {
            battery = context.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        } catch (RuntimeException ignored) {
        }
        final int cycleCount = BypassChargeController.readBatteryCycleCount(battery);
        final int health = BypassChargeController.readBatteryHealthPercent();
        final long[] capacity = BypassChargeController.readBatteryCapacityMah();

        final String cyclesText = cycleCount >= 0 ? String.valueOf(cycleCount) : FALLBACK;
        final String healthText = health > 0
                ? context.getString(R.string.charge_report_health_percent, health) : FALLBACK;
        final String detailText = capacity != null
                ? context.getString(R.string.charge_report_health_capacity_detail,
                        capacity[0], capacity[1])
                : null;
        return new Snapshot(healthText, cyclesText, detailText);
    }
}
