package com.fantasyoverlay.tv.overlay;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.WindowManager;
import android.widget.TextView;

/** Small view-building helpers shared by the overlay windows. */
final class Ui {
    private static final float CORNER_RADIUS_DP = 12f;
    private static final float BORDER_DP = 1f;

    private Ui() {
    }

    static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    static int color(Context context, int colorRes) {
        return context.getColor(colorRes);
    }

    static TextView text(Context context, CharSequence value, float sp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(sp);
        if (bold) {
            view.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        }
        return view;
    }

    /** A rounded, left-to-right gradient with a thin border. */
    static GradientDrawable rounded(Context context, int startColor, int endColor, int borderColor) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, new int[] {startColor, endColor});
        drawable.setCornerRadius(dp(context, CORNER_RADIUS_DP));
        drawable.setStroke(dp(context, BORDER_DP), borderColor);
        return drawable;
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
