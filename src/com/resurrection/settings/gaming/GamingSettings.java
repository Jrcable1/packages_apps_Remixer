/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.gaming;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Display;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.resurrection.settings.HubPreviewView;
import com.resurrection.settings.RemixerSection;

import java.util.Arrays;
import java.util.TreeSet;

public class GamingSettings extends SettingsPreferenceFragment {
    public static final int HUE_OFFSET = -96;

    private static final String BYPASS_CATEGORY = "gaming_bypass";
    private static final String BYPASS_STATUS = "gaming_bypass_status";
    private static final String BYPASS_SUPPORTED = "rr_bypass_charge_supported";
    private static final String BYPASS_STATE = "rr_bypass_charge_state";
    private static final String BYPASS_LEVEL = "rr_bypass_charge_level";
    private static final int BYPASS_LEVEL_MIN = 50;
    private static final int BYPASS_LEVEL_MAX = 95;
    private static final int BYPASS_LEVEL_DEFAULT = 80;
    private static final String SOC_LIMIT = "rr_charge_soc_limit";
    private static final int SOC_LIMIT_MIN = 70;
    private static final int SOC_LIMIT_MAX = 100;
    private static final int STATE_LEVEL = 1;
    private static final int STATE_GAME = 2;
    private static final int STATE_HOT = 3;
    private static final int STATE_EXTERNAL = 4;
    private static final int STATE_SOC_LIMIT = 5;

    private static final String PROFILE = "rr_game_profile_default";
    private static final String OVERDRIVE_SUPPORTED = "rr_game_overdrive_supported";
    private static final int PROFILE_BALANCE = 1;
    private static final int PROFILE_RISE = 2;
    private static final int PROFILE_OVERDRIVE = 3;

    private static final String REFRESH_CATEGORY = "gaming_refresh";
    private static final String REFRESH = "rr_game_refresh_default";

    private static final String GLOW_PREVIEW = "gaming_glow_preview";
    private static final String SCENE_PREVIEW = "rr_edge_scene_preview";
    private static final String SCENE_GAME = "game";

    private final ContentObserver mObserver = new ContentObserver(
            new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            updateBypassStatus();
        }
    };
    private ContentResolver mResolver;
    private Preference mBypassStatus;

    public static boolean isBypassSupported(Context context) {
        return Settings.Global.getInt(context.getContentResolver(), BYPASS_SUPPORTED, 0) == 1;
    }

    public static int summary(Context context) {
        return isBypassSupported(context) ? R.string.remixer_gaming_summary
                : R.string.remixer_gaming_summary_plain;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.remixer_gaming);
        final Context context = getPrefContext();
        mResolver = context.getContentResolver();
        getPreferenceScreen().addPreference(RemixerSection.banner(context,
                R.string.remixer_gaming, summary(context), HubPreviewView.GAMING, HUE_OFFSET));
        if (isBypassSupported(context)) {
            mBypassStatus = findPreference(BYPASS_STATUS);
        } else {
            removePreference(BYPASS_CATEGORY);
        }
        bindProfile(context);
        bindRefresh(context);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mBypassStatus == null) {
            return;
        }
        mResolver.registerContentObserver(Settings.Global.getUriFor(BYPASS_STATE), false,
                mObserver);
        mResolver.registerContentObserver(Settings.System.getUriFor(BYPASS_LEVEL), false,
                mObserver);
        updateBypassStatus();
    }

    @Override
    public void onPause() {
        if (mBypassStatus != null) {
            mResolver.unregisterContentObserver(mObserver);
        }
        super.onPause();
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (GLOW_PREVIEW.equals(preference.getKey())) {
            Settings.System.putStringForUser(mResolver, SCENE_PREVIEW,
                    SCENE_GAME + ":" + SystemClock.uptimeMillis(), UserHandle.USER_CURRENT);
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }

    private void updateBypassStatus() {
        final Context context = mBypassStatus.getContext();
        final String status;
        switch (Settings.Global.getInt(mResolver, BYPASS_STATE, 0)) {
            case STATE_LEVEL:
                final int level = Settings.System.getIntForUser(mResolver, BYPASS_LEVEL,
                        BYPASS_LEVEL_DEFAULT, UserHandle.USER_CURRENT);
                status = context.getString(R.string.gaming_bypass_state_level,
                        Math.max(BYPASS_LEVEL_MIN, Math.min(BYPASS_LEVEL_MAX, level)));
                break;
            case STATE_GAME:
                status = context.getString(R.string.gaming_bypass_state_game);
                break;
            case STATE_HOT:
                status = context.getString(R.string.gaming_bypass_state_hot);
                break;
            case STATE_EXTERNAL:
                status = context.getString(R.string.gaming_bypass_state_external);
                break;
            case STATE_SOC_LIMIT:
                final int limit = Settings.System.getIntForUser(mResolver, SOC_LIMIT,
                        SOC_LIMIT_MAX, UserHandle.USER_CURRENT);
                status = context.getString(R.string.gaming_bypass_state_soc_limit,
                        Math.max(SOC_LIMIT_MIN, Math.min(SOC_LIMIT_MAX, limit)));
                break;
            default:
                status = context.getString(R.string.gaming_bypass_state_off);
                break;
        }
        mBypassStatus.setSummary(status);
    }

    private void bindProfile(Context context) {
        final ListPreference profile = findPreference(PROFILE);
        final boolean overdrive =
                Settings.Global.getInt(mResolver, OVERDRIVE_SUPPORTED, 0) == 1;
        if (!overdrive) {
            profile.setEntries(Arrays.copyOf(profile.getEntries(), PROFILE_OVERDRIVE));
            profile.setEntryValues(Arrays.copyOf(profile.getEntryValues(), PROFILE_OVERDRIVE));
        }
        final String[] summaries =
                context.getResources().getStringArray(R.array.gaming_profile_summaries);
        profile.setSummaryProvider(preference -> {
            int value = PROFILE_BALANCE;
            try {
                value = Integer.parseInt(profile.getValue());
            } catch (NumberFormatException ignored) {
            }
            if (value == PROFILE_OVERDRIVE && !overdrive) {
                value = PROFILE_RISE;
            }
            return summaries[value >= 0 && value < summaries.length ? value : PROFILE_BALANCE];
        });
    }

    private void bindRefresh(Context context) {
        final int[] rates = refreshRates(context);
        if (rates.length < 2) {
            removePreference(REFRESH_CATEGORY);
            return;
        }
        final ListPreference refresh = findPreference(REFRESH);
        final CharSequence[] entries = new CharSequence[rates.length + 1];
        final CharSequence[] values = new CharSequence[rates.length + 1];
        entries[0] = context.getString(R.string.gaming_refresh_auto);
        values[0] = "0";
        for (int i = 0; i < rates.length; i++) {
            entries[i + 1] = context.getString(R.string.gaming_refresh_hz, rates[i]);
            values[i + 1] = String.valueOf(rates[i]);
        }
        refresh.setEntries(entries);
        refresh.setEntryValues(values);
        refresh.setSummaryProvider(preference -> {
            final CharSequence entry = refresh.getEntry();
            return entry != null ? entry : entries[0];
        });
    }

    private static int[] refreshRates(Context context) {
        final TreeSet<Integer> rates = new TreeSet<>();
        try {
            final Display display = context.getSystemService(DisplayManager.class)
                    .getDisplay(Display.DEFAULT_DISPLAY);
            final Display.Mode current = display.getMode();
            for (Display.Mode mode : display.getSupportedModes()) {
                if (mode.getPhysicalWidth() == current.getPhysicalWidth()
                        && mode.getPhysicalHeight() == current.getPhysicalHeight()) {
                    rates.add(Math.round(mode.getRefreshRate()));
                }
            }
        } catch (RuntimeException ignored) {
        }
        final int[] sorted = new int[rates.size()];
        int i = 0;
        for (int rate : rates) {
            sorted[i++] = rate;
        }
        return sorted;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.VIEW_UNKNOWN;
    }
}
