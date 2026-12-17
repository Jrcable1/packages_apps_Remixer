// SPDX-License-Identifier: Apache-2.0
package com.resurrection.settings.preferences;

import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.View;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

import java.util.Locale;

/** RR's color pad returns opaque RGB. Zero clears just this override, including for white. */
public final class TextColorPreference extends Preference {
    private final int mSummary;

    public TextColorPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        mSummary = attrs.getAttributeResourceValue(
                "http://schemas.android.com/apk/res/android", "summary", 0);
        setPersistent(false);
        setWidgetLayoutResource(R.layout.remixer_color_swatch);
    }

    private int read() {
        return Settings.System.getIntForUser(getContext().getContentResolver(), getKey(), 0,
                UserHandle.USER_CURRENT);
    }

    @Override
    public CharSequence getSummary() {
        int value = read();
        String label = value == 0 ? getContext().getString(R.string.rr_text_color_stock)
                : String.format(Locale.ROOT, "#%06X", value & 0xffffff);
        return getContext().getString(mSummary, label);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View swatch = holder.findViewById(R.id.color_swatch);
        if (swatch == null) return;
        int value = read();
        swatch.setVisibility(value == 0 ? View.GONE : View.VISIBLE);
        if (value != 0) swatch.setBackground(SystemSettingColorPreference.dot(getContext(), value));
    }

    @Override
    protected void onClick() {
        int value = read();
        int seed = getContext().getColor(getKey().endsWith("_secondary")
                ? com.android.internal.R.color.materialColorOnSurfaceVariant
                : com.android.internal.R.color.materialColorOnSurface);
        SystemSettingColorPreference.showDialog(getContext(), getTitle(), value == 0 ? seed : value,
                () -> save(0), this::save);
    }

    private void save(int value) {
        if (callChangeListener(value) && Settings.System.putIntForUser(
                getContext().getContentResolver(), getKey(), value, UserHandle.USER_CURRENT)) {
            notifyChanged();
        }
    }
}
