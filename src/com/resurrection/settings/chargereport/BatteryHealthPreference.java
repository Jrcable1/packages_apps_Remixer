/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.util.AttributeSet;
import android.view.View;

import com.android.internal.rr.BypassChargeController;
import com.android.settings.R;

import java.text.NumberFormat;

/** Battery health from the fuel gauge: the ring, charge cycles and capacities. */
public class BatteryHealthPreference extends ChargeCardPreference {
    private static final String FALLBACK = "--";

    private Snapshot mSnapshot = new Snapshot(-1, -1, -1, -1);

    public BatteryHealthPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setLayoutResource(R.layout.remixer_battery_health_header);
        setBinder(this::bind);
    }

    void setSnapshot(Snapshot snapshot) {
        mSnapshot = snapshot;
        refresh();
    }

    private void bind(View root) {
        Context context = getContext();
        ChargeUi.Palette palette = new ChargeUi.Palette(context);
        Snapshot s = mSnapshot;
        root.findViewById(R.id.health_card).setBackground(
                ChargeUi.round(context, palette.card, 22));
        ((HealthRingView) root.findViewById(R.id.health_ring)).set(s.health,
                s.health > 0 ? context.getString(R.string.charge_report_health_percent, s.health)
                        : FALLBACK,
                ChargeUi.alpha(palette.ink, 0.12f), palette.primary, palette.ink);
        ChargeUi.tiles(root.findViewById(R.id.health_tiles), new CharSequence[] {
                context.getString(R.string.charge_report_health_cycles),
                context.getString(R.string.charge_report_health_full),
                context.getString(R.string.charge_report_health_design)
        }, new CharSequence[] {
                s.cycles >= 0 ? String.valueOf(s.cycles) : FALLBACK,
                mah(context, s.full),
                mah(context, s.design)
        }, palette.tile, palette.mute, palette.ink, 15, 10);
    }

    private static String mah(Context context, long value) {
        return value > 0 ? context.getString(R.string.charge_report_mah,
                NumberFormat.getIntegerInstance().format(value)) : FALLBACK;
    }

    static final class Snapshot {
        final int health;
        final int cycles;
        final long full;
        final long design;

        Snapshot(int health, int cycles, long full, long design) {
            this.health = health;
            this.cycles = cycles;
            this.full = full;
            this.design = design;
        }
    }

    static Snapshot readSnapshot(Context context) {
        Intent battery = null;
        try {
            battery = context.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        } catch (RuntimeException ignored) {
        }
        long[] capacity = BypassChargeController.readBatteryCapacityMah();
        long full = BypassChargeController.readGaugeFullChargeMah();
        if (full <= 0) {
            full = capacity != null ? capacity[0]
                    : extraMah(battery, BatteryManager.EXTRA_MAXIMUM_CAPACITY);
        }
        long design = capacity != null ? capacity[1]
                : extraMah(battery, BatteryManager.EXTRA_DESIGN_CAPACITY);
        return new Snapshot(BypassChargeController.readBatteryHealthPercent(context),
                BypassChargeController.readBatteryCycleCount(battery), full, design);
    }

    private static long extraMah(Intent battery, String extra) {
        return battery != null ? battery.getIntExtra(extra, 0) / 1000 : -1;
    }
}
