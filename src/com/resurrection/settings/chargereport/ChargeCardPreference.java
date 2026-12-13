/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.chargereport;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settingslib.widget.GroupSectionDividerMixin;
import com.android.settingslib.widget.NormalPaddingMixin;

import java.util.function.Consumer;

/** A Charge reports card that draws its own background and is filled in by a binder. */
public class ChargeCardPreference extends Preference
        implements GroupSectionDividerMixin, NormalPaddingMixin {
    private Consumer<View> mBinder;
    private View mView;

    public ChargeCardPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setSelectable(false);
        setPersistent(false);
    }

    public void setBinder(Consumer<View> binder) {
        mBinder = binder;
        notifyChanged();
    }

    public void refresh() {
        if (mView != null && mView.isAttachedToWindow() && mBinder != null) {
            mBinder.accept(mView);
        } else {
            notifyChanged();
        }
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        holder.setDividerAllowedAbove(false);
        holder.setDividerAllowedBelow(false);
        mView = holder.itemView;
        if (mBinder != null) {
            mBinder.accept(mView);
        }
    }
}
