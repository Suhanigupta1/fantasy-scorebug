package com.fantasyoverlay.tv.overlay;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small view-building helpers shared by the overlay windows. */
final class Ui {
    /** Wide enough that any overlay box with this radius reads as a pill. */
    static final float PILL_RADIUS_DP = 999f;
    private static final String CONDENSED = "sans-serif-condensed";

    private Ui() {
    }

    static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    static int color(Context context, int colorRes) {
        return context.getColor(colorRes);
    }

    /** Condensed text, like a TV sports graphic. */
    static TextView text(Context context, CharSequence value, float sp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        view.setIncludeFontPadding(false);
        view.setTypeface(Typeface.create(CONDENSED, bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    /** A flat rounded box. */
    static GradientDrawable box(Context context, int fill, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    /** A flat rounded box with a border. */
    static GradientDrawable outlined(Context context, int fill, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable drawable = box(context, fill, radiusDp);
        drawable.setStroke(dp(context, strokeDp), stroke);
        return drawable;
    }

    static GradientDrawable oval(int fill) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(fill);
        return drawable;
    }

    /** Adds {@code child} to a horizontal row with a gap before it, keeping any size it already has. */
    static void addSpaced(LinearLayout row, View child, int gapPx) {
        LinearLayout.LayoutParams params = child.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) child.getLayoutParams()
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        params.leftMargin = row.getChildCount() == 0 ? 0 : gapPx;
        row.addView(child, params);
    }

    /** A window that floats over other apps and never takes focus or touches. */
    @SuppressWarnings("deprecation")
    static WindowManager.LayoutParams overlayParams(int width) {
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        return new WindowManager.LayoutParams(width, WindowManager.LayoutParams.WRAP_CONTENT,
                type, flags, PixelFormat.TRANSLUCENT);
    }
}
