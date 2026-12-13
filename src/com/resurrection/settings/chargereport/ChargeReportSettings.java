/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.internal.rr.BypassChargeController;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settingslib.utils.ThreadUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Charge reports: the chosen charge on a stage, the recent ones in a deck, then the options. */
public class ChargeReportSettings extends SettingsPreferenceFragment {
    private static final String KEY_ENABLED = "charge_report";
    private static final String KEY_MIN = "charge_report_min";
    private static final String KEY_KEEP = "charge_report_keep";
    private static final String KEY_HISTORY = "charge_report_history";
    private static final String EXTRA_START = "charge_report_start";
    private static final int[] MINIMUMS = {5, 10, 20};
    private static final int[] KEEPS = {3, 7, 14, 30};
    private static final int[] LIMITS = {70, 80, 90};

    private final List<ChargeSession> mSessions = new ArrayList<>();
    private ChargeCardPreference mStage;
    private ChargeCardPreference mDeck;
    private ChargeCardPreference mOptions;
    private ChargeCardPreference mLimit;
    private BatteryHealthPreference mHealth;
    private ChargeUi.Palette mPalette;
    private ChargeSession mSelected;
    private int mScrub = -1;
    private long mOpenStart;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.remixer_charge_report);
        mStage = findPreference("charge_report_stage");
        mDeck = findPreference("charge_report_deck");
        mOptions = findPreference("charge_report_options");
        mHealth = findPreference("charge_report_health");
        mLimit = findPreference("charge_report_limit");
        mStage.setBinder(this::bindStage);
        mDeck.setBinder(this::bindDeck);
        mOptions.setBinder(this::bindOptions);
        if (BypassChargeController.isSupported(getPrefContext())) {
            mLimit.setBinder(this::bindLimit);
        } else {
            getPreferenceScreen().removePreference(mLimit);
            mLimit = null;
        }
        if (icicle == null && getActivity() != null && getActivity().getIntent() != null) {
            mOpenStart = getActivity().getIntent().getLongExtra(EXTRA_START, 0);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        mPalette = null;
        refreshHealth();
        load();
    }

    private ChargeUi.Palette palette() {
        if (mPalette == null) {
            mPalette = new ChargeUi.Palette(getPrefContext());
        }
        return mPalette;
    }

    private int system(String key, int def) {
        return Settings.System.getIntForUser(getContentResolver(), key, def,
                UserHandle.USER_CURRENT);
    }

    private void put(String key, int value) {
        Settings.System.putIntForUser(getContentResolver(), key, value, UserHandle.USER_CURRENT);
    }

    private void refreshHealth() {
        final Context appContext = requireContext().getApplicationContext();
        ThreadUtils.postOnBackgroundThread(() -> {
            final BatteryHealthPreference.Snapshot snapshot =
                    BatteryHealthPreference.readSnapshot(appContext);
            ThreadUtils.postOnMainThread(() -> {
                if (isAdded()) {
                    mHealth.setSnapshot(snapshot);
                }
            });
        });
    }

    private void load() {
        long cutoff = System.currentTimeMillis()
                - system(KEY_KEEP, 7) * DateUtils.DAY_IN_MILLIS;
        mSessions.clear();
        try {
            String json = Settings.System.getStringForUser(getContentResolver(), KEY_HISTORY,
                    UserHandle.USER_CURRENT);
            JSONArray all = new JSONArray(json != null ? json : "[]");
            for (int i = 0; i < all.length(); i++) {
                JSONObject session = all.optJSONObject(i);
                if (session != null && session.optLong("start") >= cutoff) {
                    mSessions.add(new ChargeSession(session));
                }
            }
        } catch (JSONException e) {
            mSessions.clear();
        }
        long wanted = mOpenStart != 0 ? mOpenStart : mSelected != null ? mSelected.start : 0;
        mOpenStart = 0;
        ChargeSession pick = mSessions.isEmpty() ? null : mSessions.get(0);
        for (ChargeSession session : mSessions) {
            if (session.start == wanted) {
                pick = session;
                break;
            }
        }
        if (pick == null || mSelected == null || pick.start != mSelected.start) {
            mScrub = -1;
        }
        mSelected = pick;
        mDeck.setVisible(!mSessions.isEmpty());
        mStage.refresh();
        mDeck.refresh();
        mOptions.refresh();
    }

    private void select(ChargeSession session) {
        if (session == mSelected) {
            return;
        }
        mSelected = session;
        mScrub = -1;
        mStage.refresh();
        mDeck.refresh();
    }

    private void bindStage(View root) {
        Context context = root.getContext();
        ChargeUi.Palette p = palette();
        ChargeSession s = mSelected;
        root.findViewById(R.id.stage).setBackground(ChargeUi.stage(context, p));
        root.findViewById(R.id.stage_report).setVisibility(s != null ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.stage_empty).setVisibility(s != null ? View.GONE : View.VISIBLE);
        if (s == null) {
            ((ImageView) root.findViewById(R.id.stage_empty_icon)).setImageTintList(
                    ColorStateList.valueOf(p.accent));
            text(root, R.id.stage_empty_hint,
                    getString(R.string.charge_report_empty_hint, system(KEY_MIN, 10)));
            return;
        }
        text(root, R.id.stage_day, when(context, s.start));
        TextView charger = root.findViewById(R.id.stage_charger);
        String name = charger(s.plugged);
        charger.setVisibility(name != null ? View.VISIBLE : View.GONE);
        charger.setText(name);
        charger.setBackground(ChargeUi.outline(context, 0x4DFFFFFF, 12));
        text(root, R.id.stage_from, getString(R.string.charge_report_percent, s.from));
        text(root, R.id.stage_to, getString(R.string.charge_report_percent, s.to));
        text(root, R.id.stage_sub, s.idle
                ? getString(R.string.charge_report_full_in, duration(s.chargeMinutes),
                        duration(s.minutes))
                : getString(R.string.charge_report_charged_in, duration(s.minutes)));
        ChargeChartView chart = root.findViewById(R.id.stage_chart);
        chart.setSession(s, p, mScrub);
        chart.setOnScrubListener(index -> {
            mScrub = index;
            bindReadout(root, s);
        });
        root.findViewById(R.id.stage_readout).setBackground(
                ChargeUi.round(context, 0x12FFFFFF, 14));
        bindReadout(root, s);
        ChargeUi.tiles(root.findViewById(R.id.stage_tiles), new CharSequence[] {
                getString(R.string.charge_report_added),
                getString(R.string.charge_report_peak),
                getString(R.string.charge_report_average),
                getString(R.string.charge_report_max_temp)
        }, new CharSequence[] {
                getString(R.string.charge_report_added_value, s.to - s.from),
                getString(R.string.charge_report_watts_value, s.peak),
                getString(R.string.charge_report_watts_value, s.average),
                getString(R.string.charge_report_temp_value, s.temp)
        }, 0x12FFFFFF, 0xB8FFFFFF, Color.WHITE, 14, 8);
    }

    private void bindReadout(View root, ChargeSession s) {
        ChargeUi.Palette p = palette();
        boolean reading = mScrub >= 0 && mScrub < s.real;
        root.findViewById(R.id.stage_hint).setVisibility(reading ? View.GONE : View.VISIBLE);
        for (int id : new int[] {R.id.stage_time, R.id.stage_watts, R.id.stage_level,
                R.id.stage_temp}) {
            root.findViewById(id).setVisibility(reading ? View.VISIBLE : View.GONE);
        }
        if (!reading) {
            return;
        }
        double[] point = s.points[mScrub];
        text(root, R.id.stage_time, minutes(point[0]));
        ChargeUi.dot(root.findViewById(R.id.stage_watts),
                getString(R.string.charge_report_watts_value, point[1]), p.accent);
        ChargeUi.dot(root.findViewById(R.id.stage_level),
                getString(R.string.charge_report_percent, (int) Math.round(point[2])), p.level);
        ChargeUi.dot(root.findViewById(R.id.stage_temp),
                getString(R.string.charge_report_temp_value, point[3]), p.temp);
    }

    private void bindDeck(View root) {
        Context context = root.getContext();
        ChargeUi.Palette p = palette();
        text(root, R.id.deck_title,
                getString(R.string.charge_report_history_days, system(KEY_KEEP, 7)));
        text(root, R.id.deck_count, getResources().getQuantityString(
                R.plurals.charge_report_count, mSessions.size(), mSessions.size()));
        LinearLayout cards = root.findViewById(R.id.deck_cards);
        cards.removeAllViews();
        double peak = 0;
        for (ChargeSession s : mSessions) {
            peak = Math.max(peak, s.peak);
        }
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i < mSessions.size(); i++) {
            ChargeSession s = mSessions.get(i);
            boolean on = s == mSelected;
            View card = inflater.inflate(R.layout.remixer_charge_deck_card, cards, false);
            card.setBackground(ChargeUi.pressable(context,
                    on ? ChargeUi.alpha(p.primary, 0.2f) : p.card,
                    on ? p.primary : Color.TRANSPARENT, 2, 18, p.ink));
            card.setSelected(on);
            card.setContentDescription(getString(R.string.charge_report_card_desc,
                    when(context, s.start), s.from, s.to));
            text(card, R.id.card_day, shortWhen(context, s.start));
            text(card, R.id.card_added, getString(R.string.charge_report_added_value,
                    s.to - s.from));
            text(card, R.id.card_time, s.idle
                    ? getString(R.string.charge_report_to_full, duration(s.chargeMinutes))
                    : duration(s.minutes));
            ((ChargeSparkView) card.findViewById(R.id.card_spark)).set(s, peak,
                    on ? p.primary : p.outline,
                    ChargeUi.alpha(on ? p.primary : p.outline, on ? 0.16f : 0.12f));
            card.setOnClickListener(v -> select(s));
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) card.getLayoutParams();
            lp.setMarginEnd(i == mSessions.size() - 1 ? 0 : Math.round(ChargeUi.dp(context, 10)));
            cards.addView(card, lp);
        }
    }

    private void bindOptions(View root) {
        Context context = root.getContext();
        ChargeUi.Palette p = palette();
        root.findViewById(R.id.options_card).setBackground(ChargeUi.round(context, p.card, 22));
        root.findViewById(R.id.options_divider).setBackgroundColor(p.divider);
        boolean on = system(KEY_ENABLED, 1) == 1;
        CompoundButton toggle = root.findViewById(R.id.options_switch);
        toggle.setOnCheckedChangeListener(null);
        toggle.setChecked(on);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            put(KEY_ENABLED, checked ? 1 : 0);
            mOptions.refresh();
        });
        root.findViewById(R.id.options_row).setOnClickListener(v -> toggle.toggle());
        root.findViewById(R.id.options_min_group).setAlpha(on ? 1f : 0.4f);
        ((ChipRow) root.findViewById(R.id.options_min)).setChips(
                getResources().getTextArray(R.array.charge_report_min_entries),
                indexOf(MINIMUMS, system(KEY_MIN, 10)), on, 14, p, index -> {
                    put(KEY_MIN, MINIMUMS[index]);
                    mOptions.refresh();
                    mStage.refresh();
                });
        ((ChipRow) root.findViewById(R.id.options_keep)).setChips(
                getResources().getTextArray(R.array.charge_report_keep_entries),
                indexOf(KEEPS, system(KEY_KEEP, 7)), true, 12, p, index -> {
                    put(KEY_KEEP, KEEPS[index]);
                    load();
                });
    }

    private void bindLimit(View root) {
        Context context = root.getContext();
        ChargeUi.Palette p = palette();
        root.findViewById(R.id.limit_card).setBackground(ChargeUi.round(context, p.card, 22));
        root.findViewById(R.id.limit_divider).setBackgroundColor(p.divider);
        boolean on = BypassChargeController.isSocLimitEnabled(context);
        int limit = indexOf(LIMITS, BypassChargeController.getSocLimit(context));
        CompoundButton toggle = root.findViewById(R.id.limit_switch);
        toggle.setOnCheckedChangeListener(null);
        toggle.setChecked(on);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            if (checked && limit < 0) {
                put(BypassChargeController.KEY_SOC_LIMIT, 80);
            }
            put(BypassChargeController.KEY_SOC_LIMIT_ENABLED, checked ? 1 : 0);
            mLimit.refresh();
        });
        root.findViewById(R.id.limit_row).setOnClickListener(v -> toggle.toggle());
        root.findViewById(R.id.limit_group).setAlpha(on ? 1f : 0.4f);
        CharSequence[] labels = new CharSequence[LIMITS.length];
        for (int i = 0; i < LIMITS.length; i++) {
            labels[i] = getString(R.string.charge_report_soc_limit_value, LIMITS[i]);
        }
        ((ChipRow) root.findViewById(R.id.limit_chips)).setChips(labels,
                limit >= 0 || on ? limit : 1, on, 14, p, index -> {
                    put(BypassChargeController.KEY_SOC_LIMIT, LIMITS[index]);
                    mLimit.refresh();
                });
    }

    private static int indexOf(int[] values, int value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) {
                return i;
            }
        }
        return -1;
    }

    private static void text(View root, int id, CharSequence value) {
        ((TextView) root.findViewById(id)).setText(value);
    }

    /** "Today, 10:34", "Yesterday, 23:40" or "Friday, 18:12". */
    private static String when(Context context, long start) {
        String time = DateFormat.getTimeFormat(context).format(new Date(start));
        if (DateUtils.isToday(start)) {
            return context.getString(R.string.charge_report_today, time);
        }
        if (DateUtils.isToday(start + DateUtils.DAY_IN_MILLIS)) {
            return context.getString(R.string.charge_report_yesterday, time);
        }
        String day = new SimpleDateFormat("EEEE", Locale.getDefault()).format(new Date(start));
        return context.getString(R.string.charge_report_day_time, day, time);
    }

    private static String shortWhen(Context context, long start) {
        String skeleton = DateFormat.is24HourFormat(context) ? "EEEHm" : "EEEhm";
        return DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(),
                skeleton), start).toString();
    }

    private String duration(long minutes) {
        return minutes >= 60
                ? getString(R.string.charge_report_hours, minutes / 60, minutes % 60)
                : getString(R.string.charge_report_minutes, minutes);
    }

    private String minutes(double seconds) {
        if (seconds % 60 == 0) {
            return getString(R.string.charge_report_minutes, (long) (seconds / 60));
        }
        NumberFormat format = NumberFormat.getNumberInstance();
        format.setMaximumFractionDigits(1);
        return getString(R.string.charge_report_minutes_text, format.format(seconds / 60));
    }

    private String charger(int plugged) {
        switch (plugged) {
            case 1: return getString(R.string.charge_report_wired);
            case 2: return getString(R.string.charge_report_usb);
            case 4: return getString(R.string.charge_report_wireless);
            case 8: return getString(R.string.charge_report_dock);
            default: return null;
        }
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.VIEW_UNKNOWN;
    }
}
