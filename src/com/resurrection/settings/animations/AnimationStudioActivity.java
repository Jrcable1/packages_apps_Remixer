/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.animations;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import com.android.internal.policy.RrAnimationStyle;
import com.android.settings.R;

import java.util.Locale;

/** RR's device-independent animation preferences, hosted inside Settings. */
public final class AnimationStudioActivity extends Activity {
    private static final int HOME = -1;
    private static final int WINDOW = 0;
    private static final int TOAST = 1;
    private static final int POWER = 2;
    private static final int[] TITLES = {R.string.rr_anim_window, R.string.rr_anim_toast,
            R.string.rr_anim_power};
    private static final int[] SUMMARIES = {R.string.rr_anim_window_summary,
            R.string.rr_anim_toast_summary, R.string.rr_anim_power_summary};
    private static final int[] NAMES = {R.string.rr_anim_default, R.string.rr_anim_rotation,
            R.string.rr_anim_flip, R.string.rr_anim_zoom, R.string.rr_anim_slide,
            R.string.rr_anim_fade, R.string.rr_anim_bounce};
    private static final int[] DESCRIPTIONS = {R.string.rr_anim_default_desc,
            R.string.rr_anim_rotation_desc, R.string.rr_anim_flip_desc,
            R.string.rr_anim_zoom_desc, R.string.rr_anim_slide_desc, R.string.rr_anim_fade_desc,
            R.string.rr_anim_bounce_desc};
    private static final String[] IN_KEYS = {RrAnimationStyle.WINDOW, RrAnimationStyle.TOAST_IN,
            RrAnimationStyle.POWER_IN};
    private static final String[] OUT_KEYS = {RrAnimationStyle.WINDOW, RrAnimationStyle.TOAST_OUT,
            RrAnimationStyle.POWER_OUT};
    private static final String[] SPEED_KEYS = {RrAnimationStyle.WINDOW_SPEED,
            RrAnimationStyle.TOAST_SPEED, RrAnimationStyle.POWER_SPEED};
    private static final int[] WINDOW_STYLES = {0, 1, 2, 3, 4, 5, 6};
    private static final int[] TOAST_STYLES = {0, 5, 4, 3, 6};
    private static final int[] POWER_STYLES = {0, 5, 3, 4, 1, 6};

    private int mPage = HOME;
    private boolean mExit;
    private int mIn, mOut, mSpeed = 100, mAction;
    private int mSurface, mText, mSubtext, mAccent, mOnAccent;
    private LinearLayout mBody;
    private View mPreview;
    private TextView mSelectedDescription;
    private Animator mRunningPreview;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        mSurface = getColor(com.android.internal.R.color.materialColorSurfaceBright);
        mText = getColor(com.android.internal.R.color.materialColorOnSurface);
        mSubtext = getColor(com.android.internal.R.color.materialColorOnSurfaceVariant);
        android.util.TypedValue accent = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
        mAccent = accent.resourceId != 0 ? getColor(accent.resourceId) : accent.data;
        mOnAccent = ColorUtils.calculateLuminance(mAccent) > 0.45 ? Color.BLACK : Color.WHITE;
        if (state != null) {
            mPage = state.getInt("page", HOME);
            mExit = state.getBoolean("exit");
            mIn = state.getInt("in");
            mOut = state.getInt("out");
            mSpeed = state.getInt("speed", 100);
            mAction = state.getInt("action");
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("page", mPage);
        state.putBoolean("exit", mExit);
        state.putInt("in", mIn);
        state.putInt("out", mOut);
        state.putInt("speed", mSpeed);
        state.putInt("action", mAction);
    }

    @Override
    public void onBackPressed() {
        if (mPage != HOME) {
            mPage = HOME;
            render();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onStop() {
        stopPreview();
        super.onStop();
    }

    private int dp(float n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private RippleDrawable ripple(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(mText, 38)),
                round(color, radius), round(Color.WHITE, radius));
    }

    private TextView label(int res, int sp, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(res);
        text.setTextColor(color);
        text.setTextSize(sp);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private void space(LinearLayout parent, int height) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height)));
    }

    private LinearLayout card() {
        LinearLayout card = vertical();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(round(mSurface, 24));
        return card;
    }

    private Button button(int text, boolean filled) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(filled ? mOnAccent : mAccent);
        button.setBackground(ripple(filled ? mAccent : mSurface, 24));
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        return button;
    }

    private void render() {
        stopPreview();
        mPreview = null;
        mSelectedDescription = null;
        getWindow().setDecorFitsSystemWindows(false);
        LinearLayout root = vertical();
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(12), dp(4), dp(16), dp(4));
        Button back = button(R.string.rr_anim_back, false);
        back.setText("‹");
        back.setTextSize(28);
        back.setContentDescription(getString(R.string.rr_anim_back));
        back.setOnClickListener(v -> onBackPressed());
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = label(mPage == HOME ? R.string.rr_anim_title : TITLES[mPage],
                20, mText, true);
        title.setPadding(dp(14), 0, 0, 0);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        FrameLayout container = new FrameLayout(this);
        mBody = vertical();
        mBody.setPadding(dp(16), dp(8), dp(16), dp(24));
        int width = Math.min(getResources().getConfiguration().screenWidthDp, 660);
        FrameLayout.LayoutParams bodyParams = new FrameLayout.LayoutParams(
                width > 0 ? dp(width) : -1, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        container.addView(mBody, bodyParams);
        scroll.addView(container, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        root.requestApplyInsets();
        if (mPage == HOME) renderHome(); else renderEditor();
    }

    private void renderHome() {
        TextView intro = label(R.string.rr_anim_intro, 15, mSubtext, false);
        mBody.addView(intro);
        space(mBody, 18);
        for (int i = 0; i < TITLES.length; i++) {
            final int page = i;
            LinearLayout card = card();
            card.setBackground(ripple(mSurface, 24));
            TextView title = label(TITLES[i], 20, mText, true);
            card.addView(title);
            space(card, 4);
            card.addView(label(SUMMARIES[i], 14, mSubtext, false));
            space(card, 10);
            int selected = readStyle(IN_KEYS[i]);
            TextView state = label(NAMES[selected], 14, mAccent, true);
            if (i != WINDOW) {
                state.setText(getString(R.string.rr_anim_current_pair,
                        getString(NAMES[selected]), getString(NAMES[readStyle(OUT_KEYS[i])])));
            }
            card.addView(state);
            card.setFocusable(true);
            card.setOnClickListener(v -> open(page));
            mBody.addView(card);
            space(mBody, 12);
        }
        Button reset = button(R.string.rr_anim_reset_all, false);
        reset.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.rr_anim_reset_all)
                .setMessage(R.string.rr_anim_reset_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.rr_anim_reset, (dialog, which) -> resetAll())
                .show());
        mBody.addView(reset);
    }

    private int readStyle(String key) {
        return RrAnimationStyle.style(this, key, UserHandle.myUserId());
    }

    private void open(int page) {
        mPage = page;
        mExit = false;
        mIn = readStyle(IN_KEYS[page]);
        mOut = readStyle(OUT_KEYS[page]);
        mSpeed = RrAnimationStyle.speed(this, SPEED_KEYS[page], UserHandle.myUserId());
        mAction = readStyle(RrAnimationStyle.POWER_ACTION);
        render();
    }

    private int selected() {
        return mExit ? mOut : mIn;
    }

    private int[] styles() {
        return mPage == WINDOW ? WINDOW_STYLES : mPage == TOAST ? TOAST_STYLES : POWER_STYLES;
    }

    private void renderEditor() {
        mBody.addView(label(SUMMARIES[mPage], 15, mSubtext, false));
        space(mBody, 14);
        createPreview();
        space(mBody, 12);
        mSelectedDescription = label(DESCRIPTIONS[selected()], 14, mSubtext, false);
        mBody.addView(mSelectedDescription);
        space(mBody, 12);

        {
            LinearLayout directions = new LinearLayout(this);
            Button in = button(R.string.rr_anim_enter, !mExit);
            Button out = button(R.string.rr_anim_exit, mExit);
            in.setOnClickListener(v -> { if (mExit) { mExit = false; render(); } });
            out.setOnClickListener(v -> { if (!mExit) { mExit = true; render(); } });
            directions.addView(in, new LinearLayout.LayoutParams(0, dp(50), 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1);
            lp.setMarginStart(dp(8));
            directions.addView(out, lp);
            mBody.addView(directions);
            space(mBody, 12);
        }

        LinearLayout selection = card();
        selection.addView(label(R.string.rr_anim_style, 16, mText, true));
        RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.VERTICAL);
        for (int style : styles()) {
            int id = View.generateViewId();
            RadioButton choice = radio(NAMES[style], id);
            group.addView(choice);
            if (style == selected()) group.check(id);
            choice.setOnClickListener(v -> {
                if (mPage == WINDOW) {
                    mIn = mOut = style;
                } else if (mExit) {
                    mOut = style;
                } else {
                    mIn = style;
                }
                mSelectedDescription.setText(DESCRIPTIONS[style]);
                playPreview();
            });
        }
        selection.addView(group);
        mBody.addView(selection);
        space(mBody, 12);

        if (mPage == POWER) {
            LinearLayout actions = card();
            actions.addView(label(R.string.rr_anim_action_style, 16, mText, true));
            RadioGroup actionGroup = new RadioGroup(this);
            actionGroup.setOrientation(RadioGroup.VERTICAL);
            for (int style : new int[] {RrAnimationStyle.DEFAULT, RrAnimationStyle.ZOOM,
                    RrAnimationStyle.FADE}) {
                int id = View.generateViewId();
                RadioButton radio = radio(style == RrAnimationStyle.ZOOM
                        ? R.string.rr_anim_scale : NAMES[style], id);
                actionGroup.addView(radio);
                if (mAction == style) actionGroup.check(id);
                radio.setOnClickListener(v -> {
                    mAction = style;
                    // Rebuild the sample buttons with the new press feedback.
                    render();
                });
            }
            actions.addView(actionGroup);
            mBody.addView(actions);
            space(mBody, 12);
        }

        LinearLayout speedCard = card();
        TextView speed = label(R.string.rr_anim_speed, 16, mText, true);
        updateSpeed(speed);
        speedCard.addView(speed);
        SeekBar slider = new SeekBar(this);
        slider.setMax(10);
        slider.setProgress((mSpeed - RrAnimationStyle.MIN_SPEED) / 10);
        slider.setContentDescription(getString(R.string.rr_anim_speed));
        slider.setProgressTintList(ColorStateList.valueOf(mAccent));
        slider.setThumbTintList(ColorStateList.valueOf(mAccent));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { playPreview(); }
            @Override public void onProgressChanged(SeekBar s, int value, boolean user) {
                mSpeed = RrAnimationStyle.MIN_SPEED + value * 10;
                updateSpeed(speed);
            }
        });
        speedCard.addView(slider);
        speedCard.addView(label(R.string.rr_anim_speed_info, 12, mSubtext, false));
        mBody.addView(speedCard);
        space(mBody, 16);
        Button apply = button(R.string.rr_anim_apply, true);
        apply.setOnClickListener(v -> apply());
        mBody.addView(apply, new LinearLayout.LayoutParams(-1, dp(54)));
        space(mBody, 8);
        Button reset = button(R.string.rr_anim_reset, false);
        reset.setOnClickListener(v -> {
            mIn = mOut = mAction = RrAnimationStyle.DEFAULT;
            mSpeed = RrAnimationStyle.DEFAULT_SPEED;
            render();
        });
        mBody.addView(reset);
    }

    private RadioButton radio(int title, int id) {
        RadioButton radio = new RadioButton(this);
        radio.setId(id);
        radio.setText(title);
        radio.setTextColor(mText);
        radio.setTextSize(16);
        radio.setButtonTintList(new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_checked}, new int[0]},
                new int[] {mAccent, mSubtext}));
        radio.setMinHeight(dp(48));
        radio.setPadding(dp(4), 0, dp(4), 0);
        return radio;
    }

    private void updateSpeed(TextView text) {
        text.setText(getString(R.string.rr_anim_speed_value,
                String.format(Locale.getDefault(), "%.1f", mSpeed / 100f)));
    }

    private void createPreview() {
        FrameLayout stage = new FrameLayout(this);
        int accentDark = ColorUtils.blendARGB(mAccent, Color.BLACK, 0.76f);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {accentDark, 0xff121316, ColorUtils.blendARGB(mAccent, Color.BLACK, 0.88f)});
        bg.setCornerRadius(dp(24));
        stage.setBackground(bg);
        stage.setClipToOutline(true);
        mBody.addView(stage, new LinearLayout.LayoutParams(-1, dp(218)));
        if (mPage == WINDOW) {
            LinearLayout window = vertical();
            window.setPadding(dp(14), dp(12), dp(14), dp(12));
            window.setBackground(round(mSurface, 15));
            window.addView(label(R.string.rr_anim_preview_window, 15, mText, true));
            space(window, 10);
            for (int i = 0; i < 3; i++) {
                View line = new View(this);
                line.setBackground(round(i == 0 ? mAccent : ColorUtils.setAlphaComponent(mSubtext, 90), 5));
                window.addView(line, new LinearLayout.LayoutParams(dp(92 + i * 15), dp(10)));
                space(window, 10);
            }
            stage.addView(window, new FrameLayout.LayoutParams(dp(170), dp(140), Gravity.CENTER));
            mPreview = window;
        } else if (mPage == TOAST) {
            TextView toast = label(R.string.rr_anim_preview_toast, 14, mText, true);
            toast.setGravity(Gravity.CENTER);
            toast.setPadding(dp(16), dp(14), dp(16), dp(14));
            toast.setBackground(round(mSurface, 28));
            stage.addView(toast, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            mPreview = toast;
        } else {
            LinearLayout panel = vertical();
            panel.setPadding(dp(12), dp(12), dp(12), dp(12));
            panel.setBackground(round(mSurface, 20));
            for (int row = 0; row < 2; row++) {
                LinearLayout items = new LinearLayout(this);
                for (int col = 0; col < 2; col++) {
                    int[] labels = {R.string.rr_anim_preview_emergency, R.string.rr_anim_preview_power,
                            R.string.rr_anim_preview_restart, R.string.rr_anim_preview_screenshot};
                    Button item = button(labels[row * 2 + col], row == 0 && col == 0);
                    item.setTextSize(11);
                    item.setOnClickListener(v -> {});
                    RrAnimationStyle.configureAction(item, mAction);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(53), 1);
                    if (col == 1) lp.setMarginStart(dp(6));
                    items.addView(item, lp);
                }
                panel.addView(items);
                if (row == 0) space(panel, 6);
            }
            stage.addView(panel, new FrameLayout.LayoutParams(dp(244), -2, Gravity.CENTER));
            mPreview = panel;
        }
        Button play = button(R.string.rr_anim_play, true);
        play.setText("▶");
        play.setContentDescription(getString(R.string.rr_anim_play));
        FrameLayout.LayoutParams playParams = new FrameLayout.LayoutParams(dp(54), dp(48),
                Gravity.BOTTOM | Gravity.END);
        playParams.setMargins(0, 0, dp(10), dp(10));
        stage.addView(play, playParams);
        play.setOnClickListener(v -> playPreview());
    }

    private void stopPreview() {
        if (mRunningPreview != null) {
            mRunningPreview.cancel();
            mRunningPreview = null;
        }
        if (mPreview != null) {
            RrAnimationStyle.applyViewProgress(mPreview, RrAnimationStyle.FADE, 1f, true, 0);
        }
    }

    private void playPreview() {
        if (mPreview == null) return;
        stopPreview();
        final View preview = mPreview;
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        final int style = selected();
        long base = mPage == TOAST ? (mExit ? 120 : 160) : (mExit ? 220 : 300);
        Animator anim = RrAnimationStyle.viewAnimator(preview, style, !mExit,
                RrAnimationStyle.duration(base, mSpeed), dp(mPage == TOAST ? 28 : 64));
        mRunningPreview = anim;
        anim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (mRunningPreview == a) {
                    mRunningPreview = null;
                    // Restore the sample so an exit effect never leaves an empty preview.
                    RrAnimationStyle.applyViewProgress(preview, RrAnimationStyle.FADE,
                            1f, true, 0);
                }
            }
        });
        anim.start();
    }

    private boolean put(String key, int value) {
        return Settings.Secure.putInt(getContentResolver(), key, value);
    }

    private void apply() {
        boolean ok = put(IN_KEYS[mPage], mIn);
        if (mPage != WINDOW) ok &= put(OUT_KEYS[mPage], mOut);
        ok &= put(SPEED_KEYS[mPage], mSpeed);
        if (mPage == POWER) ok &= put(RrAnimationStyle.POWER_ACTION, mAction);
        Toast.makeText(this, ok ? R.string.rr_anim_applied : R.string.rr_anim_error,
                Toast.LENGTH_SHORT).show();
    }

    private void resetAll() {
        boolean ok = true;
        for (int i = 0; i < IN_KEYS.length; i++) {
            ok &= put(IN_KEYS[i], RrAnimationStyle.DEFAULT);
            if (i != WINDOW) ok &= put(OUT_KEYS[i], RrAnimationStyle.DEFAULT);
            ok &= put(SPEED_KEYS[i], RrAnimationStyle.DEFAULT_SPEED);
        }
        ok &= put(RrAnimationStyle.POWER_ACTION, RrAnimationStyle.DEFAULT);
        Toast.makeText(this, ok ? R.string.rr_anim_applied : R.string.rr_anim_error,
                Toast.LENGTH_SHORT).show();
        render();
    }
}
