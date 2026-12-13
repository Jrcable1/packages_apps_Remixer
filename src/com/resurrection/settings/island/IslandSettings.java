/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.island;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.ColorStateList;
import android.database.ContentObserver;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.DisplayCutout;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.internal.util.catalyxx.GlassSettings;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.systemui.rr.island.render.IslandLens;
import com.android.systemui.rr.island.render.IslandPreviewView;
import com.android.systemui.rr.island.render.IslandRenderer;
import com.resurrection.settings.preferences.SystemSettingSeekBarPreference;

import java.util.Random;

/** RR Island's page: the real island on a stage, and the options System UI and Launcher3 read. */
public class IslandSettings extends SettingsPreferenceFragment {
    static final String LOOK = "rr_island_look";
    static final String RIM = "rr_island_rim";
    private static final String ENABLED = "rr_island";
    private static final String DUO = "rr_island_duo";
    private static final String STACK_SWIPE = "rr_island_stack_swipe";
    private static final String KEEP_EXPANDED = "rr_island_keep_expanded";
    private static final String PRESS_STRETCH = "rr_island_press_stretch";
    private static final String CARD_TIMEOUT = "rr_island_card_timeout";
    private static final String CALM_BARS = "rr_island_calm_bars";
    private static final String PHOTO_FIRST = "rr_island_photo_first";
    private static final String PILL = "rr_island_pill";
    private static final String THICKNESS = "rr_island_thickness";
    private static final String LENS = "rr_island_lens";
    private static final String OFFSET_Y = "rr_island_offset_y";
    private static final String SURFACE = "rr_island_surface";
    private static final String RIM_STRENGTH = "rr_island_rim_strength";
    private static final String SWEEP_GLOW = "rr_island_sweep_glow";
    private static final String SWEEP_COLOR = "rr_island_sweep_color";
    private static final String SWEEP_STYLE = "rr_island_sweep_style";
    private static final String RING = "rr_island_battery_ring";
    private static final String RING_STYLE = "rr_island_battery_ring_style";
    private static final String RING_WIDTH = "rr_island_battery_ring_width";
    private static final String RING_GAP = "rr_island_battery_ring_gap";
    private static final String[] RING_OPTIONS = {RING_STYLE, RING_WIDTH, RING_GAP};
    private static final String[] STAGE_KEYS = {
            ENABLED, LOOK, RIM, DUO, STACK_SWIPE, KEEP_EXPANDED, PRESS_STRETCH,
            GlassSettings.BEND, GlassSettings.RAINBOW, GlassSettings.RIM_WIDTH,
            CALM_BARS, PHOTO_FIRST, PILL, THICKNESS, LENS, OFFSET_Y,
            SURFACE, RIM_STRENGTH, SWEEP_GLOW, SWEEP_COLOR, SWEEP_STYLE,
            RING, RING_STYLE, RING_WIDTH, RING_GAP};
    /** The sample menu's first id, for all of them; each sample follows in order. */
    private static final int MENU_ALL = 1;
    private static final int STAGE_RIPPLE = 0x33FFFFFF;

    private final Random mRandom = new Random();
    private final ContentObserver mObserver = new ContentObserver(
            new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            mLook.refresh();
            updateStage();
        }
    };
    private IslandLookPreference mLook;
    private IslandRingStylePreference mRingStyle;
    private IslandPreviewView mPreview;
    private TextView mSample;
    private String[] mSampleNames;
    private int mFixed = IslandPreviewView.SAMPLE_LOOP;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.remixer_island);
        mLook = findPreference("island_look");
        mLook.setOnPicked(this::updateStage);
        mRingStyle = findPreference(RING_STYLE);
        final SystemSettingSeekBarPreference offset = findPreference(OFFSET_Y);
        final int[] range = IslandLens.offsetRange(getContext());
        offset.setVisible(range[0] < range[1]);
        offset.setMin(range[0]);
        offset.setMax(range[1]);
        offset.setValue(Math.max(range[0], Math.min(range[1], offset.getValue())));
        final DisplayCutout cutout = getContext().getDisplay().getCutout();
        findPreference("island_battery_ring_category").setVisible(
                cutout != null && !cutout.getBoundingRects().isEmpty());
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // The stage stays on screen while the options scroll under it.
        final View header = setPinnedHeaderView(R.layout.remixer_island_stage);
        // Settings themes turn clipChildren off, which lets rows draw over the stage.
        final ViewGroup list = view.findViewById(android.R.id.list_container);
        if (list != null) {
            list.setClipChildren(true);
        }
        final Context context = getContext();
        final IslandUi ui = new IslandUi(context);
        final View stage = header.findViewById(R.id.island_stage);
        stage.setBackground(ui.stage());
        stage.setClipToOutline(true);

        mPreview = header.findViewById(R.id.island_preview);
        mPreview.setAccent(context.getColor(android.R.color.system_accent1_400));
        mSampleNames = getResources().getStringArray(R.array.island_samples);
        mPreview.setOnSampleChangeListener(this::showSample);

        final TextView remix = header.findViewById(R.id.island_remix);
        remix.setTypeface(Typeface.create(Typeface.DEFAULT, 700, false));
        remix.setTextColor(ui.onAccent);
        ui.setPillBackground(remix, ColorStateList.valueOf(ui.accent), null, 40, STAGE_RIPPLE);
        final Drawable shuffle = context.getDrawable(R.drawable.remixer_ic_shuffle).mutate();
        final int icon = Math.round(16 * ui.density);
        shuffle.setBounds(0, 0, icon, icon);
        shuffle.setTint(ui.onAccent);
        remix.setCompoundDrawablesRelative(shuffle, null, null, null);
        remix.setOnClickListener(v -> mLook.remix(mRandom));

        mSample = header.findViewById(R.id.island_sample);
        mSample.setTypeface(Typeface.create(Typeface.DEFAULT, 700, false));
        ui.setPillBackground(mSample, ColorStateList.valueOf(0x73000000), null, 40, STAGE_RIPPLE);
        mSample.setOnClickListener(this::pickSample);
        // As wide as its longest label, so the pills hold still while the samples change.
        float widest = 0;
        for (String name : mSampleNames) {
            widest = Math.max(widest, mSample.getPaint().measureText(
                    getString(R.string.island_preview, name)));
        }
        mSample.setMinWidth(Math.round(widest) + mSample.getPaddingStart()
                + mSample.getPaddingEnd());
        showSample(mPreview.getSample());
        updateStage();
    }

    @Override
    public void onStart() {
        super.onStart();
        final ContentResolver resolver = getContentResolver();
        for (String key : STAGE_KEYS) {
            resolver.registerContentObserver(Settings.System.getUriFor(key), false, mObserver);
        }
        mLook.refresh();
        updateStage();
    }

    @Override
    public void onStop() {
        getContentResolver().unregisterContentObserver(mObserver);
        super.onStop();
    }

    /** Plays the picked look and rim, and the switches that change what the island does. */
    private void updateStage() {
        final int ring = get(RING, IslandRenderer.BATTERY_OFF);
        final int width = get(RING_WIDTH, IslandRenderer.BATTERY_WIDTH_DEFAULT);
        final int gap = get(RING_GAP, IslandRenderer.BATTERY_GAP_DEFAULT);
        for (String key : RING_OPTIONS) {
            final Preference option = findPreference(key);
            if (option != null) {
                option.setEnabled(ring != IslandRenderer.BATTERY_OFF);
            }
        }
        mRingStyle.setRing(ring, width, gap);
        final boolean islandOn = get(ENABLED, 1) != 0;
        final boolean keepExpanded = get(KEEP_EXPANDED, 0) != 0;
        final Preference timeout = findPreference(CARD_TIMEOUT);
        if (timeout != null) {
            timeout.setEnabled(islandOn && !keepExpanded);
        }
        if (mPreview == null) {
            return;
        }
        mPreview.setLook(mLook.getLook());
        mPreview.setRim(mLook.getRim());
        mPreview.setSurface(get(SURFACE, IslandRenderer.SURFACE_GLASS));
        mPreview.setRimStrength(get(RIM_STRENGTH, 100));
        mPreview.setSweepGlow(get(SWEEP_GLOW, 1) != 0);
        mPreview.setSweepColor(get(SWEEP_COLOR, 0));
        mPreview.setSweepStyle(get(SWEEP_STYLE, 1));
        mPreview.setDuo(get(DUO, 1) != 0);
        mPreview.setStackSwipe(get(STACK_SWIPE, 0) != 0);
        mPreview.setKeepExpanded(keepExpanded);
        mPreview.setPressStretch(get(PRESS_STRETCH, 1) != 0);
        mPreview.setGlassOptics(get(GlassSettings.BEND, GlassSettings.DEFAULT_BEND),
                get(GlassSettings.RAINBOW, GlassSettings.DEFAULT_RAINBOW),
                get(GlassSettings.RIM_WIDTH, GlassSettings.DEFAULT_RIM_WIDTH));
        mPreview.setCalmBars(get(CALM_BARS, 0) != 0);
        mPreview.setPhotoFirst(get(PHOTO_FIRST, 1) != 0);
        mPreview.setSize(get(PILL, 100), get(LENS, 100));
        mPreview.setThickness(get(THICKNESS, 100));
        mPreview.setOffset(get(OFFSET_Y, 0));
        mPreview.setBatteryRing(ring, get(RING_STYLE, IslandRenderer.BATTERY_LEVEL), width, gap);
        mPreview.setAlpha(islandOn ? 1f : 0.4f);
    }

    private int get(String key, int def) {
        return Settings.System.getInt(getContentResolver(), key, def);
    }

    private void showSample(int sample) {
        if (sample >= 0 && sample < mSampleNames.length) {
            // The preview can still tick while the page closes, after the fragment detaches.
            mSample.setText(mSample.getContext().getString(R.string.island_preview,
                    mSampleNames[sample]));
        }
    }

    private void pickSample(View anchor) {
        final PopupMenu popup = new PopupMenu(getContext(), anchor);
        final Menu menu = popup.getMenu();
        menu.add(0, MENU_ALL, 0, R.string.island_preview_all);
        final int count = Math.min(mSampleNames.length, mPreview.getSampleCount());
        for (int i = 0; i < count; i++) {
            menu.add(0, menuId(i), i + 1, mSampleNames[i]);
        }
        menu.setGroupCheckable(0, true, true);
        menu.findItem(menuId(mFixed)).setChecked(true);
        popup.setOnMenuItemClickListener(item -> {
            mFixed = item.getItemId() == MENU_ALL ? IslandPreviewView.SAMPLE_LOOP
                    : item.getItemId() - MENU_ALL - 1;
            mPreview.setSample(mFixed);
            showSample(mPreview.getSample());
            return true;
        });
        popup.show();
    }

    private static int menuId(int sample) {
        return sample == IslandPreviewView.SAMPLE_LOOP ? MENU_ALL : MENU_ALL + 1 + sample;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.VIEW_UNKNOWN;
    }
}
