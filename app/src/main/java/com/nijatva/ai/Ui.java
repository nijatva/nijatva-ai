package com.nijatva.ai;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.nijatva.signature.SignatureTheme;

/**
 * Four shapes and one palette, built in code so the app carries no layout files and
 * no AndroidX. Every colour comes from {@link SignatureTheme}, so changing the accent
 * in Appearance changes it here too.
 */
final class Ui {

    private Ui() {
    }

    static int dp(Context context, int value) {
        return SignatureTheme.dp(context, value);
    }

    static GradientDrawable fill(Context context, int colour, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(colour);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    static GradientDrawable outlined(Context context, int fillColour, int strokeColour, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColour);
        drawable.setCornerRadius(dp(context, radiusDp));
        drawable.setStroke(dp(context, 1), strokeColour);
        return drawable;
    }

    /** A small pill: the on-device badge, or a mode chip. */
    static TextView pill(Context context, String label, boolean selected) {
        int accent = SignatureTheme.accent(context);
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(13f);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(context, 14), dp(context, 7), dp(context, 14), dp(context, 7));
        stylePill(context, view, selected);
        return view;
    }

    static void stylePill(Context context, TextView view, boolean selected) {
        int accent = SignatureTheme.accent(context);
        if (selected) {
            view.setBackground(fill(context, accent, 18));
            view.setTextColor(SignatureTheme.onAccent(accent));
        } else {
            view.setBackground(outlined(context, 0x00000000, SignatureTheme.hairline(context), 18));
            view.setTextColor(SignatureTheme.muted(context));
        }
        view.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
    }

    /** The one loud control on the screen. */
    static TextView primaryButton(Context context, String label) {
        int accent = SignatureTheme.accent(context);
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(15f);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(context, 22), dp(context, 12), dp(context, 22), dp(context, 12));
        view.setBackground(fill(context, accent, 12));
        view.setTextColor(SignatureTheme.onAccent(accent));
        return view;
    }

    /** Quiet text controls: Copy, Share, Save. */
    static TextView ghostButton(Context context, String label) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(13f);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
        view.setBackground(outlined(context, 0x00000000, SignatureTheme.hairline(context), 10));
        view.setTextColor(SignatureTheme.onSurface(context));
        return view;
    }

    static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16));
        card.setBackground(outlined(context, SignatureTheme.surface(context),
                SignatureTheme.hairline(context), 16));
        return card;
    }

    static View hairline(Context context) {
        View line = new View(context);
        line.setBackgroundColor(SignatureTheme.hairline(context));
        line.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1))));
        return line;
    }

    static TextView label(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(12f);
        view.setTextColor(SignatureTheme.muted(context));
        return view;
    }

    static TextView title(Context context, String text, float sizeSp) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(sizeSp);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setTextColor(SignatureTheme.onSurface(context));
        return view;
    }

    static LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    static LinearLayout.LayoutParams lp(int width, int height, float weight) {
        return new LinearLayout.LayoutParams(width, height, weight);
    }

    static int sp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().scaledDensity);
    }
}
